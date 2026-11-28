package de.grokbotgames.rechner.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.grokbotgames.rechner.data.AppSettings
import de.grokbotgames.rechner.data.Mode
import de.grokbotgames.rechner.data.ThemeChoice

const val SECURITY_FOOTER = "Sicherheit: Rechnet komplett offline · keine Internet-Berechtigung · keine Daten verlassen das Gerät"

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled, modifier = Modifier.semantics { contentDescription = title })
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) { content() }
    }
}

@Composable
fun SettingsScreen(s: AppSettings, historySize: Int, onChange: ((AppSettings) -> AppSettings) -> Unit, onClearHistory: () -> Unit) {
    FormPage("Einstellungen", "Jede Funktion lässt sich hier ein- und ausschalten. Mindestens ein Modus bleibt immer an.") {
        Section("Modi im Menü") {
            val on = s.enabledModes.size
            Mode.entries.forEachIndexed { i, m ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                SwitchRow(m.title, m.description, s.isOn(m), enabled = !(s.isOn(m) && on == 1)) { v ->
                    onChange { it.copy(enabledModes = if (v) it.enabledModes + m.id else it.enabledModes - m.id) }
                }
            }
        }
        Section("Standardrechner") {
            SwitchRow("Wissenschaftliche Tasten", "Wurzel, Potenz, π, Fakultät, sin/cos/tan, ln/log", s.scientific) { v -> onChange { it.copy(scientific = v) } }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            SwitchRow("Ergebnis-Vorschau beim Tippen", "Zeigt das Ergebnis schon vor dem Gleichzeichen", s.livePreview) { v -> onChange { it.copy(livePreview = v) } }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            SwitchRow("Tausenderpunkte im Ergebnis", "1.234.567,89 statt 1234567,89", s.thousands) { v -> onChange { it.copy(thousands = v) } }
        }
        Section("Bedienung & Darstellung") {
            SwitchRow("Haptisches Feedback", "Leichtes Vibrieren bei Tastendruck (ohne Zusatzberechtigung)", s.haptic) { v -> onChange { it.copy(haptic = v) } }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Chips(ThemeChoice.entries.map { it.label }, s.theme.ordinal, { i -> onChange { it.copy(theme = ThemeChoice.entries[i]) } }, "Farbschema")
        }
        Section("Verlauf") {
            Text("$historySize Einträge, nur auf diesem Gerät gespeichert.", style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onClearHistory, enabled = historySize > 0, modifier = Modifier.padding(top = 6.dp)) { Text("Verlauf leeren") }
        }
        Text(SECURITY_FOOTER, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

private fun versionName(ctx: Context): String = try {
    ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
} catch (_: Exception) { "?" }

@Composable
fun AboutScreen() {
    val ctx = LocalContext.current
    FormPage("Über & Sicherheit") {
        Text("Verlaufsrechner ${versionName(ctx)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Ein Rechner mit Verlauf: links die gespeicherten Rechnungen, rechts die aktuelle. Dazu Zins-, Darlehens-, Prozent-, MwSt- und Einheitenrechner.", style = MaterialTheme.typography.bodyMedium)
        Section("Sicherheit") {
            listOf(
                "Rechnet komplett offline. Die App hat keine Internet-Berechtigung.",
                "Keine weiteren Berechtigungen: kein Standort, keine Kontakte, kein Speicherzugriff, kein Mikrofon, keine Kamera.",
                "Kein Tracking, keine Werbung, keine Analyse, keine fremden Dienste.",
                "Der Verlauf liegt nur im privaten App-Speicher dieses Geräts. Cloud-Backup ist ausgeschaltet.",
                "Eigener, geprüfter Formel-Parser: Eingaben werden nie als Programmcode ausgeführt.",
                "Gerechnet wird mit BigDecimal, also ohne die typischen Rundungsfehler (0,1 + 0,2 = 0,3).",
            ).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp)) }
        }
        Section("Hinweis") {
            Text("Alle Finanzergebnisse sind Berechnungen ohne Gewähr und ersetzen keine Bankberechnung oder Beratung. Darlehensraten sind auf Cent gerundet; Banken können abweichende Rundungs- und Zinsmethoden verwenden.", style = MaterialTheme.typography.bodyMedium)
        }
        Text("Lizenz: Apache-2.0 · Quellcode: github.com/GrokBotGames/verlaufsrechner", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
