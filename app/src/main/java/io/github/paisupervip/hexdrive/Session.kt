package io.github.paisupervip.hexdrive

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import io.github.paisupervip.hexdrive.elm.BleTransport
import io.github.paisupervip.hexdrive.elm.ClassicTransport
import io.github.paisupervip.hexdrive.elm.DemoTransport
import io.github.paisupervip.hexdrive.elm.Elm327
import io.github.paisupervip.hexdrive.elm.ElmTimeoutException
import io.github.paisupervip.hexdrive.elm.LinkLostException
import io.github.paisupervip.hexdrive.elm.Transport
import io.github.paisupervip.hexdrive.obd.FuelTable
import io.github.paisupervip.hexdrive.obd.InjReading
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.Obd
import io.github.paisupervip.hexdrive.obd.PROTOCOLS
import io.github.paisupervip.hexdrive.obd.Probe
import io.github.paisupervip.hexdrive.obd.ProtocolTry
import io.github.paisupervip.hexdrive.obd.Reading
import io.github.paisupervip.hexdrive.obd.Responsiveness
import io.github.paisupervip.hexdrive.obd.injFrom
import io.github.paisupervip.hexdrive.obd.isLivePid
import io.github.paisupervip.hexdrive.obd.pidInfo
import io.github.paisupervip.hexdrive.obd.resolveInj
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LinkKind(val label: String) { BLE("Bluetooth LE"), CLASSIC("Bluetooth Classic"), DEMO("Demo") }

data class Target(val kind: LinkKind, val address: String, val name: String)

data class AdapterInfo(
    val target: Target,
    val version: String,
    val description: String?,
    val protocol: String,
    val carOnline: Boolean,
    val carError: String?,
    val layout: String?,
)

sealed interface Conn {
    data object Idle : Conn
    data class Busy(val target: Target, val step: String) : Conn
    data class Ready(val info: AdapterInfo) : Conn
    data class Failed(val target: Target?, val message: String) : Conn
    data class Reconnecting(val target: Target, val attempt: Int, val max: Int, val reason: String?) : Conn
}

data class TermLine(val sent: Boolean, val text: String)

/**
 * Everything that outlives a screen: the adapter link, polling, the terminal log and logging
 * to CSV. One instance per process ([HexdriveApp]); all adapter I/O goes through [Obd], whose
 * ELM327 link serialises commands, so polling and one-off requests can interleave safely.
 */
class Session(private val context: Context) {
    val prefs = Prefs(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _conn = MutableStateFlow<Conn>(Conn.Idle)
    val conn: StateFlow<Conn> = _conn.asStateFlow()

    /** Live PIDs the car reports as supported (service $01), in PID order. */
    private val _supported = MutableStateFlow<List<Int>>(emptyList())
    val supported: StateFlow<List<Int>> = _supported.asStateFlow()

    /** Live PIDs the ECU stopped answering; hidden from the screen until they answer again. */
    private val responsiveness = Responsiveness()
    private val _hidden = MutableStateFlow<Set<Int>>(emptySet())
    val hidden: StateFlow<Set<Int>> = _hidden.asStateFlow()

    private val _readings = MutableStateFlow<Map<Int, Reading>>(emptyMap())
    val readings: StateFlow<Map<Int, Reading>> = _readings.asStateFlow()

    private val _voltage = MutableStateFlow<String?>(null)
    val voltage: StateFlow<String?> = _voltage.asStateFlow()

    /** What each protocol answered in the last one-by-one search, when the car stayed silent. */
    private val _protocolScan = MutableStateFlow<List<ProtocolTry>?>(null)
    val protocolScan: StateFlow<List<ProtocolTry>?> = _protocolScan.asStateFlow()

    private val _terminal = MutableStateFlow<List<TermLine>>(emptyList())
    val terminal: StateFlow<List<TermLine>> = _terminal.asStateFlow()

    private val _recording = MutableStateFlow<Recording?>(null)
    val recording: StateFlow<Recording?> = _recording.asStateFlow()

    private val _inj = MutableStateFlow(resolveInj(prefs.injOverride, null, read = false))
    val inj: StateFlow<InjState> = _inj.asStateFlow()

    private val _injReading = MutableStateFlow<InjReading?>(null)
    val injReading: StateFlow<InjReading?> = _injReading.asStateFlow()

    @Volatile
    private var lastCalId: String? = null

    @Volatile
    private var calRead = false

    private var transport: Transport? = null
    private var obd: Obd? = null
    private var connectJob: Job? = null
    private var pollJob: Job? = null
    private var reconnectJob: Job? = null

    @Volatile
    private var watched: List<Int> = emptyList()

    /** Which PIDs the visible screen wants refreshed; empty pauses polling. */
    fun watch(pids: List<Int>) {
        watched = pids
    }

    /** Reads the calibration ID once per connection; never blocks the Ready state (RF2). */
    private fun detectInj() {
        scope.launch {
            val cal = request { it.calibrationId() }.getOrNull()
            lastCalId = cal
            calRead = true
            _inj.value = resolveInj(prefs.injOverride, cal, read = true)
        }
    }

    /** Applies the user's model choice (null = auto, otherwise a model id) immediately. */
    fun setInjOverride(value: String?) {
        prefs.injOverride = value
        _inj.value = resolveInj(value, lastCalId, calRead)
    }

    /** INJ needs RPM and the active table's axis — MAP or throttle — every sweep. */
    private fun withInjPids(pids: List<Int>): List<Int> {
        val active = _inj.value as? InjState.Active ?: return pids
        return pids + listOf(0x0C, active.model.table.axisPid).filterNot { it in pids }
    }

    @SuppressLint("MissingPermission")
    fun connect(target: Target) {
        disconnect()
        prefs.lastTarget = target
        connectJob = scope.launch {
            try {
                val link = openLink(target) { step -> _conn.value = Conn.Busy(target, step) }
                val probe = runProbe(link)
                responsiveness.reset()
                _hidden.value = emptySet()
                publish(link, probe)
                startPolling()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                closeLink()
                _conn.value = Conn.Failed(target, e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /** Everything established by opening a link, kept for building [Conn.Ready]. */
    private data class Link(val target: Target, val version: String, val description: String?, val layout: String?)

    /**
     * Opens the transport and initialises the adapter — the half of connecting that a
     * reconnect must repeat. [onStep] narrates progress to the status bar; a retry passes
     * a no-op so the UI stays on [Conn.Reconnecting]. State learned per car (supported,
     * hidden, readings) is deliberately NOT reset here.
     */
    @SuppressLint("MissingPermission")
    private suspend fun openLink(target: Target, onStep: (String) -> Unit): Link {
        onStep("Opening ${target.kind.label} link")
        val t = when (target.kind) {
            LinkKind.DEMO -> DemoTransport()
            else -> {
                val manager = context.getSystemService(BluetoothManager::class.java)
                val adapter = manager?.adapter ?: throw LinkLostException("This device has no Bluetooth")
                val device = adapter.getRemoteDevice(target.address)
                if (target.kind == LinkKind.BLE) BleTransport(context, device) else ClassicTransport(device)
            }
        }
        transport = t
        t.open()
        val elm = Elm327(t)
        elm.onTraffic = { sent, received -> if (logTraffic) appendTerminal(sent, received) }
        val o = Obd(elm).also { it.protocolChoice = prefs.protocol }
        obd = o
        onStep("Setting up the adapter")
        val version = o.resetAdapter()
        val description = o.adapterDescription()
        _voltage.value = o.voltage()
        onStep("Talking to the car")
        return Link(target, version, description, (t as? BleTransport)?.layout)
    }

    /** Asks the car what it answers; needs the link [openLink] just established. */
    private suspend fun runProbe(@Suppress("UNUSED_PARAMETER") link: Link): Probe {
        val o = obd ?: throw LinkLostException("Not connected")
        return o.probe()
    }

    /** Publishes the probe result. `_supported` is written only when the car answered (RF6). */
    private suspend fun publish(link: Link, probe: Probe) {
        if (probe.online) {
            val o = obd ?: throw LinkLostException("Not connected")
            _supported.value = o.supported(1).filter(::isLivePid)
        }
        _conn.value = Conn.Ready(
            AdapterInfo(
                link.target, link.version, link.description,
                probe.protocol.ifEmpty { PROTOCOLS.first { it.first == prefs.protocol }.second },
                probe.online, probe.error, link.layout,
            ),
        )
        // Spec §4: detect only when the car actually answered; fire-and-forget (RF2).
        if (probe.online) detectInj()
    }

    /** Re-checks the car after the user switched the ignition on. */
    fun retryCar() {
        val ready = _conn.value as? Conn.Ready ?: return
        scope.launch {
            _conn.value = Conn.Busy(ready.info.target, "Talking to the car")
            val result = request { o ->
                val probe = o.probe()
                if (probe.online) _supported.value = o.supported(1).filter(::isLivePid)
                probe
            }
            result.onSuccess { probe ->
                _conn.value = Conn.Ready(ready.info.copy(protocol = probe.protocol, carOnline = probe.online, carError = probe.error))
            }
        }
    }

    /**
     * Tries every protocol on its own, for cars the automatic search misses. A protocol that
     * answers is kept as the user's choice, so the next connection uses it straight away.
     */
    fun scanProtocols() {
        val ready = _conn.value as? Conn.Ready ?: return
        scope.launch {
            val target = ready.info.target
            val result = request { o ->
                val tried = o.scanProtocols { n -> _conn.value = Conn.Busy(target, "Trying protocol $n of ${PROTOCOLS.size - 1}") }
                val found = tried.lastOrNull()?.takeIf { it.error == null }
                if (found != null) {
                    prefs.protocol = found.protocol
                    _supported.value = o.supported(1).filter(::isLivePid)
                }
                tried
            }
            result.onSuccess { tried ->
                val found = tried.lastOrNull()?.takeIf { it.error == null }
                _protocolScan.value = tried
                _conn.value = Conn.Ready(
                    ready.info.copy(
                        protocol = found?.name ?: ready.info.protocol,
                        carOnline = found != null,
                        carError = if (found != null) null else tried.lastOrNull()?.error ?: ready.info.carError,
                    ),
                )
            }.onFailure { if (_conn.value is Conn.Busy && obd != null) _conn.value = ready }
        }
    }

    fun disconnect() {
        _protocolScan.value = null
        connectJob?.cancel()
        reconnectJob?.cancel()
        pollJob?.cancel()
        stopRecording(offerSave = false)
        // Idle BEFORE closeLink: an in-flight request failing from this close must
        // see a non-Ready state, so linkLost's guard drops it (RF3, no retry).
        _conn.value = Conn.Idle
        closeLink()
        _supported.value = emptyList()
        responsiveness.reset()
        _hidden.value = emptySet()
        _readings.value = emptyMap()
        _voltage.value = null
        // INJ is learned per car; the next connection re-detects from scratch.
        _injReading.value = null
        lastCalId = null
        calRead = false
        _inj.value = resolveInj(prefs.injOverride, null, read = false)
    }

    private fun closeLink() {
        transport?.close()
        transport = null
        obd = null
    }

    /**
     * Runs one request against the car. A dropped link moves the app to the failed state;
     * a single timeout is reported to the caller without dropping the connection.
     */
    suspend fun <T> request(block: suspend (Obd) -> T): Result<T> {
        val o = obd ?: return Result.failure(LinkLostException("Not connected"))
        return try {
            Result.success(block(o))
        } catch (e: LinkLostException) {
            linkLost(e.message)
            Result.failure(e)
        } catch (e: ElmTimeoutException) {
            Result.failure(e)
        }
    }

    private fun linkLost(reason: String?) {
        val msg = "Connection lost${reason?.let { ": $it" } ?: ""}"
        when (val c = _conn.value) {
            // Only a live Ready link starts a retry: a reconnect already running
            // (Reconnecting) or an explicit disconnect (Idle) must not spawn another
            // loop (RF3).
            is Conn.Ready -> {
                pollJob?.cancel()
                closeLink()
                startReconnect(c.info.target, reason)
            }
            // A dying attempt (retryCar/scanProtocols mid-flight) must not hang the
            // spinner: land in Failed, but never reconnect — not a Ready link (N1/N2).
            is Conn.Busy -> {
                pollJob?.cancel()
                closeLink()
                _conn.value = Conn.Failed(c.target, msg)
            }
            else -> return
        }
    }

    /**
     * Re-opens the link with backoff until [ReconnectPolicy] is spent. Recording,
     * readings, supported PIDs and hidden state all survive: same car, same link —
     * the rule retryCar/scanProtocols already follow (RF2).
     */
    private fun startReconnect(target: Target, reason: String?) {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            var attempt = 1
            while (true) {
                val wait = ReconnectPolicy.delayMs(attempt) ?: break
                _conn.value = Conn.Reconnecting(target, attempt, ReconnectPolicy.MAX, reason)
                delay(wait)
                val ok = try {
                    val link = openLink(target) { /* narrate nowhere: stay on Reconnecting */ }
                    val probe = runProbe(link)
                    if (!probe.online) throw LinkLostException("the car is not answering")
                    publish(link, probe)
                    true
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    false
                }
                if (ok) {
                    startPolling()
                    return@launch
                }
                closeLink()
                attempt++
            }
            _conn.value = Conn.Failed(target, "Connection lost${reason?.let { ": $it" } ?: ""}")
        }
    }

    /** Gives up on the retry; the recording and everything else stay untouched. */
    fun cancelReconnect() {
        reconnectJob?.cancel()
        val r = _conn.value as? Conn.Reconnecting ?: return
        _conn.value = Conn.Failed(r.target, "Connection lost${r.reason?.let { ": $it" } ?: ""}")
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            var lastVoltage = 0L
            var timeouts = 0
            while (isActive) {
                val pids = watched
                val online = (_conn.value as? Conn.Ready)?.info?.carOnline == true
                if (!online) {
                    delay(300)
                } else {
                    // Hidden rows must heal even when the watch list looks empty.
                    val sweep = responsiveness.sweep(withInjPids(pids))
                    if (sweep.isEmpty()) {
                        delay(300)
                    } else {
                        val row = HashMap<Int, Reading>()
                        for (pid in sweep) {
                            if (!isActive || watched !== pids) break
                            val probed = pid !in pids
                            val result = request { it.readPid(pid) }
                            if (result.isFailure) {
                                if (obd == null) return@launch
                                // A probe miss is the ECU staying silent, not a dead link.
                                if (!probed && ++timeouts >= 3) {
                                    linkLost("the adapter stopped answering")
                                    return@launch
                                }
                                if (responsiveness.miss(pid)) _hidden.value = responsiveness.hiddenIds
                                continue
                            }
                            timeouts = 0
                            val bytes = result.getOrNull()
                            if (bytes == null) {
                                if (responsiveness.miss(pid)) _hidden.value = responsiveness.hiddenIds
                                continue
                            }
                            if (responsiveness.hit(pid)) _hidden.value = responsiveness.hiddenIds
                            val reading = pidInfo(pid).decode(bytes)
                            row[pid] = reading
                            _readings.update { it + (pid to reading) }
                        }
                        _injReading.value = (_inj.value as? InjState.Active)?.let { injFrom(row, it.model) }
                        _recording.value?.append(row)
                    }
                }
                val now = System.currentTimeMillis()
                if (now - lastVoltage > 5_000) {
                    lastVoltage = now
                    request { it.voltage() }.onSuccess { v -> if (v != null) _voltage.value = v }
                }
            }
        }
    }

    // Terminal ---------------------------------------------------------------------------------

    /** When true, every exchange (including polling) is mirrored into the terminal log. */
    @Volatile
    var logTraffic = false

    private fun appendTerminal(sent: String, received: String) {
        _terminal.update { (it + TermLine(true, sent) + TermLine(false, tidy(received))).takeLast(400) }
    }

    fun sendRaw(command: String) {
        if (command.isBlank()) return
        scope.launch {
            if (!logTraffic) _terminal.update { (it + TermLine(true, command.trim())).takeLast(400) }
            val r = request { it.raw(command) }
            if (!logTraffic) {
                val text = r.fold(::tidy) { it.message ?: "Error" }
                _terminal.update { (it + TermLine(false, text)).takeLast(400) }
            }
        }
    }

    /** The ELM327 ends lines with CR only; turn them into real lines and drop blanks. */
    private fun tidy(raw: String) = raw.split('\r', '\n').map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")

    fun clearTerminal() {
        _terminal.value = emptyList()
    }

    // Recording --------------------------------------------------------------------------------

    fun startRecording() {
        val pids = watched.ifEmpty { return }
        val cols = withInjPids(pids)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = RecordingLibrary.uniqueFile(File(context.filesDir, "recordings"), stamp)
        _recording.value = Recording(file, cols, injTable = (_inj.value as? InjState.Active)?.model?.table)
    }

    /** A finished log waiting for the user to choose where to save it. */
    private val _finishedLog = MutableStateFlow<File?>(null)
    val finishedLog: StateFlow<File?> = _finishedLog.asStateFlow()

    /**
     * Stops logging. Only an explicit user stop ([offerSave]) offers the file for
     * export; disconnect and a lost link leave it in the library, untouched.
     */
    fun stopRecording(offerSave: Boolean = false) {
        val r = _recording.value ?: return
        _recording.value = null
        if (r.rows == 0) { r.file.delete(); return }
        if (offerSave) _finishedLog.value = r.file
    }

    /** Clears the pending-export prompt; the file itself always stays in the library. */
    fun logHandled() {
        _finishedLog.value = null
    }
}

/** Small persistent settings. */
class Prefs(context: Context) {
    private val p = context.getSharedPreferences("hexdrive", Context.MODE_PRIVATE)

    var lastTarget: Target?
        get() {
            val kind = p.getString("kind", null)?.let { k -> LinkKind.entries.firstOrNull { it.name == k } } ?: return null
            return Target(kind, p.getString("address", "").orEmpty(), p.getString("name", "").orEmpty())
        }
        set(t) {
            p.edit().putString("kind", t?.kind?.name).putString("address", t?.address).putString("name", t?.name).apply()
        }

    /** ELM327 protocol number; 0 = automatic. */
    var protocol: Int
        get() = p.getInt("protocol", 0)
        set(v) = p.edit().putInt("protocol", v).apply()

    var dashboard: List<Int>
        get() = p.getString("dashboard", null)?.split(',')?.mapNotNull { it.toIntOrNull() } ?: listOf(0x0C, 0x0D, 0x05, 0x04)
        set(v) = p.edit().putString("dashboard", v.joinToString(",")).apply()

    var imperial: Boolean
        get() = p.getBoolean("imperial", false)
        set(v) = p.edit().putBoolean("imperial", v).apply()

    var maintenance: String?
        get() = p.getString("maintenance", null)
        set(v) = p.edit().putString("maintenance", v).apply()

    /** Model choice for the INJ readout: null = auto-detect, otherwise a model id. */
    var injOverride: String?
        get() = p.getString("injOverride", null)
        set(v) = p.edit().putString("injOverride", v).apply()
}

/**
 * One CSV log: one column per PID, one row per polling sweep. [injTable] is the model's table
 * captured when the recording starts — or null for no INJ column — so one file is written
 * against exactly one calibration even if the user switches models mid-recording.
 */
class Recording(val file: File, private val pids: List<Int>, private val injTable: FuelTable? = null) {
    private val start = System.currentTimeMillis()
    var rows = 0
        private set

    init {
        val header = listOf("time_s") + pids.map { p -> pidInfo(p).let { if (it.unit.isEmpty()) it.name else "${it.name} (${it.unit})" } } +
            if (injTable != null) listOf("INJ (ms)") else emptyList()
        file.writeText(header.joinToString(",") { "\"$it\"" } + "\n")
    }

    fun append(row: Map<Int, Reading>) {
        if (row.isEmpty()) return
        val t = (System.currentTimeMillis() - start) / 1000.0
        val cells = listOf(String.format(Locale.US, "%.2f", t)) + pids.map { p -> row[p]?.value?.let { String.format(Locale.US, "%.3f", it) }.orEmpty() } +
            if (injTable != null) listOf(injCell(row)) else emptyList()
        file.appendText(cells.joinToString(",") + "\n")
        rows++
    }

    /** INJ is computed from the row's RPM and the table's axis; not idle-gated — the CSV records what was read. */
    private fun injCell(row: Map<Int, Reading>): String {
        val table = injTable ?: return ""
        val rpm = row[0x0C]?.value ?: return ""
        val axis = row[table.axisPid]?.value ?: return ""
        return String.format(Locale.US, "%.3f", table.pulseMs(rpm, axis))
    }
}
