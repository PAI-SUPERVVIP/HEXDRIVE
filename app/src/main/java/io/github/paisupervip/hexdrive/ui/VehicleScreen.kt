package io.github.paisupervip.hexdrive.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.paisupervip.hexdrive.BuildConfig
import io.github.paisupervip.hexdrive.Conn
import io.github.paisupervip.hexdrive.Session
import io.github.paisupervip.hexdrive.obd.AT_CHECKS
import io.github.paisupervip.hexdrive.obd.AtAnswer
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_LABEL
import io.github.paisupervip.hexdrive.obd.PROTOCOLS
import io.github.paisupervip.hexdrive.obd.TestResult
import io.github.paisupervip.hexdrive.obd.Units
import io.github.paisupervip.hexdrive.obd.pidInfo
import kotlinx.coroutines.launch

/** Mode $01 values that describe the car rather than change while driving. */
private val STATUS_PIDS = listOf(0x1C, 0x51, 0xA6, 0x31, 0x4E, 0x30, 0x21, 0x4D, 0x1F)

@Composable
fun VehicleScreen(session: Session, r: Results, notify: (String) -> Unit, openConnect: () -> Unit) {
    val conn by session.conn.collectAsState()
    val voltage by session.voltage.collectAsState()
    val supported by session.supported.collectAsState()
    val inj by session.inj.collectAsState()
    val ready = conn as? Conn.Ready
    val online = ready?.info?.carOnline == true
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }

    LaunchedEffect(online) {
        if (!online || r.vehicle != null) return@LaunchedEffect
        loading = true
        session.request { o ->
            r.vehicle = o.vehicleInfo()
            r.status = STATUS_PIDS.filter { it in supported }.mapNotNull { pid ->
                o.readPid(pid)?.let { bytes -> val info = pidInfo(pid); pid to Units.show(info, info.decode(bytes)) }
            }
        }.onFailure { notify(it.message ?: "Read failed") }
        loading = false
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!online) item {
            Panel(Modifier.widthIn(max = 720.dp)) {
                Text("เชื่อมต่อรถเพื่ออ่าน หมายเลขตัวถัง (VIN) กล่องควบคุม และผลการทดสอบบนรถ", color = Palette.muted)
                Spacer(Modifier.size(12.dp))
                FilledTonalButton(onClick = openConnect) { Text("เชื่อมต่อ") }
            }
        }
        if (online) {
            item { VinCard(r.vehicle?.vin, loading) }
            if (r.status.isNotEmpty()) {
                item { SectionHeader("สถานะ", Modifier.widthIn(max = 720.dp)) }
                item {
                    Panel(Modifier.widthIn(max = 720.dp)) {
                        r.status.forEach { (pid, text) -> KeyValue(pidInfo(pid).display, text) }
                    }
                }
            }
            r.vehicle?.ecus?.takeIf { it.isNotEmpty() }?.let { ecus ->
                item { SectionHeader("กล่องควบคุม · ${ecus.size}", Modifier.widthIn(max = 720.dp)) }
                ecus.forEach { e ->
                    item {
                        Panel(Modifier.widthIn(max = 720.dp)) {
                            Text(e.name ?: "ECU ${e.ecu}", style = MaterialTheme.typography.titleMedium)
                            KeyValue("ที่อยู่", e.ecu, mono = true)
                            e.calibrations.forEach { KeyValue("รหัสการปรับเทียบ", it, mono = true) }
                            if (inj is InjState.Active) KeyValue("ตารางเชื้อเพลิง (INJ)", PCX150_LABEL, mono = true)
                            e.cvns.forEach { KeyValue("ค่าตรวจสอบการปรับเทียบ (CVN)", it, mono = true) }
                        }
                    }
                }
            }
            item {
                SectionHeader("การทดสอบระบบตรวจสอบบนรถ", Modifier.widthIn(max = 720.dp)) {
                    if (testing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }
            item {
                TestsCard(r.tests, r.testsRan, testing) {
                    testing = true
                    scope.launch {
                        session.request { r.tests = it.tests() }.onFailure { notify(it.message ?: "Test read failed") }
                        r.testsRan = true
                        testing = false
                    }
                }
            }
        }
        item { SectionHeader("อะแดปเตอร์", Modifier.widthIn(max = 720.dp)) }
        item { AdapterCard(session, ready, voltage, r, notify) }
        item { SectionHeader("การตั้งค่า", Modifier.widthIn(max = 720.dp)) }
        item { SettingsCard(session) }
        item {
            Text(
                "HEXDRIVE ${BuildConfig.VERSION_NAME} · ซอฟต์แวร์เสรีภายใต้ GPL-3.0 · อ่านข้อมูล OBD-II มาตรฐานเท่านั้น",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.muted,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun VinCard(vin: String?, loading: Boolean) {
    val context = LocalContext.current
    Panel(Modifier.widthIn(max = 720.dp)) {
        Text("หมายเลขตัวถัง (VIN)", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp), color = Palette.muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    vin != null -> vin
                    loading -> "กำลังอ่าน…"
                    else -> "ไม่มีข้อมูลรายงาน"
                },
                style = MaterialTheme.typography.headlineSmall.merge(Numbers).copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                modifier = Modifier.weight(1f),
            )
            if (vin != null) IconButton(onClick = {
                context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("หมายเลขตัวถัง (VIN)", vin))
            }) { Icon(Icons.Copy, "คัดลอก หมายเลขตัวถัง (VIN)", tint = Palette.muted) }
        }
    }
}

@Composable
private fun TestsCard(tests: List<TestResult>?, ran: Boolean, running: Boolean, onRun: () -> Unit) {
    Panel(Modifier.widthIn(max = 720.dp)) {
        when {
            !ran -> {
                Text(
                    "The car's own self-tests จาก catalyst, oxygen sensors, EGR, misfire and more, with the limits it judges them against (service \$06).",
                    color = Palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.size(12.dp))
                FilledTonalButton(onClick = onRun, enabled = !running) { Text("อ่านผลการทดสอบ") }
            }
            tests == null -> Text("บัสของรถรุ่นนี้ (ก่อนยุค CAN) ส่งผลทดสอบในรูปแบบที่ HEXDRIVE ยังถอดรหัสไม่ได้ ใช้เทอร์มินัลร่วมกับบริการ 06 เพื่อดูข้อมูลดิบ", color = Palette.muted)
            tests.isEmpty() -> Text("รถไม่ได้รายงานผลการทดสอบ", color = Palette.muted)
            else -> {
                val failed = tests.count { !it.passed }
                Text(
                    if (failed == 0) "ทั้งหมด ${tests.size} รายการอยู่ในเกณฑ์" else "$failed จาก ${tests.size} รายการนอกเกณฑ์",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (failed == 0) Palette.emerald else Palette.crimson,
                )
                tests.groupBy { it.mid }.forEach { (_, group) ->
                    Spacer(Modifier.size(10.dp))
                    Text(group.first().midName, style = MaterialTheme.typography.labelLarge, color = Palette.sky)
                    group.forEach { t ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.tidName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${t.show(t.value)}   (limits ${t.show(t.min)} … ${t.show(t.max)})",
                                    style = MaterialTheme.typography.bodySmall.merge(Numbers),
                                    color = Palette.muted,
                                )
                            }
                            Pill(if (t.passed) "ผ่าน" else "ไม่ผ่าน", if (t.passed) Palette.emerald else Palette.crimson)
                        }
                    }
                }
                TextButton(onClick = onRun, enabled = !running) { Text("อ่านอีกครั้ง") }
            }
        }
    }
}

@Composable
private fun AdapterCard(session: Session, ready: Conn.Ready?, voltage: String?, r: Results, notify: (String) -> Unit) {
    Panel(Modifier.widthIn(max = 720.dp)) {
        if (ready == null) {
            Text("ยังไม่ได้เชื่อมต่อ", color = Palette.muted)
            return@Panel
        }
        val i = ready.info
        KeyValue("อุปกรณ์", i.target.name)
        KeyValue("การเชื่อมต่อ", i.target.kind.label)
        if (i.target.address != "demo") KeyValue("ที่อยู่", i.target.address, mono = true)
        KeyValue("ชิป", i.version)
        i.description?.let { KeyValue("คำอธิบาย", it) }
        i.layout?.let { KeyValue("บริการ GATT", it, mono = true) }
        KeyValue("โปรโตคอล", if (i.carOnline) i.protocol else "—")
        voltage?.let { KeyValue("แรงดันแบตเตอรี่ (ที่ช่อง OBD)", it) }
        HorizontalDivider(color = Palette.outline, modifier = Modifier.padding(vertical = 12.dp))
        AdapterCheck(session, r, notify)
    }
}

/** Which ELM327 commands the adapter really understands, version by version. */
@Composable
private fun AdapterCheck(session: Session, r: Results, notify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val run: () -> Unit = {
        progress = 0 to AT_CHECKS.size
        scope.launch {
            session.request { o -> r.adapterReport = o.checkAdapter { done, total -> progress = done to total } }
                .onFailure { notify(it.message ?: "ตรวจสอบไม่สำเร็จ") }
            progress = null
        }
    }
    val report = r.adapterReport
    progress?.let { (done, total) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Text("กำลังตรวจสอบคำสั่ง $done จาก $total…", color = Palette.muted, modifier = Modifier.padding(start = 12.dp))
        }
        return
    }
    if (report == null) {
        Text(
            "ทดสอบว่าอะแดปเตอร์รองรับคำสั่ง ELM327 ใดจริงบ้าง ตั้งแต่ v1.0 ถึง v2.2 อะแดปเตอร์เลียนแบบหลายรุ่นแจ้งเวอร์ชันเกินความสามารถจริง ใช้เวลาไม่กี่วินาทีและไม่เปลี่ยนแปลงการตั้งค่าถาวร",
            color = Palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.size(12.dp))
        FilledTonalButton(onClick = run) { Text("ตรวจสอบอะแดปเตอร์") }
        return
    }
    Text(report.verdict, style = MaterialTheme.typography.titleSmall, color = if (report.honest) Palette.emerald else Palette.amber)
    Spacer(Modifier.size(6.dp))
    Text(
        if (report.missingForApp.isEmpty()) "คำสั่งทั้งหมดที่ HEXDRIVE ใช้งานสามารถทำงานได้"
        else "HEXDRIVE จำเป็นต้องใช้คำสั่งเหล่านี้ แต่ไม่สามารถทำงานได้: ${report.missingForApp.joinToString { it.removePrefix("AT") }}",
        style = MaterialTheme.typography.bodySmall,
        color = if (report.missingForApp.isEmpty()) Palette.emerald else Palette.crimson,
    )
    Spacer(Modifier.size(8.dp))
    report.byVersion.forEach { (v, rs) ->
        val bad = rs.filter { it.answer != AtAnswer.YES }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("v$v", style = MaterialTheme.typography.bodyMedium.merge(Numbers))
                if (bad.isNotEmpty()) Text(
                    "ไม่รองรับ: " + bad.joinToString { "${it.check.command.removePrefix("AT")} (${it.check.purpose})" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.muted,
                )
            }
            Pill(
                if (bad.isEmpty()) "${rs.size} จาก ${rs.size}" else "${rs.size - bad.size} จาก ${rs.size}",
                when {
                    bad.isEmpty() -> Palette.emerald
                    bad.size == rs.size -> Palette.crimson
                    else -> Palette.amber
                },
            )
        }
    }
    Row {
        TextButton(onClick = {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("รายงานอะแดปเตอร์", report.asText()))
            notify("คัดลอกรายงานแล้ว")
        }) { Text("คัดลอกรายงาน") }
        TextButton(onClick = run) { Text("ตรวจสอบอีกครั้ง") }
    }
}

@Composable
private fun SettingsCard(session: Session) {
    var protocol by remember { mutableIntStateOf(session.prefs.protocol) }
    var choosing by remember { mutableStateOf(false) }
    Panel(Modifier.widthIn(max = 720.dp), padding = 0) {
        Row(
            Modifier.fillMaxWidth().clickable { choosing = true }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("โปรโตคอล")
                Text(PROTOCOLS.first { it.first == protocol }.second, style = MaterialTheme.typography.bodySmall, color = Palette.muted)
            }
        }
        HorizontalDivider(color = Palette.outline, modifier = Modifier.padding(horizontal = 16.dp))
        Row(
            Modifier.fillMaxWidth().clickable {
                Units.imperial = !Units.imperial
                session.prefs.imperial = Units.imperial
            }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("หน่วยอิมพีเรียล")
                Text("ไมล์ต่อชั่วโมง, °F, ไมล์, psi", style = MaterialTheme.typography.bodySmall, color = Palette.muted)
            }
            Switch(
                checked = Units.imperial,
                onCheckedChange = {
                    Units.imperial = it
                    session.prefs.imperial = it
                },
                colors = SwitchDefaults.colors(checkedTrackColor = Palette.sky),
            )
        }
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            containerColor = Palette.surface,
            title = { Text("โปรโตคอล") },
            text = {
                Column {
                    Text(
                        "โหมดอัตโนมัติเหมาะกับรถเกือบทุกรุ่น จะมีผลเมื่อเชื่อมต่อครั้งถัดไป",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.muted,
                    )
                    Spacer(Modifier.size(8.dp))
                    PROTOCOLS.forEach { (n, name) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                protocol = n
                                session.prefs.protocol = n
                                choosing = false
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = protocol == n, onClick = null, modifier = Modifier.padding(10.dp))
                            Text(name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text("ปิด") } },
        )
    }
}
