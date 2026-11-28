package de.grokbotgames.rechner.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.rechner.data.HistoryEntry
import de.grokbotgames.rechner.data.Mode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFmt = DateTimeFormatter.ofPattern("dd.MM. HH:mm", Locale.GERMANY)

fun formatTime(ms: Long): String = timeFmt.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

fun sortedHistory(list: List<HistoryEntry>): List<HistoryEntry> =
    list.sortedWith(compareByDescending<HistoryEntry> { it.pinned }.thenByDescending { it.time })

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryPanel(
    entries: List<HistoryEntry>,
    haptic: Boolean,
    compactToggle: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onUse: (HistoryEntry) -> Unit,
    onRequestRename: (HistoryEntry) -> Unit,
    onPin: (Long) -> Unit,
    onRequestDelete: (HistoryEntry) -> Unit,
    onRequestClear: () -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val hf = LocalHapticFeedback.current
    var menuFor by remember { mutableStateOf<Long?>(null) }
    val items = sortedHistory(entries)
    val listState = rememberLazyListState()
    LaunchedEffect(items.firstOrNull()?.id) { listState.scrollToItem(0) }

    Column(modifier.semantics { contentDescription = "Verlauf" }) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Verlauf", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (items.isNotEmpty()) TextButton(onClick = { onRequestClear() }) { Text("Leeren") }
            if (compactToggle) TextButton(onClick = onToggleExpand) { Text(if (expanded) "Weniger ▴" else "Mehr ▾") }
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Noch keine Rechnungen. Ergebnisse mit = oder „In Verlauf speichern“ erscheinen hier.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), state = listState, verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                items(items, key = { it.id }) { e ->
                    Box {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (e.pinned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().combinedClickable(
                                onClick = { if (haptic) hf.performHapticFeedback(HapticFeedbackType.TextHandleMove); onUse(e) },
                                onLongClick = { if (haptic) hf.performHapticFeedback(HapticFeedbackType.LongPress); menuFor = e.id },
                                onLongClickLabel = "Menü",
                            ).semantics { contentDescription = (e.name ?: "") + " " + e.expr + " ergibt " + e.result },
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    val tag = Mode.entries.firstOrNull { it.id == e.kind }?.title ?: ""
                                    Text(
                                        (if (e.pinned) "📌 " else "") + (e.name ?: tag),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary, fontWeight = if (e.name != null) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(e.expr, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatTime(e.time), fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                }
                                Text(
                                    "= " + e.result, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(start = 8.dp).widthIn(max = 170.dp),
                                    textAlign = TextAlign.End, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        DropdownMenu(expanded = menuFor == e.id, onDismissRequest = { menuFor = null }) {
                            DropdownMenuItem(text = { Text("Benennen") }, onClick = { menuFor = null; onRequestRename(e) })
                            DropdownMenuItem(text = { Text(if (e.pinned) "Lösen" else "Anheften") }, onClick = { menuFor = null; onPin(e.id) })
                            DropdownMenuItem(text = { Text("Kopieren") }, onClick = {
                                menuFor = null
                                clipboard.setText(AnnotatedString(e.expr + " = " + e.result)); onCopied()
                            })
                            DropdownMenuItem(text = { Text("Löschen") }, onClick = { menuFor = null; onRequestDelete(e) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryDialogs(
    renaming: HistoryEntry?, deleting: HistoryEntry?, clearing: Boolean, count: Int,
    onDismiss: () -> Unit, onRename: (Long, String) -> Unit, onDelete: (Long) -> Unit, onClear: () -> Unit,
) {
    renaming?.let { e ->
        var text by remember(e.id) { mutableStateOf(e.name ?: "") }
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Rechnung benennen") },
            text = { OutlinedTextField(text, { text = it.take(60) }, singleLine = true, label = { Text("Name") }, modifier = Modifier.semantics { contentDescription = "Name" }) },
            confirmButton = { TextButton(onClick = { onRename(e.id, text); onDismiss() }) { Text("Speichern") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
        )
    }
    deleting?.let { e ->
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Eintrag löschen?") },
            text = { Text(e.expr + " = " + e.result + "\n\nDu kannst das gleich noch rückgängig machen.") },
            confirmButton = { TextButton(onClick = { onDelete(e.id); onDismiss() }) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
        )
    }
    if (clearing) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Ganzen Verlauf leeren?") },
            text = { Text("Alle $count Einträge werden gelöscht. Du kannst das gleich noch rückgängig machen.") },
            confirmButton = { TextButton(onClick = { onClear(); onDismiss() }) { Text("Leeren") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
        )
    }
}
