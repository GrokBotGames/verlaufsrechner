package de.grokbotgames.rechner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.rechner.engine.CalcModel
import de.grokbotgames.rechner.engine.CalcState
import de.grokbotgames.rechner.engine.Fmt

private enum class KeyKind { DIGIT, OP, FUNC, CLEAR, EQUALS }

private class Key(val label: String, val code: String = label, val kind: KeyKind = KeyKind.DIGIT, val weight: Float = 1f, val desc: String = label)

@Composable
fun CalculatorScreen(
    state: CalcState,
    scientific: Boolean,
    livePreview: Boolean,
    thousands: Boolean,
    haptic: Boolean,
    compact: Boolean,
    onKey: (String) -> Unit,
    onEquals: () -> Unit,
) {
    val rows = buildList {
        if (scientific) {
            add(listOf(Key("√", "√(", KeyKind.FUNC, desc = "Wurzel"), Key("x²", "x²", KeyKind.FUNC, desc = "Quadrat"), Key("xʸ", "^", KeyKind.FUNC, desc = "Potenz"), Key("π", "π", KeyKind.FUNC, desc = "Pi"), Key("n!", "!", KeyKind.FUNC, desc = "Fakultät")))
            add(listOf(Key("sin", "sin(", KeyKind.FUNC), Key("cos", "cos(", KeyKind.FUNC), Key("tan", "tan(", KeyKind.FUNC), Key("ln", "ln(", KeyKind.FUNC), Key("log", "log(", KeyKind.FUNC)))
        }
        add(listOf(Key("AC", kind = KeyKind.CLEAR, desc = "Alles löschen"), Key("(", kind = KeyKind.OP, desc = "Klammer auf"), Key(")", kind = KeyKind.OP, desc = "Klammer zu"), Key("⌫", kind = KeyKind.CLEAR, desc = "Löschen"), Key("÷", kind = KeyKind.OP, desc = "geteilt")))
        add(listOf(Key("7"), Key("8"), Key("9"), Key("%", kind = KeyKind.OP, desc = "Prozent"), Key("×", kind = KeyKind.OP, desc = "mal")))
        add(listOf(Key("4"), Key("5"), Key("6"), Key("±", kind = KeyKind.OP, desc = "Vorzeichen"), Key("−", kind = KeyKind.OP, desc = "minus")))
        add(listOf(Key("1"), Key("2"), Key("3"), Key(",", desc = "Komma"), Key("+", kind = KeyKind.OP, desc = "plus")))
        add(listOf(Key("0", weight = 2f), Key("=", kind = KeyKind.EQUALS, weight = 3f, desc = "Gleich")))
    }
    val hf = LocalHapticFeedback.current
    val preview = if (livePreview) CalcModel.preview(state) else null

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)) {
        // Anzeige
        Column(Modifier.fillMaxWidth().weight(if (compact) 0.8f else 1.1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Bottom) {
            if (state.lastExpr.isNotEmpty() && state.fresh) {
                Text(state.lastExpr + " =", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val len = state.expr.length
            val size = when { compact && len <= 14 -> 28.sp; compact -> 20.sp; len <= 11 -> 40.sp; len <= 18 -> 30.sp; len <= 30 -> 22.sp; else -> 17.sp }
            Text(
                if (state.expr.isEmpty()) "0" else state.expr,
                fontSize = size, fontWeight = FontWeight.Light, textAlign = TextAlign.End, maxLines = 3, overflow = TextOverflow.Ellipsis,
                color = if (state.expr.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Anzeige " + state.expr },
            )
            val sub = when {
                state.error != null -> state.error to true
                preview != null -> ("= " + Fmt.num(preview, 10, thousands)) to false
                else -> "" to false
            }
            Text(
                sub.first.ifEmpty { " " }, fontSize = if (compact) 14.sp else 20.sp,
                color = if (sub.second) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { contentDescription = "Vorschau " + sub.first },
            )
        }
        // Tasten
        Column(Modifier.fillMaxWidth().weight(if (compact) 3.2f else 3.6f), verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)) {
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)) {
                    r.forEach { k ->
                        KeyButton(k, Modifier.weight(k.weight).fillMaxSize(), compact) {
                            if (haptic) hf.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (k.kind == KeyKind.EQUALS) onEquals() else onKey(k.code)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyButton(k: Key, modifier: Modifier, compact: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (k.kind) {
        KeyKind.DIGIT -> cs.surfaceContainerHigh to cs.onSurface
        KeyKind.OP -> cs.secondaryContainer to cs.onSecondaryContainer
        KeyKind.FUNC -> cs.surfaceContainer to cs.primary
        KeyKind.CLEAR -> cs.tertiaryContainer to cs.onTertiaryContainer
        KeyKind.EQUALS -> cs.primary to cs.onPrimary
    }
    Box(
        modifier.clip(RoundedCornerShape(if (compact) 10.dp else 16.dp)).background(bg).clickable(onClick = onClick)
            .semantics { contentDescription = k.desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(k.label, color = fg, fontSize = if (k.kind == KeyKind.FUNC) (if (compact) 14.sp else 16.sp) else (if (compact) 18.sp else 24.sp), fontWeight = FontWeight.Medium)
    }
}
