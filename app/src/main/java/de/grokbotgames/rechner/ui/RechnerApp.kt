package de.grokbotgames.rechner.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.rechner.MainViewModel
import de.grokbotgames.rechner.Screen
import de.grokbotgames.rechner.data.Mode
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RechnerApp(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val history by vm.history.collectAsState()
    val screen = vm.screen
    val snack = remember { SnackbarHostState() }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val stateHolder = rememberSaveableStateHolder()
    var renaming by remember { mutableStateOf<de.grokbotgames.rechner.data.HistoryEntry?>(null) }
    var deleting by remember { mutableStateOf<de.grokbotgames.rechner.data.HistoryEntry?>(null) }
    var clearing by remember { mutableStateOf(false) }

    LaunchedEffect(vm.message) {
        vm.message?.let { snack.showSnackbar(it); vm.message = null }
    }

    fun deleteWithUndo(id: Long) {
        vm.delete(id)
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            val r = snack.showSnackbar("Eintrag gelöscht", actionLabel = "Rückgängig", withDismissAction = true)
            if (r == SnackbarResult.ActionPerformed) vm.undoDelete()
        }
    }

    fun clearWithUndo() {
        vm.clearHistory()
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            val r = snack.showSnackbar("Verlauf geleert", actionLabel = "Rückgängig", withDismissAction = true)
            if (r == SnackbarResult.ActionPerformed) vm.undoClear()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
                    Text("Verlaufsrechner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 4.dp))
                    Text("Modus wählen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, bottom = 12.dp))
                    settings.modes.forEach { m ->
                        NavigationDrawerItem(
                            label = { Text(m.title) },
                            icon = { Glyph(m.glyph) },
                            selected = screen == Screen.ModeScreen(m),
                            onClick = { vm.open(Screen.ModeScreen(m)); scope.launch { drawer.close() } },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp, horizontal = 24.dp))
                    NavigationDrawerItem(label = { Text("Einstellungen") }, icon = { Glyph("⚙") }, selected = screen == Screen.Settings,
                        onClick = { vm.open(Screen.Settings); scope.launch { drawer.close() } }, modifier = Modifier.padding(horizontal = 12.dp))
                    NavigationDrawerItem(label = { Text("Über & Sicherheit") }, icon = { Glyph("i") }, selected = screen == Screen.About,
                        onClick = { vm.open(Screen.About); scope.launch { drawer.close() } }, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                // Kopfzeile
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { drawer.open() } }, modifier = Modifier.semantics { contentDescription = "Menü" }) {
                        Icon(Icons.Filled.Menu, contentDescription = null)
                    }
                    Text(
                        when (screen) {
                            is Screen.ModeScreen -> screen.mode.title
                            Screen.Settings -> "Einstellungen"
                            Screen.About -> "Über & Sicherheit"
                        },
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    )
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val totalH = maxHeight
                    val wide = maxWidth > maxHeight && maxWidth >= 540.dp
                    val imeUp = WindowInsets.isImeVisible
                    val compact = maxHeight < 330.dp || (wide && maxHeight < 420.dp)

                    val historyPanel: @Composable (Modifier, Boolean) -> Unit = { mod, toggle ->
                        HistoryPanel(
                            entries = history, haptic = settings.haptic, compactToggle = toggle, expanded = expanded,
                            onToggleExpand = { expanded = !expanded },
                            onUse = { e ->
                                if (!vm.useEntry(e)) vm.message = if (e.value == null) "Dieser Eintrag hat keinen einzelnen Zahlenwert." else "Der Standardrechner ist ausgeschaltet (Einstellungen)."
                            },
                            onRequestRename = { renaming = it }, onPin = vm::togglePin, onRequestDelete = { deleting = it }, onRequestClear = { clearing = true },
                            onCopied = { vm.message = "Kopiert" },
                            modifier = mod,
                        )
                    }
                    val content: @Composable (Modifier) -> Unit = { mod ->
                        Box(mod) {
                            stateHolder.SaveableStateProvider(screen.toString()) {
                                ScreenContent(vm, screen, compact, wide)
                            }
                        }
                    }
                    if (wide) {
                        Row(Modifier.fillMaxSize()) {
                            historyPanel(Modifier.weight(0.4f).fillMaxHeight(), false)
                            VerticalDivider()
                            content(Modifier.weight(0.6f).fillMaxHeight())
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            AnimatedVisibility(visible = !imeUp) {
                                Column {
                                    historyPanel(Modifier.fillMaxWidth().height(if (expanded) totalH * 0.5f else totalH * 0.27f), true)
                                    HorizontalDivider()
                                }
                            }
                            content(Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }
                // Fußzeile
                Text(
                    SECURITY_FOOTER, fontSize = 10.sp, lineHeight = 12.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 10.dp, vertical = 4.dp)
                        .semantics { contentDescription = SECURITY_FOOTER },
                )
            }
            HistoryDialogs(renaming, deleting, clearing, history.size,
                onDismiss = { renaming = null; deleting = null; clearing = false },
                onRename = vm::rename, onDelete = ::deleteWithUndo, onClear = ::clearWithUndo)
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 36.dp))
        }
    }
}

@Composable
private fun ScreenContent(vm: MainViewModel, screen: Screen, compact: Boolean, wide: Boolean) {
    val settings by vm.settings.collectAsState()
    val history by vm.history.collectAsState()
    val save: SaveFn = { expr, result, value ->
        vm.addEntry(expr, result, value, (screen as? Screen.ModeScreen)?.mode?.id ?: "standard")
    }
    when (screen) {
        is Screen.ModeScreen -> when (screen.mode) {
            Mode.STANDARD -> CalculatorScreen(vm.calc, settings.scientific, settings.livePreview, settings.thousands, settings.haptic, compact, vm::press, vm::equalsPressed)
            Mode.ZINS -> InterestScreen(save)
            Mode.SPAR -> SavingsScreen(save)
            Mode.DARLEHEN -> LoanScreen(save)
            Mode.PROZENT -> PercentScreen(save)
            Mode.MWST -> VatScreen(save)
            Mode.RABATT -> DiscountScreen(save)
            Mode.EINHEITEN -> UnitsScreen(save)
        }
        Screen.Settings -> SettingsScreen(settings, history.size, vm::updateSettings) {
            vm.clearHistory(); vm.message = "Verlauf geleert"
        }
        Screen.About -> AboutScreen()
    }
}

@Composable
private fun Glyph(text: String) {
    Box(
        Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer) }
}
