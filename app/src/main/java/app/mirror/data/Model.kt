package app.mirror.data

import app.mirror.domain.Place
import app.mirror.domain.Cat
import app.mirror.domain.DEFS
import app.mirror.domain.Fam
import app.mirror.domain.L
import org.json.JSONArray
import org.json.JSONObject

/** A thing in the wardrobe. Demo things draw Codex art c_<art>; own things have a cut-out photo file. */
data class Item(
    val id: String,
    val name: String,
    val cat: Cat,
    val w: Int,
    val fam: Fam,
    /** grammatical gender of the name: f, m, n or p (plural) */
    val g: Char = 'f',
    val price: Int = 0,
    val col: Long = 0xFF999999,
    val art: Int = -1,
    val photo: String? = null,
    /** for occasions only: never suggested */
    val occ: Boolean = false,
    val added: Int,
    val status: Status = Status.IN,
    val lentTo: String? = null,
    val washSince: Int? = null,
    val promise: Int? = null,
    val goneOn: Int? = null,
    val goneHow: String? = null,
    val fav: Int = 1,
    val place: Place = Place.WARDROBE,
    /** the user's own place, kind and «when to wear» (names from State.mine); each overrides the built-in label and icon */
    val spot: String? = null,
    val kind: String? = null,
    val wear: String? = null,
    /** how the picture sits: turned by degrees, and scaled */
    val rot: Int = 0,
    val zoom: Float = 1f,
    /** every «when to wear» it was given: warmth numbers and «~own»; empty in old saves (then w / wear alone) */
    val whens: List<String> = emptyList(),
    /** the warmths of all of them, own occasions by their base; empty in old saves (then w) */
    val ws: Set<Int> = emptySet(),
    /** the wardrobe section (State.mine 's') it belongs to, if any */
    val section: String? = null,
    /** the size as written on its label: «M», «46», «38,5»; blank when not given */
    val size: String = "",
    /** the user's own tags, in any number */
    val tags: List<String> = emptyList(),
) {
    /** The demo names follow the app language; own names stay as typed. */
    val title get() = if (art >= 0 && name == DEFS[art].ru) L(DEFS[art].ru, DEFS[art].en) else name
}

enum class Status { IN, WASH, LENT, GONE }

/**
 * An entry the user added to one of the lists: type 'c' – what it is, 'w' – when to wear, 'p' – where it lies,
 * 's' – a section of the wardrobe. icon is a global icon number (see ui.ico); base is the built-in it behaves like:
 * a Cat ordinal for 'c', a warmth for 'w'; for 's' 1 means «not now» (hidden until opened); unused for 'p'.
 */
data class Mine(val type: Char, val name: String, val icon: Int, val base: Int = 0)

/** Filter keys: a built-in name, or «~» and the user's own entry. */
val Item.where get() = spot?.let { "~$it" } ?: place.name
val Item.kindKey get() = kind?.let { "~$it" } ?: cat.name
val Item.wearKey get() = wear?.let { "~$it" } ?: w.toString()
val Item.whenKeys get() = whens.ifEmpty { listOf(wearKey) }
val Item.warms get() = ws.ifEmpty { setOf(w) }

/** Sets every «when to wear» at once; w and wear keep the first one, for the places that show a single value. */
fun Item.withWhens(keys: List<String>, s: State): Item {
    val ks = keys.distinct().ifEmpty { listOf(w.toString()) }
    val warm = ks.map { k -> if (k.startsWith("~")) s.mine('w', k.drop(1))?.base ?: 2 else k.toIntOrNull() ?: 2 }
    return copy(whens = ks, ws = warm.toSet(), w = warm.first(), wear = ks.first().takeIf { it.startsWith("~") }?.drop(1))
}

/** Which row of the wardrobe a kind goes to by default: 0 the rail, 1 folded, 2 shoes, 3 accessories. */
fun defaultRow(c: app.mirror.domain.Cat) = when (c) { app.mirror.domain.Cat.BOTTOM -> 1; app.mirror.domain.Cat.SHOES -> 2; app.mirror.domain.Cat.ACC -> 3; else -> 0 }
fun Item.whereAt() = spot?.let { L("лежит: ", "kept: ") + it } ?: (L("лежит ", "kept ") + place.at)

data class Day(val items: List<String>, val t: Int, val sky: Sky, val note: String? = null)

enum class Sky { CLEAR, CLOUD, RAIN, SNOW, FOG, STORM }

data class Portrait(val day: Int, val items: List<String>, val frame: Int)

private val LETTERS = listOf("XXS", "XS", "S", "M", "L", "XL", "XXL", "2XL", "XXXL", "3XL", "4XL")

data class State(
    val name: String = "",
    val sex: Char = 'f',
    val items: List<Item> = emptyList(),
    val days: Map<Int, Day> = emptyMap(),
    val portraits: List<Portrait> = emptyList(),
    val shine: Int = 0,
    /** gem index → epoch day it was set into the frame */
    val gems: Map<Int, Int> = emptyMap(),
    val rescued: Int = 0,
    val wishes: Int = 0,
    val released: Int = 0,
    val packs: Int = 0,
    val season: String? = null,
    val wishDone: Int? = null,
    val born: Int = 0,
    val newGem: Int? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val onboarded: Boolean = false,
    val seen: Set<String> = emptySet(),
    val mine: List<Mine> = emptyList(),
    /** a photo of yourself per day: epoch day → file in things/ */
    val selfies: Map<Int, String> = emptyMap(),
    /** built-in list entries the user hid: «c:TOP», «w:5», «p:MEZZ» */
    val hidden: Set<String> = emptySet(),
    /** kind key (Item.kindKey) → wardrobe row 0..3, where the user moved it */
    val shelf: Map<String, Int> = emptyMap(),
    /** the user's names for the four rows; blank keeps the built-in name */
    val shelfNames: List<String> = emptyList(),
    /** the day whose look, and the week whose portrait, was taken away: marking it again earns nothing twice */
    val cutDay: Int? = null,
    val cutWeek: Int? = null,
) {
    fun item(id: String) = items.firstOrNull { it.id == id }
    fun mine(t: Char) = mine.filter { it.type == t }
    fun mine(t: Char, name: String?) = name?.let { n -> mine.firstOrNull { it.type == t && it.name == n } }
    fun whereIcon(it: Item) = it.spot?.let { mine('p', it)?.icon ?: 22 } ?: it.place.icon
    fun kindIcon(it: Item) = it.kind?.let { mine('c', it)?.icon } ?: it.cat.ordinal
    fun wearIcon(it: Item) = it.wear?.let { mine('w', it)?.icon } ?: app.mirror.domain.warmthIcon(it.w)
    fun kindLabel(it: Item) = it.kind ?: it.cat.label
    fun wearLabel(it: Item) = it.whenKeys.joinToString(", ") { k -> if (k.startsWith("~")) k.drop(1) else app.mirror.domain.Warmth.label(k.toIntOrNull() ?: it.w) }
    fun rowOf(it: Item) = shelf[it.kindKey] ?: shelf[it.cat.name] ?: defaultRow(it.cat)
    fun rowOfKey(key: String) = shelf[key] ?: if (key.startsWith("~")) mine('c', key.drop(1))?.let { m -> app.mirror.domain.Cat.entries.getOrNull(m.base) }?.let { c -> shelf[c.name] ?: defaultRow(c) } ?: 0
        else defaultRow(app.mirror.domain.Cat.valueOf(key))
    /** every size and tag in use, for picking again: numbers by value, then letters */
    val sizes get() = items.filter { it.status != Status.GONE && it.size.isNotEmpty() }.map { it.size }.distinct()
        .sortedWith(compareBy<String>({ LETTERS.indexOf(it.uppercase()).let { i -> if (i < 0) 0 else 1 } }, { LETTERS.indexOf(it.uppercase()) }, { it.replace(',', '.').toDoubleOrNull() ?: Double.MAX_VALUE }, { it }))
    val tags get() = items.filter { it.status != Status.GONE }.flatMap { it.tags }.distinct().sorted()
    fun isHidden(t: Char, key: String) = "$t:$key" in hidden
    /** sections marked «not now»: their things stay out of the usual wardrobe view */
    val awaySections get() = mine('s').filter { it.base == 1 }.map { it.name }.toSet()
}

/* ---------------- JSON ---------------- */

private fun JSONArray.strings() = (0 until length()).map { getString(it) }
private fun List<String>.json() = JSONArray(this)

fun Item.json(): JSONObject = JSONObject().apply {
    put("id", id); put("name", name); put("cat", cat.name); put("w", w); put("fam", fam.name); put("g", g.toString())
    put("price", price); put("col", col); put("art", art); photo?.let { put("photo", it) }; if (occ) put("occ", true)
    put("added", added); put("status", status.name); lentTo?.let { put("lentTo", it) }; washSince?.let { put("washSince", it) }
    promise?.let { put("promise", it) }; goneOn?.let { put("goneOn", it) }; goneHow?.let { put("goneHow", it) }; put("fav", fav); put("place", place.name); spot?.let { put("spot", it) }; kind?.let { put("kind", it) }; wear?.let { put("wear", it) }
    if (rot != 0) put("rot", rot); if (zoom != 1f) put("zoom", zoom.toDouble())
    if (whens.isNotEmpty()) put("whens", JSONArray(whens)); if (ws.isNotEmpty()) put("ws", JSONArray(ws.toList())); section?.let { put("section", it) }
    if (size.isNotEmpty()) put("size", size); if (tags.isNotEmpty()) put("tags", tags.json())
}

fun item(o: JSONObject) = Item(
    id = o.getString("id"), name = o.getString("name"), cat = Cat.valueOf(o.getString("cat")), w = o.getInt("w"),
    fam = Fam.valueOf(o.getString("fam")), g = o.optString("g", "f").first(), price = o.optInt("price"), col = o.optLong("col", 0xFF999999),
    art = o.optInt("art", -1), photo = o.optString("photo").ifEmpty { null }, occ = o.optBoolean("occ"), added = o.getInt("added"),
    status = Status.valueOf(o.optString("status", "IN")), lentTo = o.optString("lentTo").ifEmpty { null },
    washSince = if (o.has("washSince")) o.getInt("washSince") else null, promise = if (o.has("promise")) o.getInt("promise") else null,
    goneOn = if (o.has("goneOn")) o.getInt("goneOn") else null, goneHow = o.optString("goneHow").ifEmpty { null }, fav = o.optInt("fav", 1),
    place = runCatching { Place.valueOf(o.optString("place", "WARDROBE")) }.getOrDefault(Place.WARDROBE),
    spot = o.optString("spot").ifEmpty { null }, kind = o.optString("kind").ifEmpty { null }, wear = o.optString("wear").ifEmpty { null },
    rot = o.optInt("rot"), zoom = o.optDouble("zoom", 1.0).toFloat(),
    whens = o.optJSONArray("whens")?.strings() ?: emptyList(),
    ws = o.optJSONArray("ws")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: emptySet(),
    section = o.optString("section").ifEmpty { null },
    size = o.optString("size"), tags = o.optJSONArray("tags")?.strings() ?: emptyList(),
)

fun State.json(): String = JSONObject().apply {
    put("v", 1); put("name", name); put("sex", sex.toString())
    put("items", JSONArray(items.map { it.json() }))
    put("days", JSONObject().apply {
        days.forEach { (k, d) -> put(k.toString(), JSONObject().put("i", d.items.json()).put("t", d.t).put("s", d.sky.name).apply { d.note?.let { put("n", it) } }) }
    })
    put("portraits", JSONArray(portraits.map { JSONObject().put("d", it.day).put("i", it.items.json()).put("f", it.frame) }))
    put("shine", shine); put("gems", JSONObject().apply { gems.forEach { (k, v) -> put(k.toString(), v) } })
    put("rescued", rescued); put("wishes", wishes); put("released", released); put("packs", packs)
    season?.let { put("season", it) }; wishDone?.let { put("wishDone", it) }; put("born", born); newGem?.let { put("newGem", it) }
    lat?.let { put("lat", it) }; lon?.let { put("lon", it) }; put("onboarded", onboarded); put("seen", JSONArray(seen.toList()))
    put("selfies", JSONObject().apply { selfies.forEach { (k, v) -> put(k.toString(), v) } })
    put("mine", JSONArray(mine.map { JSONObject().put("t", it.type.toString()).put("n", it.name).put("i", it.icon).put("b", it.base) }))
    put("hidden", JSONArray(hidden.toList())); put("shelf", JSONObject().apply { shelf.forEach { (k, v) -> put(k, v) } }); put("shelfNames", JSONArray(shelfNames))
    cutDay?.let { put("cutDay", it) }; cutWeek?.let { put("cutWeek", it) }
}.toString()

fun state(text: String): State {
    val o = JSONObject(text)
    val days = o.getJSONObject("days").let { d -> d.keys().asSequence().associate { k -> val x = d.getJSONObject(k); k.toInt() to Day(x.getJSONArray("i").strings(), x.getInt("t"), Sky.valueOf(x.getString("s")), x.optString("n").ifEmpty { null }) } }
    val ps = o.getJSONArray("portraits").let { a -> (0 until a.length()).map { val x = a.getJSONObject(it); Portrait(x.getInt("d"), x.getJSONArray("i").strings(), x.getInt("f")) } }
    val gems = o.getJSONObject("gems").let { g -> g.keys().asSequence().associate { it.toInt() to g.getInt(it) } }
    return State(
        name = o.optString("name"), sex = o.optString("sex", "f").first(),
        items = o.getJSONArray("items").let { a -> (0 until a.length()).map { item(a.getJSONObject(it)) } },
        days = days, portraits = ps, shine = o.optInt("shine"), gems = gems, rescued = o.optInt("rescued"), wishes = o.optInt("wishes"),
        released = o.optInt("released"), packs = o.optInt("packs"), season = o.optString("season").ifEmpty { null },
        wishDone = if (o.has("wishDone")) o.getInt("wishDone") else null, born = o.optInt("born"),
        newGem = if (o.has("newGem")) o.getInt("newGem") else null,
        lat = if (o.has("lat")) o.getDouble("lat") else null, lon = if (o.has("lon")) o.getDouble("lon") else null,
        onboarded = o.optBoolean("onboarded"), seen = o.optJSONArray("seen")?.strings()?.toSet() ?: emptySet(),
        selfies = o.optJSONObject("selfies")?.let { j -> j.keys().asSequence().associate { it.toInt() to j.getString(it) } } ?: emptyMap(),
        mine = o.optJSONArray("mine")?.let { a -> (0 until a.length()).map { val x = a.getJSONObject(it); Mine(x.getString("t").first(), x.getString("n"), x.optInt("i", 22), x.optInt("b")) } }
            ?: o.optJSONArray("spots")?.let { a -> (0 until a.length()).map { val x = a.getJSONObject(it); Mine('p', x.getString("n"), x.optInt("i", 22)) } } ?: emptyList(),
        hidden = o.optJSONArray("hidden")?.strings()?.toSet() ?: emptySet(),
        shelf = o.optJSONObject("shelf")?.let { j -> j.keys().asSequence().associateWith { j.getInt(it) } } ?: emptyMap(),
        shelfNames = o.optJSONArray("shelfNames")?.strings() ?: emptyList(),
        cutDay = if (o.has("cutDay")) o.getInt("cutDay") else null, cutWeek = if (o.has("cutWeek")) o.getInt("cutWeek") else null,
    )
}
