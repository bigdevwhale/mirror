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

private fun typeWord(t: Char) = when (t) { 'c' -> L("вид вещей", "kind"); 'w' -> L("случай", "occasion"); else -> L("место", "place") }

/** «+ своё»: a name, an icon from the painted set and, for kinds and occasions, which built-in it behaves like. */
@Composable
fun MineForm(app: App, type: Char, base0: Int, onDone: (Mine?) -> Unit) {
    var nm by remember { mutableStateOf("") }
    var ic by remember { mutableStateOf(if (type == 'p') 222 else if (type == 'w') 213 else 200) }
    var base by remember { mutableStateOf(base0) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Field(nm, when (type) {
            'c' -> L("Например, «купальники» или «пижамы»", "e.g. «swimwear» or «pyjamas»")
            'w' -> L("Например, «в офис», «на море», «на лыжи»", "e.g. «office», «beach», «ski trip»")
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
                           pick: (T) -> Unit, mineOn: String?, pickMine: (Mine) -> Unit, base0: Int) {
    var adding by remember { mutableStateOf(false) }
    FlowRow2 {
        builtins.forEach { b -> IconChoice(icon(b), label(b), mineOn == null && isOn(b)) { pick(b) } }
        app.s.mine(type).forEach { m -> IconChoice(ico(m.icon), m.name, mineOn == m.name) { pickMine(m) } }
        if (!adding) Woven("+ " + L("своё", "my own") + " " + typeWord(type), false) { adding = true }
    }
    if (adding) MineForm(app, type, base0) { m -> adding = false; if (m != null) pickMine(m) }
}

@Composable
fun KindPicker(app: App, cat: Cat, kind: String?, onPick: (Cat, String?) -> Unit) =
    ListPicker(app, 'c', Cat.entries, { Art.icon2[it.icon()] }, { it.label }, { it == cat }, { onPick(it, null) }, kind,
        { m -> onPick(Cat.entries[m.base.coerceIn(0, Cat.entries.size - 1)], m.name) }, cat.ordinal)

@Composable
fun WearPicker(app: App, w: Int, wear: String?, onPick: (Int, String?) -> Unit) =
    ListPicker(app, 'w', Warmth.all, { Art.icon2[warmthIcon(it)] }, { Warmth.label(it) }, { it == w }, { onPick(it, null) }, wear,
        { m -> onPick(m.base, m.name) }, w)

@Composable
fun PlacePicker(app: App, place: Place, spot: String?, onPick: (Place, String?) -> Unit) =
    ListPicker(app, 'p', Place.entries, { Art.icon2[it.icon] }, { it.label }, { it == place }, { onPick(it, null) }, spot,
        { m -> onPick(place, m.name) }, 0)

/** Settings: the user's own entries of every list, each can be removed; new ones are added right here too. */
@Composable
fun MineSettings(app: App) {
    var adding by remember { mutableStateOf<Char?>(null) }
    listOf('c' to L("Свои виды вещей", "My kinds"), 'w' to L("Свои случаи – когда носить", "My occasions"), 'p' to L("Свои места", "My places")).forEach { (t, title) ->
        Heading(when (t) { 'c' -> Art.icon[0]; 'w' -> Art.icon2[6]; else -> Art.icon2[13] }, title)
        val ms = app.s.mine(t)
        if (ms.isNotEmpty()) Text(L("Нажми, чтобы убрать: вещи вернутся к обычному значению.", "Tap to remove: things go back to the built-in value."), style = body(13.sp, C.ink2, italic = true))
        FlowRow2 {
            ms.forEach { m ->
                Woven(m.name + "  ×", false, icon = ico(m.icon)) {
                    app.update { st -> st.copy(mine = st.mine - m, items = st.items.map { x ->
                        when (t) { 'c' -> if (x.kind == m.name) x.copy(kind = null) else x; 'w' -> if (x.wear == m.name) x.copy(wear = null) else x; else -> if (x.spot == m.name) x.copy(spot = null) else x }
                    }) }
                    app.toast(L("«${m.name}» убрано", "«${m.name}» removed"))
                }
            }
            if (adding != t) Woven("+ " + L("добавить", "add"), false) { adding = t }
        }
        if (adding == t) MineForm(app, t, if (t == 'w') 2 else 1) { adding = null }
    }
}
