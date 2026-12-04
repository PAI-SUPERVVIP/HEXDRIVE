package io.github.paisupervip.hexdrive.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.paisupervip.hexdrive.Session
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.LEGACY_CATALOG_IDS
import io.github.paisupervip.hexdrive.obd.injChoices

/** Shown only while auto has nothing to report — an active model has nothing to explain. */
private const val UNMATCHED_HINT =
    "ระบบอ่านรหัสกล่องควบคุมอัตโนมัติไม่พบรุ่นที่รองรับ — เลือกรุ่นรถเพื่อแสดงค่า"

/**
 * The one "choose the vehicle model" menu: auto, then every model in the catalog — the
 * top bar and the live screen's unmatched hint both open it, and the entries come from
 * [injChoices] so the wording can only ever originate in the catalog.
 */
@Composable
fun InjPickerDialog(session: Session, onDismiss: () -> Unit) {
    val inj by session.inj.collectAsState()
    // Old installs stored a legacy id; light the catalog row it now lives on.
    var chosen by remember { mutableStateOf(session.prefs.injOverride?.let { LEGACY_CATALOG_IDS[it] ?: it }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.surface,
        title = { Text("เลือกรุ่นรถ") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                if (inj is InjState.Unmatched) {
                    Text(UNMATCHED_HINT, style = MaterialTheme.typography.bodySmall, color = Palette.muted)
                    Spacer(Modifier.size(8.dp))
                }
                injChoices().forEach { (key, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            chosen = key
                            session.setInjOverride(key)
                            onDismiss()
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = chosen == key, onClick = null, modifier = Modifier.padding(10.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("ปิด") } },
    )
}
