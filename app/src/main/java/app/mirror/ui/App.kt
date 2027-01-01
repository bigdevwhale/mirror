package app.mirror.ui

import app.mirror.domain.Now
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.mirror.data.State
import app.mirror.data.Store
import app.mirror.domain.Facts
import app.mirror.domain.GEMS
import app.mirror.domain.Line
import app.mirror.domain.Mood
import app.mirror.domain.Reward
import app.mirror.domain.Voice
import app.mirror.domain.nextGem
import app.mirror.domain.setGem
import app.mirror.domain.show
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { HOME, WARDROBE, CHRON, GALLERY, TRUNK }

/** What the home mirror is busy with. */
enum class Mode { IDLE, PICK, SUGGEST, MEMORY, SHOW }

/** Overlays: one at a time, the rest wait in a queue. */
sealed class Sheet {
    data class Thing(val id: String) : Sheet()
    data class Receipt(val reward: Reward, val line: Line, val day: Int) : Sheet()
    data class GemSet(val k: Int) : Sheet()
    data class DayLook(val day: Int) : Sheet()
    data class Release(val id: String, val chain: Boolean) : Sheet()
    data class Lend(val id: String) : Sheet()
    data class Edit(val id: String) : Sheet()
    data object AddFrom : Sheet()
    data class Add(val draft: Draft) : Sheet()
    data object Settings : Sheet()
    data object Portrait : Sheet()
    /** a photo of yourself for [day]: the camera or the gallery */
    data class Selfie(val day: Int) : Sheet()
    data object Hello : Sheet()
    data object Sieve : Sheet()
    data object Lists : Sheet()
    data object TrunkAdd : Sheet()
}

/** A photo waiting for its tag. n of [of] when several came from the gallery; cam – shot right now, so «ещё снимок» makes sense. */
data class Draft(val file: String, val color: Int, val cut: Boolean, val n: Int = 1, val of: Int = 1, val cam: Boolean = false)

class App(val store: Store, val scope: CoroutineScope, val camera: () -> Unit = {}, val gallery: () -> Unit = {}, val askLocation: () -> Unit = {}, val selfie: (day: Int, fromGallery: Boolean) -> Unit = { _, _ -> },
          val saveCopy: () -> Unit = {}, val restoreCopy: () -> Unit = {}) {
    var s: State by mutableStateOf(store.state.value)
    val f get() = Facts(s)
    var screen by mutableStateOf(Screen.HOME)
    var mode by mutableStateOf(Mode.IDLE)
    var line by mutableStateOf(Line(Mood.CALM, ""))
    /** what the glass shows instead of the face */
    var look by mutableStateOf<List<String>>(emptyList())
    var memoryGlass by mutableStateOf(false)
    var sheet by mutableStateOf<Sheet?>(null)
    private val queue = ArrayDeque<Sheet>()
    var toast by mutableStateOf<String?>(null)
    var busy by mutableStateOf<String?>(null)
    /** the thing hung last: «как у прошлой» copies its marks to the next one */
    var last by mutableStateOf<app.mirror.data.Item?>(null)
    /** the trunk: things added by hand and suggestions taken out, kept while sheets come and go */
    var trunkAdd by mutableStateOf<Set<String>>(emptySet())
    var trunkOut by mutableStateOf<Set<String>>(emptySet())
    var lineIdx = 0
    private var toastJob: Job? = null

    fun update(f: (State) -> State) { store.update(f); s = store.state.value }

    /** The wardrobe was replaced by a saved copy: start over from the mirror. */
    fun restored() { s = store.state.value; queue.clear(); sheet = null; last = null; trunkAdd = emptySet(); trunkOut = emptySet(); screen = Screen.HOME; toIdle() }

    fun say(l: Line) { line = l }

    fun idle(step: Boolean = false) {
        val ls = Voice.idle(s, f)
        lineIdx = if (step) (lineIdx + 1) % ls.size else 0
        say(ls[lineIdx % ls.size])
    }

    fun open(sh: Sheet) { if (sheet == null) sheet = sh else queue.addLast(sh) }
    fun replace(sh: Sheet) { sheet = sh }
    fun close() {
        sheet = null
        if (queue.isNotEmpty()) scope.launch { delay(320); sheet = queue.removeFirst() }
    }

    fun toast(t: String) {
        toast = t; toastJob?.cancel()
        toastJob = scope.launch { delay(2800); toast = null }
    }

    fun go(to: Screen) {
        if (mode == Mode.PICK) toIdle()
        screen = if (screen == to && to != Screen.HOME) Screen.HOME else to
        if (screen == Screen.HOME) toIdle()
    }

    fun toIdle() { mode = Mode.IDLE; look = emptyList(); memoryGlass = false; idle() }

    /** «Покажись»: the picker opens with these things already chosen. */
    var picked by mutableStateOf<Set<String>>(emptySet())
    fun pick(pre: List<String>? = null) {
        picked = (pre ?: s.days[Now.day]?.items ?: emptyList()).toSet()
        screen = Screen.HOME; mode = Mode.PICK; memoryGlass = false; look = picked.toList()
        say(Voice.ask())
    }

    fun showLook(ids: List<String>) {
        if (ids.isEmpty()) { say(Voice.empty()); return }
        val before = s
        val (next, r) = before.show(ids)
        update { next }
        mode = Mode.SHOW; look = ids; memoryGlass = false
        val l = Voice.shown(s, r.rescued.firstOrNull()?.let { before.item(it) })
        say(l)
        scope.launch {
            delay(1500)
            if (r.total > 0) open(Sheet.Receipt(r, l, Now.day))
            checkGems()
            delay(1700)
            if (mode == Mode.SHOW) { mode = Mode.IDLE; look = emptyList() }
        }
    }

    fun checkGems() {
        val k = s.nextGem() ?: return
        update { it.setGem(k) }
        open(Sheet.GemSet(k))
    }

    fun gemName(k: Int) = GEMS[k].stone
}
