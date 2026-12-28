package app.mirror.domain

import app.mirror.data.Day
import app.mirror.data.Item
import app.mirror.data.Portrait
import app.mirror.data.Sky
import app.mirror.data.State
import app.mirror.data.Status
import app.mirror.data.warms
import java.time.LocalDate
import kotlin.random.Random

/** «Now» for the rules: the day and how warm it asks you to dress. Tests and renders pin them. */
object Now {
    var day: Int = LocalDate.now().toEpochDay().toInt()
    var t: Int = Climate.at(LocalDate.now()).toInt()
    var sky: Sky = Sky.CLOUD
    var live = false
    val need get() = need(t)
    val date: LocalDate get() = LocalDate.ofEpochDay(day.toLong())
}

fun date(d: Int): LocalDate = LocalDate.ofEpochDay(d.toLong())

/* ---------------- facts about things ---------------- */

/** A thing suits the weather if any of its «when to wear» does. */
fun fits(it: Item, n: Int = Now.need): Boolean = it.warms.any { w ->
    when {
        w < 0 -> true
        (it.cat == Cat.TOP || it.cat == Cat.BOTTOM || it.cat == Cat.DRESS) && n >= 3 -> w >= 1
        else -> kotlin.math.abs(w - n) <= 1
    }
}

class Facts(val s: State) {
    private val wears: Map<String, List<Int>> by lazy {
        val m = HashMap<String, MutableList<Int>>()
        s.days.toSortedMap().forEach { (d, day) -> day.items.forEach { m.getOrPut(it) { mutableListOf() }.add(d) } }
        m
    }

    fun wearsOf(id: String): List<Int> = wears[id] ?: emptyList()
    fun lastWorn(id: String): Int? = wears[id]?.lastOrNull()
    /** days since the thing was last worn, or since it came into the wardrobe */
    fun idle(it: Item): Int = Now.day - maxOf(lastWorn(it.id) ?: it.added, it.added)

    /** 0 clean, 1 dusty (60+ days), 2 cobweb (120+), 3 moth (200+). Only things that suit today's weather gather dust. */
    fun dust(it: Item, n: Int = Now.need): Int {
        if (it.status != Status.IN || !fits(it, n)) return 0
        val d = idle(it)
        return when { d >= 200 -> 3; d >= 120 -> 2; d >= 60 -> 1; else -> 0 }
    }

    val live get() = s.items.filter { it.status != Status.GONE }
    val forgotten get() = s.items.filter { dust(it) > 0 }.sortedByDescending { idle(it) }

    fun costPerWear(it: Item): Int? = if (it.price > 0 && wearsOf(it.id).isNotEmpty()) it.price / wearsOf(it.id).size else null

    fun streak(): Int {
        var n = 0; var d = if (s.days.containsKey(Now.day)) Now.day else Now.day - 1
        while (s.days.containsKey(d)) { n++; d-- }
        return n
    }

    fun rainbow(): Int = (0 until 30).flatMap { s.days[Now.day - it]?.items ?: emptyList() }.mapNotNull { s.item(it)?.fam }.toSet().size

    fun noRepeatWeek(): Boolean {
        val seen = HashSet<String>()
        for (k in 0 until 7) {
            val d = s.days[Now.day - k] ?: return false
            for (id in d.items) { val it = s.item(id) ?: continue; if (it.cat == Cat.TOP || it.cat == Cat.DRESS) { if (!seen.add(id)) return false } }
        }
        return true
    }

    private fun mainKey(ids: List<String>) = ids.filter { s.item(it)?.cat in setOf(Cat.TOP, Cat.BOTTOM, Cat.DRESS, Cat.OUTER) }.sorted().joinToString()

    /** a combination of the main pieces never worn before */
    fun isNovel(ids: List<String>): Boolean {
        val k = mainKey(ids)
        return s.days.none { (d, day) -> d != Now.day && mainKey(day.items) == k }
    }

    /** The days around the same date a year (or n days) ago, nearest first. */
    fun memories(back: Int = 365): List<Pair<Int, Day>> =
        (-10..10).mapNotNull { k -> val d = Now.day - back + k; s.days[d]?.let { d to it } }.sortedBy { kotlin.math.abs(Now.day - back - it.first) }

    /** what was worn most around this time last year, one thing per slot */
    fun seasonTop(): List<String> {
        val cnt = HashMap<String, Int>()
        for (k in 330..400) s.days[Now.day - k]?.items?.forEach { cnt[it] = (cnt[it] ?: 0) + 1 }
        val out = mutableListOf<String>(); val used = HashSet<String>(); var acc = 0
        for ((id, _) in cnt.entries.sortedByDescending { it.value }) {
            val it = s.item(id) ?: continue
            if (it.status == Status.GONE) continue
            val slot = when (it.cat) { Cat.ACC -> "acc${acc}"; Cat.DRESS, Cat.TOP, Cat.BOTTOM -> if (it.cat == Cat.DRESS) "body" else it.cat.name; else -> it.cat.name }
            if (slot in used) continue
            if (it.cat == Cat.DRESS && (Cat.TOP.name in used || Cat.BOTTOM.name in used)) continue
            if ((it.cat == Cat.TOP || it.cat == Cat.BOTTOM) && "body" in used) continue
            used += slot; if (it.cat == Cat.ACC) acc++
            out += id
            if (out.size >= 6) break
        }
        return out
    }
}

/* ---------------- dressing: what the mirror would put on you ---------------- */

fun compose(n: Int, r: Random, pool: List<Item>, avoid: List<String>? = null, weight: (Item) -> Double = { it.fav.toDouble() }): List<String> {
    fun ok(c: Cat) = pool.filter { it.cat == c && !it.occ && fits(it, n) }
    fun w(i: Item) = weight(i) * (if (avoid?.contains(i.id) == true) .3 else 1.0)
    fun pick(a: List<Item>): Item? {
        if (a.isEmpty()) return null
        var x = r.nextDouble() * a.sumOf { w(it) }
        for (i in a) { x -= w(i); if (x <= 0) return i }
        return a.last()
    }
    val out = mutableListOf<Item>()
    if (n >= 2) pick(ok(Cat.OUTER))?.let { out += it }
    val dr = ok(Cat.DRESS)
    if (dr.isNotEmpty() && r.nextDouble() < (if (n <= 1) .35 else .18)) pick(dr)?.let { out += it }
    else {
        val t = pick(ok(Cat.TOP)); t?.let { out += it }
        if (n >= 4 && r.nextDouble() < .35) pick(ok(Cat.TOP).filter { it != t && it.w <= 3 })?.let { out += it }
        pick(ok(Cat.BOTTOM))?.let { out += it }
    }
    pick(ok(Cat.SHOES))?.let { out += it }
    val na = if (n >= 4) 2 else if (r.nextDouble() < .5) 1 else 0
    repeat(na) { pick(ok(Cat.ACC).filter { it !in out })?.let { out += it } }
    return out.map { it.id }
}

/* ---------------- frames, wishes and gems ---------------- */

object Frames {
    val at = intArrayOf(0, 150, 400, 900, 1800, 3500)
    fun level(shine: Int) = at.count { shine >= it } - 1
    fun name(l: Int) = listOf(L("Треснутая рама", "Cracked frame"), L("Резная берёза", "Carved birch"), L("Бронза", "Bronze"),
        L("Серебро", "Silver"), L("Позолота", "Gilt"), L("Царская рама", "Royal frame"))[l]
}

class Wish(val key: String, val ru: String, val en: String, val ok: (Facts, List<String>) -> Boolean) {
    val text get() = L(ru, en)
}

val WISHES = listOf(
    Wish("green", "Надень что-нибудь зелёное", "Wear something green") { f, ids -> ids.any { f.s.item(it)?.fam == Fam.GREEN } },
    Wish("red", "Капельку красного, пожалуйста", "A touch of red, please") { f, ids -> ids.any { f.s.item(it)?.fam == Fam.RED } },
    Wish("forgot", "Достань забытую вещь", "Bring out a forgotten thing") { f, ids -> ids.any { id -> f.s.item(id)?.let { f.dust(it) > 0 } == true } },
    Wish("novel", "Сочетание, которого ещё не было", "A combination never worn before") { f, ids -> f.isNovel(ids) },
    Wish("yday", "Ни одной вещи из вчерашнего", "Nothing from yesterday") { f, ids -> val y = f.s.days[Now.day - 1]; y == null || ids.none { it in y.items } },
    Wish("acc", "Два аксессуара – не меньше", "Two accessories at least") { f, ids -> ids.count { f.s.item(it)?.cat == Cat.ACC } >= 2 },
    Wish("light", "Что-нибудь светлое в такой день", "Something light for a day like this") { f, ids -> ids.any { f.s.item(it)?.fam in setOf(Fam.WHITE, Fam.BEIGE) } },
)

fun wishOf(f: Facts): Wish {
    val list = if (f.forgotten.isEmpty()) WISHES.filter { it.key != "forgot" } else WISHES
    return list[Math.floorMod(Now.day * 7919, list.size)]
}

class Gem(val stone: String, val title: String, val how: String, val goal: Int, val value: (Facts) -> Int)

val GEMS: List<Gem> get() = listOf(
    Gem(L("Рубин", "Ruby"), L("Первый выход", "First look"), L("Показаться зеркальцу в первый раз", "Show yourself to the mirror for the first time"), 1) { if (it.s.days.isNotEmpty()) 1 else 0 },
    Gem(L("Изумруд", "Emerald"), L("Неделя подряд", "A week in a row"), L("Семь дней подряд показываться зеркальцу", "Seven days in a row at the mirror"), 7) { it.streak() },
    Gem(L("Сапфир", "Sapphire"), L("Спасатель", "Rescuer"), L("Спасти от пыли 10 вещей", "Save 10 things from the dust"), 10) { it.s.rescued },
    Gem(L("Аметист", "Amethyst"), L("Без повторов", "No repeats"), L("Неделя, в которой верх ни разу не повторился", "A week without repeating a top"), 1) { if (it.noRepeatWeek()) 1 else 0 },
    Gem(L("Янтарь", "Amber"), L("Открытие сезона", "Season opening"), L("Встретить новый сезон с зеркальцем", "Meet a new season with the mirror"), 1) { if (it.s.gems.containsKey(4)) 1 else 0 },
    Gem(L("Жемчуг", "Pearl"), L("Верная подруга", "Faithful friend"), L("Одна вещь надета 50 раз", "One thing worn 50 times"), 50) { f -> f.s.items.maxOfOrNull { f.wearsOf(it.id).size } ?: 0 },
    Gem(L("Лунный камень", "Moonstone"), L("Отпустить", "Letting go"), L("Отпустить 5 вещей при разборе", "Let go of 5 things"), 5) { it.s.released },
    Gem(L("Гранат", "Garnet"), L("Радуга", "Rainbow"), L("Семь разных цветов за месяц", "Seven colours in a month"), 7) { it.rainbow() },
    Gem(L("Бирюза", "Turquoise"), L("В дорогу", "On the road"), L("Собрать чемодан в дорогу", "Pack a suitcase for a trip"), 1) { it.s.packs },
    Gem(L("Нефрит", "Jade"), L("Исполнитель желаний", "Wish granter"), L("Исполнить 10 желаний зеркальца", "Grant 10 of the mirror's wishes"), 10) { it.s.wishes },
    Gem(L("Опал", "Opal"), L("Всех милее", "Fairest of all"), L("Четыре портрета в галерее", "Four portraits in the gallery"), 4) { it.s.portraits.size },
    Gem(L("Топаз", "Topaz"), L("Цена выхода", "Cost per wear"), L("Вещь, выход которой стоит меньше 100 ₽", "A thing that costs under 100 per wear"), 1) { f -> if (f.s.items.any { (f.costPerWear(it) ?: Int.MAX_VALUE) < 100 }) 1 else 0 },
    Gem(L("Оникс", "Onyx"), L("Ни пылинки", "Not a speck"), L("Ни одной забытой вещи по сезону", "No forgotten things in season"), 1) { if (it.forgotten.isEmpty() && it.live.size >= 5) 1 else 0 },
    Gem(L("Коралл", "Coral"), L("Летопись", "Chronicle"), L("100 дней в летописи", "100 days in the chronicle"), 100) { it.s.days.size },
    Gem(L("Малахит", "Malachite"), L("Полный шкаф", "Full wardrobe"), L("30 вещей в шкафу", "30 things in the wardrobe"), 30) { it.live.size },
    Gem(L("Цитрин", "Citrine"), L("Год у зеркала", "A year at the mirror"), L("Год вместе с зеркальцем", "A year with the mirror"), 365) { Now.day - it.s.born },
)

/* ---------------- showing yourself: what a look earns ---------------- */

data class Reward(val rows: List<Pair<String, Int>>, val rescued: List<String>, val wish: Boolean, val levelUp: Boolean) {
    val total get() = rows.sumOf { it.second }
}

fun State.show(ids: List<String>): Pair<State, Reward> {
    val f = Facts(this)
    // today's look was taken away and is marked anew: it has had its reward
    val again = cutDay == Now.day && !days.containsKey(Now.day)
    val first = !days.containsKey(Now.day) && !again
    val rescued = if (again) emptyList() else ids.filter { id -> item(id)?.let { f.dust(it) > 0 } == true }
    val novel = f.isNovel(ids)
    val w = wishOf(f)
    val wishNow = wishDone != Now.day && w.ok(f, ids)
    val rows = mutableListOf<Pair<String, Int>>()
    if (first) rows += (if (sex == 'f') L("Показалась зеркальцу", "Showed yourself") else L("Показался зеркальцу", "Showed yourself")) to 10
    rescued.forEach { rows += L("Спасено от пыли: ", "Saved from dust: ") + item(it)!!.title.lowercase() to 15 }
    if (novel && first) rows += L("Новое сочетание", "New combination") to 5
    if (wishNow) rows += L("Желание исполнено", "Wish granted") to 20
    var next = copy(days = days + (Now.day to Day(ids, Now.t, Now.sky)))
    val st = Facts(next).streak()
    if (first && st > 1 && st % 7 == 0) rows += L("$st дней подряд", "$st days in a row") to 30
    val gain = rows.sumOf { it.second }
    // a thing kept at the clear-out keeps its promise once worn
    val items = next.items.map { if (it.id in ids && it.promise != null) it.copy(promise = null) else it }
    next = next.copy(items = items, shine = shine + gain, rescued = this.rescued + rescued.size,
        wishes = wishes + (if (wishNow) 1 else 0), wishDone = if (wishNow) Now.day else wishDone)
    return next to Reward(rows, rescued, wishNow, Frames.level(next.shine) > Frames.level(shine))
}

/** The first gem whose goal is reached and that is not set yet. */
fun State.nextGem(): Int? { val f = Facts(this); return GEMS.indices.firstOrNull { !gems.containsKey(it) && GEMS[it].value(f) >= GEMS[it].goal } }

fun State.setGem(k: Int) = copy(gems = gems + (k to Now.day), newGem = k, shine = shine + 25)

/** The portrait of [day]'s week. A second choice replaces the first in the same frame; the shine is paid once a week. */
fun State.hangPortrait(day: Int): State {
    val look = days[day]?.items ?: emptyList()
    val k = portraits.indexOfFirst { weekStart(it.day) == weekStart(day) }
    return if (k < 0) copy(portraits = portraits + Portrait(day, look, portraits.size % 6), shine = shine + if (cutWeek == weekStart(day)) 0 else 15)
    else copy(portraits = portraits.mapIndexed { i, p -> if (i == k) p.copy(day = day, items = look) else p })
}

/** Takes a day's look out of the diary, with the portrait made of it; the things stay, and so does the shine. */
fun State.unshow(day: Int): State {
    val hung = portraits.any { it.day == day }
    return copy(days = days - day, portraits = portraits.filter { it.day != day },
        cutDay = if (day == Now.day) day else cutDay, cutWeek = if (hung) weekStart(day) else cutWeek)
}

/** Things back from the wash on their own after two days. */
fun State.tidy(): State = copy(items = items.map { if (it.status == Status.WASH && (it.washSince ?: Now.day) <= Now.day - 2) it.copy(status = Status.IN, washSince = null) else it })

fun weekStart(d: Int): Int = d - date(d).dayOfWeek.value + 1
