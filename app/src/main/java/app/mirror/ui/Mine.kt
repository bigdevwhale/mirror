package app.mirror.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.data.Mine
import app.mirror.data.whenKeys
import app.mirror.data.withWhens
import app.mirror.domain.Cat
import app.mirror.domain.L
import app.mirror.domain.Place
import app.mirror.domain.Warmth
import app.mirror.domain.icon
import app.mirror.domain.warmthIcon

/** Icon numbers shared by every list: 0… Art.icon2, 100… Art.icon, 200… Art.icon3. */
fun ico(k: Int) = when {
    k >= 200 -> Art.icon3[(k - 200).coerceIn(0, Art.icon3.size - 1)]
    k >= 100 -> Art.icon[(k - 100).coerceIn(0, Art.icon.size - 1)]
    else -> Art.icon2[k.coerceIn(0, Art.icon2.size - 1)]
}

/** What the user may pick for an own entry: the extra set first, then the categories, weather and places, then the old house icons. */
private val CHOOSABLE = (200..223) + (0..22) + listOf(100, 102, 103, 104, 105, 106, 107, 108, 111, 112, 113, 114)

/** «+ свой вид вещей», «+ свой случай», «+ своё место», «+ свой отдел» */
private fun addWord(t: Char) = "+ " + when (t) {
    'c' -> L("свой вид вещей", "my own kind"); 'w' -> L("свой случай", "my own occasion"); 's' -> L("свой отдел", "my own section"); else -> L("своё место", "my own place")
}

/** «+ своё»: a name, an icon from the painted set and, for kinds and occasions, which built-in it behaves like. */
@Composable
fun MineForm(app: App, type: Char, base0: Int, onDone: (Mine?) -> Unit) {
    var nm by remember { mutableStateOf("") }
    var ic by remember { mutableStateOf(when (type) { 'p' -> 222; 'w' -> 213; 's' -> 103; else -> 200 }) }
    var base by remember { mutableStateOf(base0) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Field(nm, when (type) {
            'c' -> L("Например, «купальники» или «пижамы»", "e.g. «swimwear» or «pyjamas»")
            'w' -> L("Например, «в офис», «на море», «на лыжи»", "e.g. «office», «beach», «ski trip»")
            's' -> L("Например, «на каждый день», «дальний угол» или «зима»", "e.g. «every day», «the far corner» or «winter»")
            else -> L("Например, «синяя коробка» или «дача»", "e.g. «blue box» or «the cottage»")
        }) { nm = it.take(28) }
        Caption(L("значок", "icon"))
        IconGrid(ic) { ic = it }
        if (type == 'c') {
            Caption(L("на какую полку класть – как", "which shelf – like"))
            FlowRow2 { Cat.entries.forEach { c -> Woven(c.label, base == c.ordinal, icon = Art.icon2[c.icon()]) { base = c.ordinal } } }
        }
        if (type == 'w') {
            Caption(L("в какую погоду предлагать – как", "which weather – like"))
            FlowRow2 { Warmth.all.forEach { k -> Woven(Warmth.label(k), base == k, icon = Art.icon2[warmthIcon(k)]) { base = k } } }
        }
        Gap(6.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Kraft(L("добавить", "add"), small = true) {
                val n = nm.trim()
                if (n.isEmpty()) { app.toast(L("Сначала напиши название", "Type a name first")); return@Kraft }
                val old = app.s.mine.firstOrNull { it.type == type && it.name.equals(n, true) }
                val m = old ?: Mine(type, n, ic, base)
                if (old == null) app.update { it.copy(mine = it.mine + m) }
                onDone(m)
            }
            HGap(14.dp)
            Stitched(L("отмена", "cancel"), color = C.ink2) { onDone(null) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconGrid(on: Int, onPick: (Int) -> Unit) {
    FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        CHOOSABLE.forEach { k ->
            Box(Modifier.size(44.dp).tap { onPick(k) }, contentAlignment = Alignment.Center) {
                Image(painterResource(ico(k)), null, Modifier.size(if (k == on) 42.dp else 34.dp).rotate(if (k == on) -6f else 0f)
                    .graphicsLayer { alpha = if (k == on) 1f else .7f })
                if (k == on) Image(kit(Art.kPin), null, Modifier.align(Alignment.TopEnd).size(22.dp))
            }
        }
    }
}

/** A list of built-ins, then the user's own, then «+ своё» that unfolds a form in place. */
@Composable
private fun <T> ListPicker(app: App, type: Char, builtins: List<T>, icon: (T) -> Int, label: (T) -> String, isOn: (T) -> Boolean,
                           pick: (T) -> Unit, mineOn: String?, pickMine: (Mine) -> Unit, base0: Int, key: (T) -> String = { it.toString() },
                           mineIsOn: (Mine) -> Boolean = { mineOn == it.name }) {
    var adding by remember { mutableStateOf(false) }
    FlowRow2 {
        builtins.forEach { b ->
            val on = mineOn == null && isOn(b)
            if (on || !app.s.isHidden(type, key(b))) IconChoice(icon(b), label(b), on) { pick(b) }
        }
        app.s.mine(type).forEach { m -> IconChoice(ico(m.icon), m.name, mineIsOn(m)) { pickMine(m) } }
        if (!adding) Woven(addWord(type), false) { adding = true }
    }
    if (adding) MineForm(app, type, base0) { m -> adding = false; if (m != null) pickMine(m) }
}

@Composable
fun KindPicker(app: App, cat: Cat, kind: String?, onPick: (Cat, String?) -> Unit) =
    ListPicker(app, 'c', Cat.entries, { Art.icon2[it.icon()] }, { it.label }, { it == cat }, { onPick(it, null) }, kind,
        { m -> onPick(Cat.entries[m.base.coerceIn(0, Cat.entries.size - 1)], m.name) }, cat.ordinal, key = { it.name })

/** «When to wear» takes several marks: tap to add or take one off; the last one stays. */
@Composable
fun WearPicker(app: App, keys: List<String>, onChange: (List<String>) -> Unit) {
    fun toggle(k: String) { if (k in keys) { if (keys.size > 1) onChange(keys - k) } else onChange(keys + k) }
    Text(L("Можно отметить несколько.", "You can mark several."), style = body(13.sp, C.ink2, italic = true))
    ListPicker(app, 'w', Warmth.all, { Art.icon2[warmthIcon(it)] }, { Warmth.label(it) }, { it.toString() in keys }, { toggle(it.toString()) }, null,
        { m -> toggle("~" + m.name) }, keys.firstOrNull()?.toIntOrNull() ?: 2, mineIsOn = { "~" + it.name in keys })
}

@Composable
fun PlacePicker(app: App, place: Place, spot: String?, onPick: (Place, String?) -> Unit) =
    ListPicker(app, 'p', Place.entries, { Art.icon2[it.icon] }, { it.label }, { it == place }, { onPick(it, null) }, spot,
        { m -> onPick(place, m.name) }, 0, key = { it.name })

/** The wardrobe section a thing belongs to: none, or one of the user's own. */
@Composable
fun SectionPicker(app: App, section: String?, onPick: (String?) -> Unit) =
    ListPicker(app, 's', listOf(Unit), { Art.icon[3] }, { L("без отдела", "no section") }, { section == null }, { onPick(null) }, section,
        { m -> onPick(m.name) }, 0)

/** A tape that can be switched off: pale when hidden. */
@Composable
private fun Dimmable(text: String, icon: Int, on: Boolean, onClick: () -> Unit) =
    Woven(text, false, Modifier.graphicsLayer { alpha = if (on) 1f else .42f }, icon = icon, onClick = onClick)

/** Settings: the built-in entries of every list can be hidden, own ones added and removed, sections and shelves arranged. */
@Composable
fun MineSettings(app: App) {
    var adding by remember { mutableStateOf<Char?>(null) }
    val st = app.s
    fun hide(t: Char, key: String) = app.update { s -> val k = "$t:$key"; s.copy(hidden = if (k in s.hidden) s.hidden - k else s.hidden + k) }
    fun remove(t: Char, m: Mine) {
        app.update { s -> s.copy(mine = s.mine - m, items = s.items.map { x ->
            when (t) {
                'c' -> if (x.kind == m.name) x.copy(kind = null) else x
                'w' -> if ("~" + m.name in x.whenKeys) x.copy(wear = null).withWhens((x.whenKeys - ("~" + m.name)).ifEmpty { listOf(m.base.toString()) }, s) else x
                's' -> if (x.section == m.name) x.copy(section = null) else x
                else -> if (x.spot == m.name) x.copy(spot = null) else x
            }
        }) }
        app.toast(L("«${m.name}» убрано", "«${m.name}» removed"))
    }
    Text(L("Бледные пункты скрыты: их не будет при добавлении вещи и в «подобрать». Нажми, чтобы скрыть или вернуть. Свои убираются крестиком.",
        "Pale entries are hidden from adding a thing and «sort out». Tap to hide or bring back. Your own go with the cross."), style = body(13.sp, C.ink2, italic = true))
    listOf('c' to L("Виды вещей", "Kinds"), 'w' to L("Когда носить", "When to wear"), 'p' to L("Места", "Places")).forEach { (t, title) ->
        Heading(when (t) { 'c' -> Art.icon[0]; 'w' -> Art.icon2[6]; else -> Art.icon2[13] }, title)
        FlowRow2 {
            when (t) {
                'c' -> Cat.entries.forEach { c -> Dimmable(c.label, Art.icon2[c.icon()], !st.isHidden(t, c.name)) { hide(t, c.name) } }
                'w' -> Warmth.all.forEach { k -> Dimmable(Warmth.label(k), Art.icon2[warmthIcon(k)], !st.isHidden(t, k.toString())) { hide(t, k.toString()) } }
                else -> Place.entries.forEach { p -> Dimmable(p.label, Art.icon2[p.icon], !st.isHidden(t, p.name)) { hide(t, p.name) } }
            }
            st.mine(t).forEach { m -> Woven(m.name + "  ×", true, icon = ico(m.icon)) { remove(t, m) } }
            if (adding != t) Woven(addWord(t), false) { adding = t }
        }
        if (adding == t) MineForm(app, t, if (t == 'w') 2 else 1) { adding = null }
    }
    // sections: tabs above the shelves
    Heading(Art.icon[3], L("Отделы шкафа", "Wardrobe sections"))
    Text(L("Отдел – вкладка над полками: «на каждый день», «дальний угол», «зима». Бледный отдел спрятан до своего сезона: его вещи не видны, пока не откроешь вкладку.",
        "A section is a tab above the shelves: «every day», «the far corner», «winter». A pale section waits for its season: its things stay out of sight until you open its tab."), style = body(13.sp, C.ink2, italic = true))
    FlowRow2 {
        st.mine('s').forEach { m ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dimmable(m.name, ico(m.icon), m.base != 1) { app.update { s -> s.copy(mine = s.mine.map { x -> if (x == m) x.copy(base = if (x.base == 1) 0 else 1) else x }) } }
                Text("×", style = display(24.sp, C.lacquer), modifier = Modifier.tap { remove('s', m) }.padding(horizontal = 6.dp))
            }
        }
        if (adding != 's') Woven(addWord('s'), false) { adding = 's' }
    }
    if (adding == 's') MineForm(app, 's', 0) { adding = null }
    // shelves: which kind lies on which of the four rows, and what the rows are called
    Heading(Art.icon[0], L("Полки", "Shelves"))
    Text(L("Нажми вид вещей, потом «сюда» у нужной полки. Полку можно переименовать.", "Tap a kind, then «here» at the shelf it should go to. Rename a shelf if you like."), style = body(13.sp, C.ink2, italic = true))
    val kinds = Cat.entries.filter { !st.isHidden('c', it.name) }.map { it.name to (it.label to Art.icon2[it.icon()]) } +
        st.mine('c').map { "~" + it.name to (it.name to ico(it.icon)) }
    var moving by remember { mutableStateOf<String?>(null) }
    (0..3).forEach { row ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Field(st.shelfNames.getOrNull(row) ?: "", shelfName(st, row)) { v ->
                    app.update { s -> s.copy(shelfNames = List(4) { i -> if (i == row) v.take(24) else s.shelfNames.getOrNull(i) ?: "" }) }
                }
            }
            val m = moving
            if (m != null && st.rowOfKey(m) != row) { HGap(8.dp); Kraft(L("сюда", "here"), small = true) { app.update { s -> s.copy(shelf = s.shelf + (m to row)) }; moving = null } }
        }
        FlowRow2 {
            kinds.filter { (k, _) -> st.rowOfKey(k) == row }.forEach { (k, li) ->
                Woven(li.first, moving == k, icon = li.second) { moving = if (moving == k) null else k }
            }
        }
    }
}

/** The name on a row's brass holder: the user's own, or the built-in one. */
fun shelfName(s: app.mirror.data.State, row: Int) = s.shelfNames.getOrNull(row)?.trim()?.ifEmpty { null } ?: when (row) {
    0 -> L("на плечиках", "hanging"); 1 -> L("сложено", "folded"); 2 -> L("обувь", "shoes"); else -> L("украшения и мелочи", "jewellery & small things")
}

/** The size: typed, or picked from those already in the wardrobe – the same kind of things first. */
@Composable
fun SizePicker(app: App, cat: Cat, size: String, onPick: (String) -> Unit) {
    Field(size, L("Например, M, 46 или 38", "e.g. M, 46 or 38")) { onPick(it.take(12)) }
    val same = app.s.items.filter { it.cat == cat }.map { it.size }.toSet()
    val known = app.s.sizes.sortedBy { it !in same }
    if (known.isNotEmpty()) FlowRow2 { known.forEach { z -> Woven(z, z == size.trim()) { onPick(if (z == size.trim()) "" else z) } } }
}

/** [tags] with the one being [typed], if any; the same word in another case is the same tag. */
fun withTag(app: App, tags: List<String>, typed: String?): List<String> {
    val n = typed?.trim().orEmpty()
    if (n.isEmpty()) return tags
    return (tags + ((app.s.tags + tags).firstOrNull { it.equals(n, true) } ?: n)).distinct()
}

/**
 * The user's own tags: tap to put one on or take it off; a new one is typed in place. What is being typed belongs to
 * the sheet: with the keyboard up «add» is out of sight, and a tag typed and not added must be saved all the same.
 */
@Composable
fun TagPicker(app: App, tags: List<String>, typing: String?, onType: (String?) -> Unit, onChange: (List<String>) -> Unit) {
    val known = (app.s.tags + tags).distinct()
    FlowRow2 {
        known.forEach { t -> Woven(t, t in tags) { onChange(if (t in tags) tags - t else tags + t) } }
        if (typing == null) Woven("+ " + L("своя метка", "a new tag"), false) { onType("") }
    }
    val v = typing ?: return
    fun add() {
        if (v.isBlank()) { app.toast(L("Сначала напиши метку", "Type a tag first")); return }
        onChange(withTag(app, tags, v)); onType(null)
    }
    Field(v, L("Например, «дача» или «к зелёному пальто»", "e.g. «cottage» or «goes with the green coat»"), onDone = { add() }) { onType(it.take(28)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Kraft(L("добавить", "add"), small = true) { add() }
        HGap(14.dp)
        Stitched(L("отмена", "cancel"), color = C.ink2) { onType(null) }
    }
}
