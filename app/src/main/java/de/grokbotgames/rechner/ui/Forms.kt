package de.grokbotgames.rechner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.rechner.engine.CalcException
import de.grokbotgames.rechner.engine.Fmt
import java.math.BigDecimal

/** Speichert einen Verlaufseintrag: Beschreibung, Ergebnistext, Zahlenwert. */
typealias SaveFn = (expr: String, result: String, value: String?) -> Unit

/** Scrollender Rahmen für alle Modus-Seiten. */
@Composable
fun FormPage(title: String, hint: String? = null, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
fun NumField(
    label: String, value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(),
    suffix: String? = null, signed: Boolean = false, enabled: Boolean = true, placeholder: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValue(Fmt.filterInput(it, signed)) },
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        modifier = modifier.semantics { contentDescription = label },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        suffix = suffix?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        trailingIcon = if (signed) {
            { TextButton(onClick = { onValue(if (value.startsWith("-")) value.drop(1) else "-$value") }) { Text("±", fontSize = 18.sp) } }
        } else null,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(options: List<String>, selected: Int, onSelect: (Int) -> Unit, label: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { i, o -> FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(o) }) }
        }
    }
}

/** Ergebnis-Zustand einer Berechnung. */
sealed interface Calc<out T> {
    data class Ok<T>(val value: T) : Calc<T>
    data class Msg(val text: String, val isError: Boolean) : Calc<Nothing>
}

inline fun <T> calc(block: () -> T): Calc<T> = try {
    Calc.Ok(block())
} catch (e: CalcException) {
    Calc.Msg(e.message ?: "Fehler", !(e.message ?: "").startsWith("Bitte"))
} catch (e: ArithmeticException) {
    Calc.Msg("Rechenfehler", true)
} catch (e: NumberFormatException) {
    Calc.Msg("Ungültige Eingabe", true)
}

@Composable
fun MessageCard(m: Calc.Msg) {
    Card(colors = CardDefaults.cardColors(
        containerColor = if (m.isError) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (m.isError) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
    ), modifier = Modifier.fillMaxWidth()) {
        Text(m.text, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ResultCard(label: String, main: String, rows: List<Pair<String, String>> = emptyList(), save: (() -> Unit)? = null, saveKey: Any = main) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(main, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { contentDescription = "Ergebnis $main" })
            if (rows.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f))
                rows.forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
                    }
                }
            }
            if (save != null) SaveButton(saveKey, save)
        }
    }
}

@Composable
fun SaveButton(key: Any, onSave: () -> Unit) {
    var saved by remember(key) { mutableStateOf(false) }
    Button(onClick = { onSave(); saved = true }, enabled = !saved, modifier = Modifier.padding(top = 6.dp)) {
        Text(if (saved) "Im Verlauf gespeichert ✓" else "In Verlauf speichern")
    }
}

@Composable
fun YearTable(headers: List<String>, rows: List<List<String>>) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                headers.forEachIndexed { i, h ->
                    Text(h, Modifier.weight(if (i == 0) 0.55f else 1f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = if (i == 0) TextAlign.Start else TextAlign.End)
                }
            }
            HorizontalDivider()
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    r.forEachIndexed { i, c ->
                        Text(c, Modifier.weight(if (i == 0) 0.55f else 1f), fontSize = 12.sp, textAlign = if (i == 0) TextAlign.Start else TextAlign.End)
                    }
                }
            }
        }
    }
}

@Composable
fun SmallButtonRow(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
fun OutlinedPick(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) { Text(text, maxLines = 1) }
}

fun bd(s: String): BigDecimal? = Fmt.parse(s)
