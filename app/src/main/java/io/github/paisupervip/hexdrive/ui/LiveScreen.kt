package io.github.paisupervip.hexdrive.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import io.github.paisupervip.hexdrive.AdapterInfo
import io.github.paisupervip.hexdrive.Conn
import io.github.paisupervip.hexdrive.RecordingLibrary
import io.github.paisupervip.hexdrive.Session
import io.github.paisupervip.hexdrive.obd.INJ_PID
import io.github.paisupervip.hexdrive.obd.INJ_SLOT
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.PCX150_LABEL
import io.github.paisupervip.hexdrive.obd.ProtocolTry
import io.github.paisupervip.hexdrive.obd.Reading
import io.github.paisupervip.hexdrive.obd.Units
import io.github.paisupervip.hexdrive.obd.fmt
import io.github.paisupervip.hexdrive.obd.gaugeSlots
import io.github.paisupervip.hexdrive.obd.milText
import io.github.paisupervip.hexdrive.obd.orderLive
import io.github.paisupervip.hexdrive.obd.pidInfo
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay

/** How many gauges the dashboard holds; the picker dialog fills these slots. */
private const val MAX_GAUGES = 8

@Composable
fun LiveScreen(session: Session, results: Results) {
    val conn by session.conn.collectAsState()
    when (val c = conn) {
        is Conn.Ready -> if (c.info.carOnline) Dashboard(session, results) else CarSilent(session, c.info)
        is Conn.Reconnecting -> Dashboard(session, results) // stop button + watched stay alive
        else -> ConnectScreen(session, c)
    }
}

@Composable
private fun CarSilent(session: Session, info: AdapterInfo) {
    val scan by session.protocolScan.collectAsState()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Panel {
            Text("อะแดปเตอร์พร้อมแล้ว แต่รถไม่ตอบสนอง", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.size(8.dp))
            info.carError?.let {
                Text("อะแดปเตอร์แจ้งว่า: $it", style = Mono, color = Palette.amber)
                Spacer(Modifier.size(8.dp))
            }
            Text(
                "• เปิดสวิตช์กุญแจ (หรือสตาร์ตเครื่องยนต์)\n" +
                    "• เสียบอะแดปเตอร์เข้าช่องให้แน่น\n" +
                    "• รถต้องรองรับ OBD-II/EOBD (ยุโรป: เบนซินปี 2001 ขึ้นไป ดีเซลปี 2004 ขึ้นไป; สหรัฐฯ ปี 1996 ขึ้นไป) " +
                    "รถดีเซลบางรุ่นที่เก่ากว่านั้น เช่น Peugeot และ Citroën HDi ก่อนปี 2004 อาจใช้เฉพาะโปรโตคอลของผู้ผลิต ซึ่งแอป ELM327 ทั่วไปไม่สามารถใช้งานได้\n" +
                    "• หากเลือกโปรโตคอลเองในเมนู รถยนต์ › อะแดปเตอร์ ให้ลองเลือกอัตโนมัติ",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.muted,
            )
            Spacer(Modifier.size(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = session::retryCar) { Text("ลองอีกครั้ง") }
                FilledTonalButton(onClick = session::scanProtocols) { Text("ทดลองทุกโปรโตคอล") }
            }
        }
        scan?.let { tried -> ProtocolScan(tried) }
    }
}

@Composable
private fun ProtocolScan(tried: List<ProtocolTry>) {
    val context = LocalContext.current
    Panel {
        Text("ผลการทดสอบแต่ละโปรโตคอล", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.size(4.dp))
        Text(
            "ไม่มีโปรโตคอลใดได้รับคำตอบ รถอาจไม่รองรับ OBD-II มาตรฐานผ่านช่องนี้ หรือยังไม่ได้เปิดสวิตช์กุญแจ",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.muted,
        )
        Spacer(Modifier.size(8.dp))
        tried.forEach { KeyValue(it.name, it.error ?: "ตอบสนอง", mono = true) }
        TextButton(onClick = {
            val text = tried.joinToString("\n") { "${it.name}: ${it.error ?: "answers"}" }
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("ค้นหาโปรโตคอล", text))
        }) { Text("คัดลอก") }
    }
}

@Composable
private fun Dashboard(session: Session, results: Results) {
    val supported by session.supported.collectAsState()
    val hidden by session.hidden.collectAsState()
    val readings by session.readings.collectAsState()
    val recording by session.recording.collectAsState()
    val inj by session.inj.collectAsState()
    val injReading by session.injReading.collectAsState()
    // The readout is shown at every rpm, so the gauge carries the value straight through.
    val injGaugeReading = injReading?.let { Reading(it.ms, fmt(it.ms, 2)) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var revealHidden by rememberSaveable { mutableStateOf(false) }
    var pickingInj by rememberSaveable { mutableStateOf(false) }
    var dashboard by remember { mutableStateOf(session.prefs.dashboard) }
    var picking by remember { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    val libraryDir = remember { File(context.filesDir, "recordings") }
    var library by remember { mutableStateOf(emptyList<File>()) }
    var showLibrary by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf<File?>(null) }
    var confirmingDelete by remember { mutableStateOf<File?>(null) }
    // RecordingLibrary.list() prunes header-only files, and a just-started recording
    // IS header-only until its first row — the library is only read while nothing records.
    val refreshLibrary: () -> Unit = {
        if (session.recording.value == null) library = RecordingLibrary.list(libraryDir)
    }
    LaunchedEffect(recording == null) { refreshLibrary() }
    val openLibrary: () -> Unit = {
        refreshLibrary()
        showLibrary = true
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val file = exporting
        if (uri != null && file != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            }
        }
        exporting = null
        refreshLibrary()
    }
    LaunchedEffect(exporting) { exporting?.let { exportLauncher.launch(it.name) } }

    // The vehicle decides what is listed; this only decides the order it is read in.
    // Hidden PIDs (the ECU stopped answering) are dropped from both lists — display
    // and watched alike — until they answer again.
    val ordered = orderLive(supported).filter { it !in hidden }
    val gaugeable = ordered.filter { pidInfo(it).gaugeable }
    // Keep the user's choices where the car supports them; fill gaps with what it does support.
    val slots = remember(dashboard, supported, hidden) {
        gaugeSlots(dashboard, gaugeable, MAX_GAUGES)
    }
    // INJ is a chosen slot value, not a pollable pid, so it never joins the watch list.
    val watched = if (showAll) ordered else slots.filter { it != INJ_SLOT }
    DisposableEffect(watched) {
        session.watch(watched)
        onDispose { session.watch(emptyList()) }
    }

    BoxWithConstraints {
        val columns = if (maxWidth >= 560.dp) 4 else 2
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                        listOf("มาตรวัด", "เซนเซอร์ทั้งหมด (${ordered.size})").forEachIndexed { i, label ->
                            SegmentedButton(
                                selected = showAll == (i == 1),
                                onClick = { showAll = i == 1 },
                                shape = SegmentedButtonDefaults.itemShape(i, 2),
                                colors = SegmentedButtonDefaults.colors(activeContainerColor = Palette.surfaceHigh, activeContentColor = Palette.sky, inactiveContainerColor = Palette.background),
                            ) { Text(label, maxLines = 1) }
                        }
                    }
                    if (hidden.isNotEmpty()) {
                        TextButton(onClick = {
                            revealHidden = !revealHidden
                            showAll = true // so the effect is visible from the gauges tab
                        }) { Text("แสดงที่ซ่อน (${hidden.size})", maxLines = 1) }
                    }
                }
            }
            if (!showAll) {
                if (slots.isEmpty()) item {
                    Text("รถคันนี้ไม่ส่งค่าข้อมูลสดแบบตัวเลข", color = Palette.muted)
                }
                items(slots.chunked(columns)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { pid ->
                            val openPicker = { picking = slots.indexOf(pid) }
                            if (pid == INJ_SLOT) {
                                Gauge(INJ_PID, injGaugeReading, Modifier.weight(1f), openPicker)
                            } else {
                                Gauge(pidInfo(pid), readings[pid], Modifier.weight(1f), openPicker)
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                item {
                    Text(
                        "แตะมาตรวัดเพื่อเลือกค่าที่ต้องการแสดง",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                item {
                    Panel(padding = 0) {
                        // Display-only: revealing hidden PIDs never feeds `watched`.
                        val displayed = if (revealHidden) orderLive(supported) else ordered
                        // The lamp is not a live PID, so it is not in `displayed`; it is shown only
                        // once the codes have actually been read (milText is null until then).
                        val lamp = milText(results.readiness)
                        if (lamp != null) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("หลอดไฟแสดงสถานะความผิดปกติ", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    lamp,
                                    style = MaterialTheme.typography.bodyMedium.merge(Numbers),
                                    color = Palette.sky,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f),
                                )
                            }
                            if (displayed.isNotEmpty()) HorizontalDivider(color = Palette.outline, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        displayed.forEachIndexed { i, pid ->
                            val info = pidInfo(pid)
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(info.display, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    readings[pid]?.let { Units.show(info, it) } ?: "…",
                                    style = MaterialTheme.typography.bodyMedium.merge(Numbers),
                                    color = Palette.sky,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f),
                                )
                            }
                            if (i < displayed.lastIndex) HorizontalDivider(color = Palette.outline, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        // Last row of the same panel, so it reads like every other value on screen.
                        if (inj is InjState.Active) {
                            if (displayed.isNotEmpty() || lamp != null) {
                                HorizontalDivider(color = Palette.outline, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("เวลาฉีดน้ำมัน", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    injReading?.let { "${fmt(it.ms, 2)} ms" } ?: "…",
                                    style = MaterialTheme.typography.bodyMedium.merge(Numbers),
                                    color = Palette.sky,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f),
                                )
                            }
                        }
                    }
                }
            }
            if (inj is InjState.Unmatched) item {
                TextButton(onClick = { pickingInj = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("เลือกตารางเชื้อเพลิงเพื่อแสดงค่า INJ")
                }
            }
            item { RecordButton(session, recording != null) }
            if (library.isNotEmpty()) {
                item {
                    TextButton(onClick = openLibrary, modifier = Modifier.fillMaxWidth()) {
                        Text("ไฟล์บันทึก (${library.size})")
                    }
                }
            }
        }
    }

    picking?.let { slot ->
        AlertDialog(
            onDismissRequest = { picking = null },
            confirmButton = { TextButton(onClick = { picking = null }) { Text("ปิด") } },
            title = { Text("เลือกค่าที่จะแสดงบนมาตรวัดนี้") },
            containerColor = Palette.surface,
            text = {
                // INJ joins the full list of values this car can show, so any slot can be
                // swapped to it — and swapped back to rpm, temperature, or anything else.
                val choices = if (inj is InjState.Active) gaugeable + INJ_SLOT else gaugeable
                LazyColumn {
                    items(choices) { pid ->
                        val info = if (pid == INJ_SLOT) INJ_PID else pidInfo(pid)
                        Text(
                            info.display + if (info.unit.isNotEmpty()) "  ·  ${Units.convert(0.0, info.unit).second}" else "",
                            color = if (pid in slots) Palette.sky else Palette.text,
                            modifier = Modifier.fillMaxWidth().clickable {
                                val next = slots.toMutableList()
                                val existing = next.indexOf(pid)
                                if (existing >= 0) next[existing] = next[slot] // swap rather than duplicate
                                if (slot < next.size) next[slot] = pid else next += pid
                                dashboard = next
                                session.prefs.dashboard = next
                                picking = null
                            }.padding(vertical = 12.dp),
                        )
                    }
                }
            },
        )
    }

    if (showLibrary) {
        AlertDialog(
            onDismissRequest = { showLibrary = false },
            confirmButton = { TextButton(onClick = { showLibrary = false }) { Text("ปิด") } },
            title = { Text("ไฟล์บันทึก") },
            containerColor = Palette.surface,
            text = {
                Column {
                    Text(
                        "${library.size} ไฟล์ · ${sizeLabel(library.sumOf { it.length() })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.muted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    if (library.isEmpty()) {
                        Text("ยังไม่มีไฟล์บันทึก", color = Palette.muted)
                    } else {
                        LazyColumn(Modifier.heightIn(max = 320.dp)) {
                            items(library, key = { it.name }) { file ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(stampLabel(file.name), color = Palette.text)
                                            Text(sizeLabel(file.length()), style = MaterialTheme.typography.bodySmall, color = Palette.muted)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { shareRecording(context, file) }) { Text("แชร์") }
                                        TextButton(onClick = { exporting = file }) { Text("บันทึกสำเนา") }
                                        TextButton(onClick = { confirmingDelete = file }) { Text("ลบ") }
                                    }
                                }
                            }
                        }
                    }
                }
            },
        )
    }

    confirmingDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { confirmingDelete = null },
            containerColor = Palette.surface,
            title = { Text("ลบไฟล์บันทึกนี้?") },
            text = { Text("${stampLabel(file.name)}\n${sizeLabel(file.length())}") },
            confirmButton = {
                TextButton(onClick = {
                    val deleted = file.delete()
                    confirmingDelete = null
                    // A full re-read prunes header-only files, which is unsafe while the
                    // live recording is header-only — drop the row from state instead.
                    if (session.recording.value == null) refreshLibrary()
                    else if (deleted) library = library.filterNot { it == file }
                }) { Text("ลบ") }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = null }) { Text("ยกเลิก") } },
        )
    }

    if (pickingInj) {
        var chosen by remember { mutableStateOf(session.prefs.injOverride) }
        AlertDialog(
            onDismissRequest = { pickingInj = false },
            containerColor = Palette.surface,
            title = { Text("เลือกตารางเชื้อเพลิง") },
            text = {
                Column {
                    Text(
                        "ระบบอ่านรหัสกล่องควบคุมอัตโนมัติไม่พบตารางที่รองรับ หรือคุณเคยปิดค่า INJ ไว้ — เลือกรุ่นรถเพื่อแสดงค่า",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.muted,
                    )
                    Spacer(Modifier.size(8.dp))
                    listOf(
                        null to "ตรวจจับอัตโนมัติ",
                        PCX150_K97F.id to PCX150_LABEL,
                        "off" to "ปิดการแสดงค่า INJ",
                    ).forEach { (key, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                chosen = key
                                session.setInjOverride(key)
                                pickingInj = false
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = chosen == key, onClick = null, modifier = Modifier.padding(10.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickingInj = false }) { Text("ปิด") } },
        )
    }
}

@Composable
private fun RecordButton(session: Session, active: Boolean) {
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(active) {
        seconds = 0
        while (active) {
            delay(1_000)
            seconds++
        }
    }
    if (active) {
        Button(
            onClick = { session.stopRecording(offerSave = true) },
            colors = ButtonDefaults.buttonColors(containerColor = Palette.crimson),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 14.dp),
        ) {
            Icon(Icons.Stop, null, Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text("หยุดบันทึก · ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}")
        }
    } else {
        FilledTonalButton(
            onClick = session::startRecording,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 14.dp),
        ) {
            Icon(Icons.Record, null, Modifier.size(14.dp), tint = Palette.crimson)
            Spacer(Modifier.size(8.dp))
            Text("บันทึกข้อมูลที่แสดงบนหน้าจอเป็นไฟล์ CSV")
        }
    }
}

/** `hexdrive-20261201-101500-1.csv` → `01/12/2026 10:15`; an unparseable name passes through. */
private fun stampLabel(name: String): String {
    val m = Regex("""hexdrive-(\d{8}-\d{6})(?:-\d+)?\.csv""").matchEntire(name) ?: return name
    return runCatching {
        STAMP_SHOW.format(STAMP_PARSE.parse(m.groupValues[1])!!)
    }.getOrDefault(name)
}

private fun sizeLabel(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024L -> String.format(Locale.US, "%.1f KB", bytes / 1_024.0)
    else -> "$bytes B"
}

/** Shares a CSV through the app's FileProvider; the chooser carries the read grant. */
private fun shareRecording(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "แชร์"))
    }
}

private val STAMP_PARSE = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
private val STAMP_SHOW = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
