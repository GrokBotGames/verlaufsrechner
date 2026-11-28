package de.grokbotgames.rechner

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.grokbotgames.rechner.data.AppSettings
import de.grokbotgames.rechner.data.HistoryEntry
import de.grokbotgames.rechner.data.Mode
import de.grokbotgames.rechner.data.Store
import de.grokbotgames.rechner.engine.CalcModel
import de.grokbotgames.rechner.engine.CalcState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.math.BigDecimal

sealed interface Screen {
    data class ModeScreen(val mode: Mode) : Screen
    data object Settings : Screen
    data object About : Screen
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()
    var loaded by mutableStateOf(false); private set

    var screen: Screen by mutableStateOf(Screen.ModeScreen(Mode.STANDARD))
        private set
    var calc by mutableStateOf(CalcState())
        private set
    /** Einmalige Meldungen für die Snackbar. */
    var message by mutableStateOf<String?>(null)
    var lastDeleted: Pair<Int, HistoryEntry>? = null
        private set
    private var clearedBackup: List<HistoryEntry>? = null

    init {
        viewModelScope.launch {
            _settings.value = store.settings.first()
            _history.value = store.history.first()
            val enabled = _settings.value.modes
            if (enabled.isNotEmpty() && (screen as? Screen.ModeScreen)?.mode !in enabled) screen = Screen.ModeScreen(enabled.first())
            loaded = true
        }
    }

    // ───── Navigation ─────
    fun open(s: Screen) { screen = s }

    // ───── Standardrechner ─────
    fun press(key: String) { calc = CalcModel.press(calc, key) }

    fun equalsPressed() {
        val (st, out) = CalcModel.equals(calc)
        calc = st
        if (out != null) addEntry(out.expr, de.grokbotgames.rechner.engine.Fmt.num(out.result, 10, _settings.value.thousands),
            de.grokbotgames.rechner.engine.Fmt.plain(out.result), Mode.STANDARD.id)
    }

    // ───── Verlauf ─────
    fun addEntry(expr: String, result: String, value: String?, kind: String) {
        val now = System.currentTimeMillis()
        val e = HistoryEntry(id = now * 1000 + (0..999).random(), expr = expr, result = result, value = value, kind = kind, time = now)
        val list = (listOf(e) + _history.value).let { trim(it) }
        persistHistory(list)
    }

    private fun trim(list: List<HistoryEntry>): List<HistoryEntry> {
        val max = 500
        if (list.size <= max) return list
        val keep = ArrayList<HistoryEntry>()
        var unpinned = 0
        for (e in list) { if (e.pinned) keep.add(e) else if (unpinned < max) { unpinned++; keep.add(e) } }
        return keep
    }

    private fun persistHistory(list: List<HistoryEntry>) {
        _history.value = list
        viewModelScope.launch { store.saveHistory(list) }
    }

    fun rename(id: Long, name: String) {
        val n = name.trim().take(60).ifEmpty { null }
        persistHistory(_history.value.map { if (it.id == id) it.copy(name = n) else it })
    }

    fun togglePin(id: Long) { persistHistory(_history.value.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }) }

    fun delete(id: Long) {
        val idx = _history.value.indexOfFirst { it.id == id }
        if (idx < 0) return
        lastDeleted = idx to _history.value[idx]
        persistHistory(_history.value.filterNot { it.id == id })
    }

    fun undoDelete() {
        val (idx, e) = lastDeleted ?: return
        val list = _history.value.toMutableList()
        list.add(idx.coerceIn(0, list.size), e)
        lastDeleted = null
        persistHistory(list)
    }

    fun clearHistory() {
        clearedBackup = _history.value
        persistHistory(emptyList())
    }

    fun undoClear() {
        clearedBackup?.let { persistHistory(it) }
        clearedBackup = null
    }

    val hasClearBackup get() = clearedBackup != null

    /** Antippen eines Eintrags: Ergebnis im Standardrechner übernehmen. Gibt false zurück, wenn der Standardrechner aus ist. */
    fun useEntry(e: HistoryEntry): Boolean {
        val v = e.value?.let { runCatching { BigDecimal(it) }.getOrNull() } ?: return false
        if (!_settings.value.isOn(Mode.STANDARD)) return false
        calc = CalcModel.insertValue(calc, v)
        screen = Screen.ModeScreen(Mode.STANDARD)
        return true
    }

    // ───── Einstellungen ─────
    fun updateSettings(f: (AppSettings) -> AppSettings) {
        val s = f(_settings.value)
        if (s.enabledModes.isEmpty()) return
        _settings.value = s
        viewModelScope.launch { store.saveSettings(s) }
        val cur = screen
        if (cur is Screen.ModeScreen && !s.isOn(cur.mode)) screen = Screen.ModeScreen(s.modes.first())
    }
}
