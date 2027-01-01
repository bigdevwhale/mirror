package app.mirror.data

import android.content.Context
import app.mirror.domain.Climate
import app.mirror.domain.DEFS
import app.mirror.domain.Now
import app.mirror.domain.compose
import app.mirror.domain.date
import app.mirror.domain.need
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlin.random.Random

/** The whole wardrobe lives in one JSON file; photos of own things sit next to it in things/. */
class Store(private val ctx: Context, demo: Boolean) {
    private val file = File(ctx.filesDir, "mirror.json")
    val photos = File(ctx.filesDir, "things").apply { mkdirs() }
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val _state = MutableStateFlow(load(demo))
    val state: StateFlow<State> = _state

    private fun load(demo: Boolean): State {
        runCatching { if (file.exists()) return state(file.readText()) }
        return if (demo) Seed.demo() else State(born = Now.day, season = null)
    }

    fun update(f: (State) -> State) {
        val next = f(_state.value)
        _state.value = next
        io.launch { lock.withLock { write(next) } }
    }

    private fun write(s: State) { val tmp = File(file.path + ".tmp"); tmp.writeText(s.json()); tmp.renameTo(file).let { ok -> if (!ok) { file.delete(); tmp.renameTo(file) } } }

    suspend fun save(to: OutputStream) = withContext(Dispatchers.IO) { Backup.save(_state.value, photos, to) }

    /** Puts a saved copy in place of this wardrobe. False, and nothing touched, if the file isn't a copy. */
    suspend fun restore(from: InputStream): Boolean = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        try {
            val s = from.use { Backup.read(it, dir) } ?: return@withContext false
            dir.listFiles()?.forEach { it.copyTo(File(photos, it.name), overwrite = true) }
            lock.withLock { write(s); _state.value = s }
            val used = Backup.files(s)
            photos.listFiles()?.forEach { if (it.name !in used) it.delete() }
            true
        } finally { dir.deleteRecursively() }
    }

    fun photo(name: String) = File(photos, name)
}

/** A lived-in wardrobe for -Pdemo and the screenshots: 36 things, a year of looks, eight portraits. */
object Seed {
    fun demo(): State {
        val r = Random(20261220)
        val today = Now.day
        val fav = mapOf("c3" to 3, "c8" to 3, "c0" to 2, "c15" to 3, "c18" to 2, "c16" to 2, "c6" to 2, "c2" to 2, "c25" to 2)
        val late = mapOf("c26" to 34)
        val items = DEFS.mapIndexed { i, d ->
            Item("c$i", d.ru, d.cat, d.w, d.fam, d.g, d.price, d.col, art = i, occ = d.occ, added = today - (late["c$i"] ?: 430), fav = fav["c$i"] ?: 1, place = demoPlace(i, d))
        }
        // things kept out of the history for so many days: they gather dust
        val quiet = mapOf("c12" to 300, "c27" to 95, "c11" to 140, "c31" to 160, "c35" to 75, "c14" to 250, "c29" to 70, "c32" to 380)
        val days = HashMap<Int, Day>()
        var prev: List<String>? = null
        for (d in 400 downTo 1) {
            val day = today - d
            val t = Math.round(Climate.at(date(day)) + (r.nextDouble() - .5) * 8).toInt()
            if (r.nextDouble() > .8) continue
            val pool = items.filter { (quiet[it.id] ?: 0) <= d && it.id != "c28" && (late[it.id]?.let { l -> d <= l } ?: true) }
            val ids = compose(need(t), r, pool, prev)
            val sky = if (t < 1) (if (r.nextDouble() < .35) Sky.SNOW else Sky.CLOUD) else if (r.nextDouble() < .25) Sky.RAIN else if (r.nextDouble() < .5) Sky.CLEAR else Sky.CLOUD
            days[day] = Day(ids, t, sky)
            prev = ids
        }
        days[today - 385] = Day(listOf("c32", "c34", "c18"), -4, Sky.SNOW, app.mirror.domain.L("Новогодний корпоратив", "New Year party"))
        val portraits = (8 downTo 1).mapNotNull { w ->
            (0 until 7).map { today - (w * 7 + it) }.filter { days.containsKey(it) }.maxByOrNull { days[it]!!.items.size }?.let { Portrait(it, days[it]!!.items, w % 6) }
        }
        return State(
            name = app.mirror.domain.L("Маша", "Mary"), sex = 'f', items = items, days = days, portraits = portraits, shine = 1240,
            gems = listOf(0, 1, 2, 5, 8, 10, 11, 13, 14).associateWith { today - 20 }, rescued = 9, wishes = 8, released = 2, packs = 1,
            season = "AUTUMN", born = today - 430, onboarded = true, seen = setOf("home", "wardrobe", "chron", "gallery", "trunk"),
        )
    }
}

/** Where the demo things lie: coats and boots in the hall, summer things up on the top shelf or in the bag. */
private fun demoPlace(i: Int, d: app.mirror.domain.Def) = when {
    i == 32 -> app.mirror.domain.Place.AWAY
    d.occ -> app.mirror.domain.Place.BAG
    d.w in 0..1 -> if (i % 2 == 0) app.mirror.domain.Place.MEZZ else app.mirror.domain.Place.UNDERBED
    d.cat == app.mirror.domain.Cat.OUTER || d.cat == app.mirror.domain.Cat.SHOES -> app.mirror.domain.Place.HALL
    d.cat == app.mirror.domain.Cat.ACC -> if (i % 3 == 0) app.mirror.domain.Place.HALL else app.mirror.domain.Place.DRAWERS
    d.cat == app.mirror.domain.Cat.TOP && i % 2 == 1 -> app.mirror.domain.Place.DRAWERS
    d.cat == app.mirror.domain.Cat.BOTTOM && i % 3 == 0 -> app.mirror.domain.Place.STORE
    else -> app.mirror.domain.Place.WARDROBE
}
