package app.mirror.ui

import androidx.compose.foundation.layout.requiredSize
import app.mirror.data.whereAt
import app.mirror.data.where
import app.mirror.data.kindKey
import app.mirror.data.wearKey
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import app.mirror.domain.Lang
import app.mirror.domain.warmthIcon
import app.mirror.domain.icon
import app.mirror.domain.Place
import app.mirror.domain.Fam
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.border
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.data.Item
import app.mirror.data.withWhens
import app.mirror.data.whenKeys
import app.mirror.data.Status
import app.mirror.domain.Cat
import app.mirror.domain.L
import app.mirror.domain.Now
import app.mirror.domain.Voice
import app.mirror.domain.Warmth
import app.mirror.domain.date
import app.mirror.domain.fits
import app.mirror.domain.plural
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ready-made selections: one at a time, ALL means none. */
enum class Quick(val icon: () -> Int) { SEASON({ Art.icon[7] }), FORGOT({ Art.icon[9] }), OFF({ Art.icon[8] }), AWAY({ Art.icon2[21] }), ALL({ Art.icon[3] }) }

/** Everything that narrows the wardrobe: a quick selection, then what / when to wear / where it lies. Empty sets let everything through. */
object Sieve {
    var quick by mutableStateOf(Quick.SEASON)
    /** Item.kindKey / Item.wearKey: a built-in name (or warmth number), or «~» and the user's own entry */
    var cats by mutableStateOf(setOf<String>())
    var warm by mutableStateOf(setOf<String>())
    /** Item.where keys: built-in place names and «~spot» */
    var places by mutableStateOf(setOf<String>())
    /** search by name: when typed, it looks through the whole wardrobe */
    var q by mutableStateOf("")
    var searching by mutableStateOf(false)
    /** an open wardrobe section (its tab above the shelves), or null for the usual view */
    var section by mutableStateOf<String?>(null)
    var sizes by mutableStateOf(setOf<String>())
    var tags by mutableStateOf(setOf<String>())
    val count get() = (if (quick != Quick.ALL) 1 else 0) + cats.size + warm.size + places.size + sizes.size + tags.size
    fun pass(it: Item) = (cats.isEmpty() || it.kindKey in cats) && (warm.isEmpty() || it.whenKeys.any { k -> k in warm }) && (places.isEmpty() || it.where in places) &&
        (sizes.isEmpty() || it.size in sizes) && (tags.isEmpty() || it.tags.any { t -> t in tags })
    /** the search: the name, the kind, when, where, the size as a whole and the tags */
    fun hit(s: app.mirror.data.State, it: Item, t: String) = it.title.contains(t, true) || s.kindLabel(it).contains(t, true) || s.wearLabel(it).contains(t, true) ||
        (it.spot ?: it.place.label).contains(t, true) || it.size.equals(t, true) || it.tags.any { g -> g.contains(t, true) }
    fun clear() { quick = Quick.ALL; cats = emptySet(); warm = emptySet(); places = emptySet(); sizes = emptySet(); tags = emptySet(); section = null }
    fun label(k: Quick, f: app.mirror.domain.Facts) = when (k) {
        Quick.SEASON -> L("по погоде", "for the weather"); Quick.FORGOT -> L("забытые · ${f.forgotten.size}", "forgotten · ${f.forgotten.size}")
        Quick.OFF -> L("не по сезону", "off-season"); Quick.AWAY -> L("в стирке и у друзей", "washing & lent"); Quick.ALL -> L("все вещи", "everything")
    }
    fun apply(k: Quick, f: app.mirror.domain.Facts): List<Item> = when (k) {
        Quick.SEASON -> f.live.filter { fits(it) }; Quick.FORGOT -> f.forgotten; Quick.ALL -> f.live
        Quick.OFF -> f.live.filter { !fits(it) }; Quick.AWAY -> f.live.filter { it.status != Status.IN }
    }
    fun found(s: app.mirror.data.State, f: app.mirror.domain.Facts): List<Item> {
        val t = q.trim()
        if (t.isNotEmpty()) return f.live.filter { hit(s, it, t) }
        val sec = section
        // a section «not now» keeps its things out of the usual view; its own tab or «everything» shows them
        val away = if (sec == null && quick != Quick.ALL) s.awaySections else emptySet()
        return apply(quick, f).filter { pass(it) && (sec == null || it.section == sec) && it.section !in away }
    }
    fun placeName(s: app.mirror.data.State, key: String) = if (key.startsWith("~")) key.drop(1) else Place.valueOf(key).label
    fun placeIcon(s: app.mirror.data.State, key: String) = if (key.startsWith("~")) ico(s.mine('p', key.drop(1))?.icon ?: 22) else Art.icon2[Place.valueOf(key).icon]
    fun catName(key: String) = if (key.startsWith("~")) key.drop(1) else Cat.valueOf(key).label
    fun catIcon(s: app.mirror.data.State, key: String) = if (key.startsWith("~")) ico(s.mine('c', key.drop(1))?.icon ?: 0) else Art.icon2[Cat.valueOf(key).icon()]
    fun wearName(key: String) = if (key.startsWith("~")) key.drop(1) else Warmth.label(key.toInt())
    fun wearIcon(s: app.mirror.data.State, key: String) = if (key.startsWith("~")) ico(s.mine('w', key.drop(1))?.icon ?: 8) else Art.icon2[warmthIcon(key.toInt())]
}

@Composable
fun WardrobeScreen(app: App) {
    val s = app.s; val f = app.f
    val live = f.live
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val H = maxHeight
        Image(painterResource(Art.wardrobe), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(L("Шкаф", "Wardrobe"), style = display(if (Lang.ru) 34.sp else 27.sp, C.cream), maxLines = 1, softWrap = false)
                    // when a selection hides some things, say how many are shown, and offer them all back
                    val shown = Sieve.found(s, f).size
                    if (shown < live.size) Text(L("$shown из ${live.size} · показать все", "$shown of ${live.size} · show all"), style = body(14.sp, C.cream, italic = true), maxLines = 1,
                        modifier = Modifier.tap { Sieve.clear(); Sieve.q = ""; Sieve.searching = false })
                    else Text(plural(live.size, "вещь", "вещи", "вещей", "thing", "things"), style = body(14.sp, C.cream, italic = true), maxLines = 1)
                }
                Kraft(L("разбор", "clear-out"), small = true) { declutter(app) }
                HGap(8.dp)
                Lacquer("+ " + L("вещь", "thing"), small = true) { app.open(Sheet.AddFrom) }
            }
            Gap(8.dp)
            FilterRow(app)
        }
        val show = Sieve.found(s, f)
        val ord = compareByDescending<Item> { f.dust(it) }.thenBy { f.idle(it) }
        // each kind lies on its row (the user can move kinds between rows in «my lists»); inside a row, by kind
        val byKind = compareBy<Item> { it.cat.ordinal }.thenBy { it.kind ?: "" }.then(ord)
        val hang = show.filter { s.rowOf(it) == 0 }.sortedWith(byKind)
        val shelf1 = show.filter { s.rowOf(it) == 1 }.sortedWith(byKind)
        val shelf2 = show.filter { s.rowOf(it) == 2 }.sortedWith(byKind)
        val shelf3 = show.filter { s.rowOf(it) == 3 }.sortedWith(byKind)
        if (live.isEmpty()) {
            Card(tilt = -1.2f, modifier = Modifier.align(Alignment.Center).padding(horizontal = 40.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(L("Шкаф пуст", "The wardrobe is empty"), style = display(24.sp))
                    Gap(6.dp)
                    Text(L("Сфотографируй первую вещь – зеркальцо вырежет её из фона и повесит сюда.", "Photograph your first thing – the mirror cuts it out and hangs it here."), style = body(15.sp, C.ink2), textAlign = TextAlign.Center)
                    Gap(12.dp)
                    Lacquer(L("сфотографировать", "take a photo")) { app.open(Sheet.AddFrom) }
                }
            }
        } else if (show.isEmpty()) {
            Card(tilt = -1f, modifier = Modifier.align(Alignment.Center).padding(horizontal = 40.dp)) {
                Text(if (Sieve.q.isNotBlank()) L("«${Sieve.q.trim()}» не нашлось. Может, назвала иначе?", "No «${Sieve.q.trim()}». Maybe it has another name?")
                    else L("Здесь пусто. Сними пару фильтров – лента с «×» наверху.", "Nothing here. Take off a filter – the tapes with «×» above."), style = voice(18.sp), textAlign = TextAlign.Center)
            }
        }
        // the rail, then three shelves: rows sit on the painted wood
        Shelf(app, hang, Modifier.offset(y = H * .176f).height(H * .29f), hanging = true, header = shelfName(s, 0) + " · " + hang.size)
        Shelf(app, shelf1, Modifier.offset(y = H * .574f - 118.dp).height(118.dp), hanging = false)
        Shelf(app, shelf2, Modifier.offset(y = H * .706f - 80.dp).height(80.dp), hanging = false, box = 76.dp)
        Shelf(app, shelf3, Modifier.offset(y = H * .814f - 60.dp).height(60.dp), hanging = false, box = 60.dp)
        // the user's sections: tabs in the free strip under the bottom board, above the drawers
        SectionTabs(app, Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 14.dp, bottom = 90.dp))
        // brass holders on the front edge of each board name what lies there
        Holder(shelfName(s, 1) + " · " + shelf1.size, Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = H * .584f), icon = Art.icon2[1])
        Holder(shelfName(s, 2) + " · " + shelf2.size, Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = H * .716f), icon = Art.icon2[4])
        Holder(shelfName(s, 3) + " · " + shelf3.size, Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = H * .824f), icon = Art.icon3[5])
    }
}

@Composable
private fun Shelf(app: App, its: List<Item>, modifier: Modifier, hanging: Boolean, box: Dp? = null, header: String? = null) {
    val f = app.f
    val st = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Box(modifier.fillMaxWidth()) {
    LazyRow(Modifier.fillMaxSize(), state = st, contentPadding = PaddingValues(start = 34.dp, end = 60.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = if (hanging) Alignment.Top else Alignment.Bottom) {
        // a sign hung on the rail like the first hanger
        if (header != null) item { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(Art.icon[0]), null, Modifier.size(46.dp, 30.dp).offset(y = 5.dp))
            Holder(header)
        } }
        items(its, key = { it.id }) { it ->
            val dust = f.dust(it)
            val away = it.status != Status.IN
            Box(Modifier.tap { app.open(Sheet.Thing(it.id)) }) {
                if (hanging) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(Art.icon[0]), null, Modifier.size(46.dp, 30.dp).offset(y = 5.dp))
                    ThingPic(it, Modifier.size(100.dp, if (it.cat == Cat.TOP) 150.dp else 190.dp), dim = dust > 0 || away, align = Alignment.TopCenter)
                } else ThingPic(it, if (box != null) Modifier.size(box, box - 2.dp) else Modifier.size(68.dp, 110.dp), dim = dust > 0 || away, align = Alignment.BottomCenter)
                if (dust > 0) DustMarks(dust, Modifier.matchParentSize())
                if (away) Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                    Text(if (it.status == Status.WASH) L("в стирке", "washing") else L("у ", "with ") + (it.lentTo ?: L("друзей", "friends")),
                        style = mono(9.sp, C.lacquer, .5.sp), modifier = Modifier.rotate(-8f).background(C.paper).padding(horizontal = 5.dp, vertical = 2.dp))
                }
            }
        }
    }
    // more things further along the rail: a shadow at the edge and a brass «ещё N →»
    val hidden by remember(its) { derivedStateOf { val v = st.layoutInfo.visibleItemsInfo; if (v.isEmpty()) 0 else (st.layoutInfo.totalItemsCount - 1 - v.last().index).let { n -> if (st.canScrollForward) maxOf(n, 1) else 0 } } }
    if (hidden > 0) {
        Box(Modifier.align(Alignment.CenterEnd).width(56.dp).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xAA120A06)))))
        Holder(L("ещё $hidden →", "$hidden more →"), Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = if (hanging) 44.dp else 0.dp).tap { scope.launch { st.animateScrollToItem((st.firstVisibleItemIndex + 3).coerceAtMost(st.layoutInfo.totalItemsCount - 1)) } })
    }
    }
}

/** The search: a length of tape with a magnifier to type on, and a × to put it away. */
@Composable
fun SearchTape(q: String, onType: (String) -> Unit, modifier: Modifier = Modifier, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(modifier.fillMaxWidth().height(46.dp).painted(kit(Art.kTape), .02f, 0f, .02f, 0f).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(Art.icon2[23]), null, Modifier.size(30.dp)); HGap(8.dp)
        Box(Modifier.weight(1f)) {
            if (q.isEmpty()) Text(L("какую вещь ищем?", "which thing are we looking for?"), style = body(17.sp, C.ink2, italic = true))
            BasicTextField(q, onType, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, textStyle = body(17.sp, C.ink), cursorBrush = SolidColor(C.lacquer))
        }
        Text("×", style = display(28.sp, C.lacquer), modifier = Modifier.tap(onClose).padding(horizontal = 10.dp))
    }
}

/** The tapes above the shelves: search, «подобрать», then whatever is pinned – each pinned tape comes off with a tap. */
@Composable
private fun FilterRow(app: App) {
    val s = app.s; val f = app.f
    if (Sieve.searching) {
        SearchTape(Sieve.q, { Sieve.q = it }) { Sieve.q = ""; Sieve.searching = false }
        return
    }
    val scroll = rememberScrollState()
    Box {
        Row(Modifier.horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Woven(L("найти", "find"), false, icon = Art.icon2[23]) { Sieve.searching = true }
            Woven(L("подобрать", "sort out") + if (Sieve.count > 0) " · ${Sieve.count}" else "", false, icon = Art.icon[14]) { app.open(Sheet.Sieve) }
            if (Sieve.quick != Quick.ALL) Woven(Sieve.label(Sieve.quick, f) + "  ×", true, icon = Sieve.quick.icon()) { Sieve.quick = Quick.ALL }
            Sieve.cats.forEach { k -> Woven(Sieve.catName(k) + "  ×", true, icon = Sieve.catIcon(s, k)) { Sieve.cats -= k } }
            Sieve.warm.forEach { k -> Woven(Sieve.wearName(k) + "  ×", true, icon = Sieve.wearIcon(s, k)) { Sieve.warm -= k } }
            Sieve.places.forEach { k -> Woven(Sieve.placeName(s, k) + "  ×", true, icon = Sieve.placeIcon(s, k)) { Sieve.places -= k } }
            Sieve.sizes.forEach { k -> Woven(k + "  ×", true, icon = Art.icon[14]) { Sieve.sizes -= k } }
            Sieve.tags.forEach { k -> Woven(k + "  ×", true, icon = Art.icon[11]) { Sieve.tags -= k } }
            HGap(24.dp)
        }
        if (scroll.canScrollForward) Box(Modifier.align(Alignment.CenterEnd).width(40.dp).height(48.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xCC1A0F08)))))
    }
}

/** The user's sections as slim card-index tabs: «весь шкаф» and one tab each; a section «not now» is pale until opened. */
@Composable
private fun SectionTabs(app: App, modifier: Modifier) {
    val ms = app.s.mine('s')
    if (ms.isEmpty()) return
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable fun Tab(text: String, icon: Int?, on: Boolean, pale: Boolean, onClick: () -> Unit) =
            Row(Modifier.tap(onClick).graphicsLayer { alpha = if (pale && !on) .55f else 1f }.height(32.dp)
                .background(if (on) C.cream else C.cream.copy(alpha = .78f), androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                .border(if (on) 2.dp else 1.dp, C.brass, androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                .padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { Image(painterResource(icon), null, Modifier.size(20.dp)); HGap(4.dp) }
                Text(text, style = body(14.sp, if (on) C.lacquer else C.ink).copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), maxLines = 1)
            }
        Tab(L("весь шкаф", "all"), null, Sieve.section == null, false) { Sieve.section = null }
        ms.forEach { m ->
            val on = Sieve.section == m.name
            // opening a section shows all of it, whatever the weather
            Tab(m.name, ico(m.icon), on, m.base == 1) { if (on) Sieve.section = null else { Sieve.section = m.name; Sieve.quick = Quick.ALL } }
        }
        HGap(16.dp)
    }
}

/* ---------------- the hang tag of a thing ---------------- */

@Composable
fun ThingTag(app: App, id: String) {
    val s = app.s; val f = app.f
    val it = s.item(id) ?: return
    val ws = f.wearsOf(id)
    val last = ws.lastOrNull()
    val cpw = f.costPerWear(it)
    val line = Voice.thing(s, f, it)
    Column(Modifier.fillMaxWidth().tap { }, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.width(272.dp).height(532.dp).clipToBounds()) {
            val w = maxWidth
            // the tag hangs from above the edge: its string is cut off
            Image(painterResource(Art.tag), null, Modifier.width(w).height(w * 900f / 382f).offset(y = -(w * 900f / 382f) * .165f), contentScale = ContentScale.FillBounds)
            Column(Modifier.fillMaxSize().padding(start = 30.dp, end = 30.dp, top = w * 900f / 382f * .153f, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ThingPic(it, Modifier.size(if (it.tags.isEmpty()) 84.dp else 58.dp))
                Gap(8.dp)
                Text(it.title, style = display(25.sp, C.kraftInk), textAlign = TextAlign.Center, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(ico(s.kindIcon(it))), null, Modifier.size(22.dp)); HGap(3.dp)
                    Text(s.kindLabel(it).lowercase() + (if (it.size.isEmpty()) "" else " · " + it.size), style = body(15.sp, C.kraftInk), maxLines = 1); HGap(10.dp)
                    Image(painterResource(ico(s.wearIcon(it))), null, Modifier.size(22.dp)); HGap(3.dp)
                    Text(s.wearLabel(it).substringBefore(", ").lowercase() + (if (it.whenKeys.size > 1) " +${it.whenKeys.size - 1}" else ""), style = body(15.sp, C.kraftInk), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                }
                if (it.tags.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(Art.icon[11]), null, Modifier.size(18.dp)); HGap(4.dp)
                    Text(it.tags.joinToString(", "), style = body(14.sp, C.kraftInk, italic = true), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                }
                Gap(4.dp)
                // where it lies (or where it is now): the point of the app after a long winter
                Row(Modifier.tap { app.replace(Sheet.Edit(id)) }, verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(when (it.status) { Status.WASH -> Art.icon2[21]; Status.LENT -> Art.icon2[22]; else -> ico(s.whereIcon(it)) }), null, Modifier.size(30.dp))
                    HGap(6.dp)
                    Text(when (it.status) {
                        Status.WASH -> L("сейчас в стирке", "in the wash now"); Status.LENT -> L("сейчас у ", "now with ") + (it.lentTo ?: L("друзей", "friends"))
                        Status.GONE -> L("отпущено", "let go"); else -> it.whereAt()
                    }, style = body(16.sp, C.kraftInk, italic = true), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                    Text(" ✎", style = body(15.sp, C.kraftInk.copy(alpha = .6f)))
                }
                Gap(6.dp)
                Leader(L("выходов", "worn"), "${ws.size}", C.kraftInk)
                Leader(L("последний раз", "last worn"), last?.let { Voice.fmt(it) } ?: L("ни разу", "never"), C.kraftInk)
                if (cpw != null) Leader(L("цена выхода", "per wear"), "$cpw ₽", if (cpw < 300) C.green else C.lacquer)
                else if (it.price > 0) Leader(L("цена", "price"), "${it.price} ₽", C.kraftInk)
                Gap(8.dp)
                Stitch(f.wearsOf(id), it.col, s.sex == 'f')
            }
        }
        Card(tilt = -1f, modifier = Modifier.padding(horizontal = 28.dp)) { Text(line.text, style = voice(17.sp), textAlign = TextAlign.Center) }
        Gap(14.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (it.status != Status.GONE) Lacquer(L("надеть сегодня", "wear today"), small = true) { app.close(); app.pick(((s.days[Now.day]?.items ?: emptyList()) + id).distinct()) }
            Kraft(if (it.status == Status.WASH) L("из стирки", "washed") else L("в стирку", "to wash"), small = true) {
                app.update { st -> st.copy(items = st.items.map { x -> if (x.id == id) x.copy(status = if (x.status == Status.WASH) Status.IN else Status.WASH, washSince = Now.day) else x }) }
                app.toast(if (it.status == Status.WASH) L("Снова в шкафу", "Back in the wardrobe") else L("В стирке. Вернётся сама через два дня", "In the wash. Back by itself in two days"))
            }
        }
        Gap(10.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(Art.icon2[22], if (it.status == Status.LENT) L("вернули", "returned") else L("одолжить", "lend")) {
                if (it.status == Status.LENT) { app.update { st -> st.copy(items = st.items.map { x -> if (x.id == id) x.copy(status = Status.IN, lentTo = null) else x }) }; app.toast(L("Вернулось домой", "Back home")) }
                else app.replace(Sheet.Lend(id))
            }
            Tile(Art.icon[14], L("изменить", "edit")) { app.replace(Sheet.Edit(id)) }
            Tile(Art.icon[2], L("отпустить", "let go")) { app.replace(Sheet.Release(id, false)) }
        }
        Gap(72.dp)
    }
}

/** The last twelve months as twelve little squares of canvas: a cross-stitch in each month the thing was worn, the number if more than once. */
@Composable
fun Stitch(wears: List<Int>, col: Long, she: Boolean) {
    val c = Color(col).let { if (it.red + it.green + it.blue > 2.3f) C.thread else it }
    val now = date(Now.day)
    val months = (11 downTo 0).map { now.minusMonths(it.toLong()) }
    val per = months.map { m -> wears.count { d -> val x = date(d); x.year == m.year && x.monthValue == m.monthValue } }
    Column(Modifier.fillMaxWidth()) {
        Text(if (she) L("Сколько раз надевала – по месяцам", "Times worn – by month") else L("Сколько раз надевал – по месяцам", "Times worn – by month"),
            style = body(13.sp, C.kraftInk, italic = true))
        Gap(3.dp)
        Row(Modifier.fillMaxWidth()) {
            months.forEachIndexed { i, m ->
                val n = per[i]
                Column(Modifier.weight(1f).padding(horizontal = 1.5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // a square of canvas: empty months stay bare, worn ones get a faint cross-stitch and the count on top
                    Box(Modifier.fillMaxWidth().height(19.dp).background(if (n > 0) c.copy(alpha = .16f) else C.kraftInk.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                        if (n > 0) {
                            Canvas(Modifier.size(13.dp)) {
                                val k = 1.6.dp.toPx()
                                drawLine(c.copy(alpha = .35f), Offset(0f, 0f), Offset(size.width, size.height), k, StrokeCap.Round)
                                drawLine(c.copy(alpha = .35f), Offset(size.width, 0f), Offset(0f, size.height), k, StrokeCap.Round)
                            }
                            Text("$n", style = display(14.sp, C.kraftInk))
                        }
                    }
                    Text(Voice.month(m.monthValue).take(1).uppercase(), style = body(10.sp, C.kraftInk.copy(alpha = if (i == 11) 1f else .65f)))
                }
            }
        }
    }
}

/* ---------------- adding a thing ---------------- */

@Composable
fun AddFromSheet(app: App) {
    PaperSheet {
        Text(L("Новая вещь", "A new thing"), style = display(30.sp))
        Gap(6.dp)
        Text(L("Разложи вещь на ровном фоне – на кровати, на полу – и сфотографируй сверху. Зеркальце само вырежет её из фона.", "Lay the thing flat on a plain background – a bed, the floor – and shoot from above. The mirror cuts it out by itself."), style = body(15.sp, C.ink2))
        Gap(18.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Lacquer(L("камера", "camera")) { app.close(); app.camera() }
            Kraft(L("из галереи", "from gallery")) { app.close(); app.gallery() }
        }
    }
}

@Composable
fun AddSheet(app: App, d: Draft) {
    var name by remember { mutableStateOf("") }
    // every tag starts clean (#14): marks carried over from the last thing had to be taken off one by one
    var cat by remember { mutableStateOf(Cat.TOP) }
    var whens by remember { mutableStateOf(emptyList<String>()) }
    var section by remember { mutableStateOf<String?>(null) }
    var size by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf(emptyList<String>()) }
    var typed by remember { mutableStateOf<String?>(null) }
    var rot by remember { mutableStateOf(0) }
    var zoom by remember { mutableStateOf(1f) }
    var tune by remember { mutableStateOf(false) }
    val weather = Now.need.coerceIn(0, 5).toString()
    var price by remember { mutableStateOf("") }
    var place by remember { mutableStateOf(Place.WARDROBE) }
    var spot by remember { mutableStateOf<String?>(null) }
    var kind by remember { mutableStateOf<String?>(null) }
    val probe = remember(d.file) { Item("draft", "", Cat.TOP, 0, Fam.GREY, photo = d.file, added = Now.day) }
    val more = d.n < d.of
    fun hang() {
        val nm = name.trim().ifEmpty { kind ?: when (cat) { Cat.OUTER -> L("Куртка", "Jacket"); Cat.TOP -> L("Кофта", "Top"); Cat.BOTTOM -> L("Брюки", "Trousers"); Cat.DRESS -> L("Платье", "Dress"); Cat.SHOES -> L("Обувь", "Shoes"); Cat.ACC -> L("Аксессуар", "Accessory") } }
        val item = Item("u${System.currentTimeMillis()}", nm, cat, 2, Fam.of(d.color), 'f', price.toIntOrNull() ?: 0, 0xFF000000 or d.color.toLong(), photo = d.file, added = Now.day, place = place, spot = spot, kind = kind, section = section, size = size.trim(), tags = withTag(app, tags, typed), rot = rot, zoom = zoom)
            .withWhens(whens.ifEmpty { listOf(weather) }, app.s)
        app.update { it.copy(items = it.items + item, shine = it.shine + 2) }
        app.last = item
    }
    PaperSheet(maxHeight = 780.dp, footer = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Lacquer(if (more) L("повесить · дальше", "hang · next") else if (d.cam) L("повесить", "hang it") else L("повесить в шкаф", "hang it up"), Modifier.weight(1f)) {
                hang(); app.close()
                if (!more) {
                    val fz = app.f.forgotten.size
                    app.toast(if (d.of > 1) L("Все ${d.of} вещей в шкафу. +${d.of * 2} блеска", "All ${d.of} things are in. +${d.of * 2} shine")
                        else if (fz >= 4) L("Повешено. Зеркальце ревнует: $fz забытых вещей", "Hung up. The mirror is jealous: $fz forgotten things") else L("Повешено в шкаф. +2 блеска", "Hung up. +2 shine"))
                    app.checkGems()
                }
            }
            if (d.cam) { HGap(8.dp); Kraft(L("+ ещё снимок", "+ another"), small = true) { hang(); app.close(); app.toast(L("Повешено. Снимай следующую", "Hung up. Shoot the next one")); app.camera() } }
        }
        if (more) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Stitched(L("пропустить это фото", "skip this photo"), color = C.ink2) { app.store.photo(d.file).delete(); app.close() } }
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Новая вещь", "A new thing"), style = display(30.sp), modifier = Modifier.weight(1f))
            if (d.of > 1) Text(L("${d.n} из ${d.of}", "${d.n} of ${d.of}"), style = display(20.sp, C.lacquer))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(110.dp, 120.dp).background(C.paper2).dashedBorder(C.ink2.copy(alpha = .4f), 4.dp), contentAlignment = Alignment.Center) {
                ThingPic(probe.copy(rot = rot, zoom = zoom), Modifier.fillMaxSize().clipToBounds().padding(6.dp))
            }
            HGap(12.dp)
            Column(Modifier.weight(1f)) {
                Text(if (d.cut) L("Фон убран.", "Background removed.") else L("Фон убрать не вышло – повешу как есть.", "Couldn't remove the background – I'll hang it as it is."), style = body(14.sp, C.ink2, italic = true))
                Field(name, L("Название, можно потом", "Name, can wait")) { name = it }
                Field(price, L("Цена, ₽ – необязательно", "Price – optional"), numeric = true) { price = it.filter { c -> c.isDigit() }.take(7) }
            }
        }
        if (tune) Tuner(rot, zoom) { r, z -> rot = r; zoom = z }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!tune) Stitched(L("повернуть картинку", "turn the picture")) { tune = true }
            app.last?.let { l ->
                Stitched(L("как у прошлой", "same as the last"), color = C.lacquer) {
                    cat = l.cat; kind = l.kind; whens = l.whenKeys; place = l.place; spot = l.spot; section = l.section; size = l.size; tags = l.tags
                }
            }
        }
        Heading(Art.icon[0], L("Что это", "What it is"))
        KindPicker(app, cat, kind) { c, k -> cat = c; kind = k }
        Heading(Art.icon2[6], L("Когда носить", "When to wear"))
        WearPicker(app, whens) { whens = it }
        if (whens.isEmpty()) Text(L("Не отметишь – повешу как «${Warmth.label(weather.toInt()).lowercase()}», по сегодняшней погоде.", "Leave it and I'll go by today's weather: «${Warmth.label(weather.toInt()).lowercase()}»."), style = body(13.sp, C.ink2, italic = true))
        Heading(Art.icon2[13], L("Где будет лежать", "Where it will be kept"))
        PlacePicker(app, place, spot) { p, sp -> place = p; spot = sp }
        if (app.s.mine('s').isNotEmpty()) {
            Heading(Art.icon[3], L("Отдел шкафа", "Wardrobe section"))
            SectionPicker(app, section) { section = it }
        }
        Heading(Art.icon[14], L("Размер", "Size"))
        SizePicker(app, cat, size) { size = it }
        Heading(Art.icon[11], L("Метки", "Tags"))
        TagPicker(app, tags, typed, { typed = it }) { tags = it }
    }
}

/** Turning and scaling the picture of a thing. */
@Composable
private fun Tuner(rot: Int, zoom: Float, set: (Int, Float) -> Unit) {
    fun turn(d: Int) = set(Math.floorMod(rot + d, 360), zoom)
    fun scale(d: Float) = set(rot, (Math.round((zoom + d) * 10) / 10f).coerceIn(.5f, 2f))
    FlowRow2 {
        Woven("↺ 90°", false) { turn(-90) }
        Woven("↻ 90°", false) { turn(90) }
        Woven("↶ 5°", false) { turn(-5) }
        Woven("↷ 5°", false) { turn(5) }
        Woven(L("− мельче", "− smaller"), false) { scale(-.1f) }
        Woven(L("+ крупнее", "+ bigger"), false) { scale(.1f) }
        if (rot != 0 || zoom != 1f) Woven(L("как было", "reset"), false) { set(0, 1f) }
    }
}

@Composable
fun FlowRow2(content: @Composable () -> Unit) {
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
}

@Composable
fun EditSheet(app: App, id: String) {
    val it = app.s.item(id) ?: return
    var name by remember { mutableStateOf(it.title) }
    var cat by remember { mutableStateOf(it.cat) }
    var whens by remember { mutableStateOf(it.whenKeys) }
    var section by remember { mutableStateOf(it.section) }
    var size by remember { mutableStateOf(it.size) }
    var tags by remember { mutableStateOf(it.tags) }
    var typed by remember { mutableStateOf<String?>(null) }
    var price by remember { mutableStateOf(if (it.price > 0) it.price.toString() else "") }
    var place by remember { mutableStateOf(it.place) }
    var spot by remember { mutableStateOf(it.spot) }
    var kind by remember { mutableStateOf(it.kind) }
    var rot by remember { mutableStateOf(it.rot) }
    var zoom by remember { mutableStateOf(it.zoom) }
    PaperSheet(maxHeight = 780.dp, footer = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Lacquer(L("сохранить", "save")) {
                app.update { st -> st.copy(items = st.items.map { x -> if (x.id == id) x.copy(name = name.trim().ifEmpty { x.name }, cat = cat, price = price.toIntOrNull() ?: 0, place = place, spot = spot, kind = kind, rot = rot, zoom = zoom, section = section, size = size.trim(), tags = withTag(app, tags, typed)).withWhens(whens, st) else x }) }
                app.replace(Sheet.Thing(id))
            }
            HGap(16.dp)
            Stitched(L("удалить совсем", "delete for good"), color = C.lacquer) {
                app.update { st -> st.copy(items = st.items.filter { x -> x.id != id }) }
                it.photo?.let { p -> app.store.photo(p).delete() }
                app.close(); app.toast(L("Удалено", "Deleted"))
            }
        }
    }) {
        Text(L("Бирка", "The tag"), style = display(30.sp))
        Field(name, L("Название", "Name")) { name = it }
        Heading(Art.icon[12], L("Картинка", "The picture"))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(120.dp, 140.dp).background(C.paper).dashedBorder(C.ink2).clipToBounds()) {
                ThingPic(it.copy(rot = rot, zoom = zoom), Modifier.fillMaxSize().padding(8.dp))
            }
            HGap(12.dp)
            Box(Modifier.weight(1f)) { Tuner(rot, zoom) { r, z -> rot = r; zoom = z } }
        }
        Heading(Art.icon2[13], L("Где лежит", "Where it is kept"))
        PlacePicker(app, place, spot) { p, sp -> place = p; spot = sp }
        Heading(Art.icon[0], L("Что это", "What it is"))
        KindPicker(app, cat, kind) { c, k -> cat = c; kind = k }
        Heading(Art.icon2[6], L("Когда носить", "When to wear"))
        WearPicker(app, whens) { whens = it }
        Heading(Art.icon[3], L("Отдел шкафа", "Wardrobe section"))
        SectionPicker(app, section) { section = it }
        Heading(Art.icon[14], L("Размер", "Size"))
        SizePicker(app, cat, size) { size = it }
        Heading(Art.icon[11], L("Метки", "Tags"))
        TagPicker(app, tags, typed, { typed = it }) { tags = it }
        Gap(8.dp); Caption(L("цена, ₽", "price"))
        Field(price, L("Цена, ₽", "Price"), numeric = true) { price = it.filter { c -> c.isDigit() }.take(7) }
    }
}

@Composable
fun LendSheet(app: App, id: String) {
    val it = app.s.item(id) ?: return
    var who by remember { mutableStateOf("") }
    PaperSheet {
        Text(L("Кому одолжить?", "Lend to whom?"), style = display(30.sp))
        Text(it.title, style = body(15.sp, C.ink2, italic = true))
        Field(who, L("Например, Оле", "e.g. Kate")) { who = it }
        Gap(14.dp)
        Lacquer(L("одолжить", "lend")) {
            val to = who.trim().ifEmpty { L("друзей", "friends") }
            app.update { st -> st.copy(items = st.items.map { x -> if (x.id == id) x.copy(status = Status.LENT, lentTo = to) else x }) }
            app.close(); app.toast(L("Зеркальце запомнило: ${it.title.lowercase()} у $to", "The mirror remembers: the ${it.title.lowercase()} is with $to"))
        }
    }
}

/* ---------------- letting go ---------------- */

fun declutter(app: App) {
    val c = app.s.items.filter { it.status == Status.IN && app.f.idle(it) > 365 }
    if (c.isEmpty()) app.toast(L("Разбирать нечего: всё в деле", "Nothing to clear out: everything is in use"))
    else app.open(Sheet.Release(c.first().id, true))
}

@Composable
fun ReleaseSheet(app: App, id: String, chain: Boolean) {
    val it = app.s.item(id) ?: return
    val f = app.f
    val left = app.s.items.count { x -> x.status == Status.IN && f.idle(x) > 365 }
    fun done(how: String) {
        if (how == "keep") {
            app.update { st -> st.copy(items = st.items.map { x -> if (x.id == id) x.copy(added = Now.day, promise = Now.day + 30) else x }) }
            app.toast(L("Хорошо. Но надень ${Voice.pron(it)} до ${Voice.fmt(Now.day + 30)} – я прослежу", "Fine. But wear it by ${Voice.fmt(Now.day + 30)} – I'll be watching"))
        } else {
            app.update { st -> st.copy(items = st.items.map { x -> if (x.id == id) x.copy(status = Status.GONE, goneOn = Now.day, goneHow = how) else x }, released = st.released + 1, shine = st.shine + 10) }
            app.toast(when (how) { "give" -> L("Пусть радует кого-то ещё. +10 блеска", "May it make someone else happy. +10 shine"); "sell" -> L("Выставлено. +10 блеска", "Listed. +10 shine"); else -> L("Спасибо за службу. +10 блеска", "Thanks for the service. +10 shine") })
        }
        app.close(); app.checkGems()
        if (chain) app.scope.launch2 { declutter(app) }
    }
    PaperSheet {
        if (chain) Caption(L("разбор · осталось ${left}", "clear-out · $left left"), color = C.lacquer)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThingPic(it, Modifier.size(120.dp, 150.dp))
            HGap(14.dp)
            Column {
                Text(it.title, style = display(26.sp))
                Text(f.lastWorn(id)?.let { L("последний раз ", "last worn ") + Voice.fmt(it) } ?: L("ни разу не надето", "never worn"), style = mono(10.sp, C.ink2, .8.sp))
                Gap(8.dp)
                Text(if (f.idle(it) > 365) L("Больше года без дела. Отпустим ${Voice.pron(it)} с миром?", "Over a year unused. Shall we let it go in peace?") else L("Отпустить – не выбросить. Это просьба о новом доме.", "Letting go isn't throwing away. It's asking for a new home."), style = voice(17.sp))
            }
        }
        Gap(16.dp)
        FlowRow2 {
            Kraft(L("оставить", "keep"), small = true) { done("keep") }
            Kraft(L("подарить", "give away"), small = true) { done("give") }
            Kraft(L("продать", "sell"), small = true) { done("sell") }
            Kraft(L("в утиль", "recycle"), small = true) { done("bin") }
        }
    }
}

fun kotlinx.coroutines.CoroutineScope.launch2(block: () -> Unit) { launch { delay(500); block() } }


/** «Подобрать»: one place for every filter – quick selections, then what / when / where. */
@Composable
fun SieveSheet(app: App) {
    val st = app.s; val f = app.f
    val live = f.live
    fun n(p: (Item) -> Boolean) = live.count(p)
    PaperSheet(maxHeight = 780.dp, footer = {
        val found = Sieve.found(st, f).size
        Lacquer(L("показать ", "show ") + plural(found, "вещь", "вещи", "вещей", "thing", "things"), Modifier.fillMaxWidth()) { app.close() }
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Подобрать", "Sort out"), style = display(30.sp), modifier = Modifier.weight(1f))
            if (Sieve.count > 0) Stitched(L("сбросить всё", "clear all")) { Sieve.clear() }
        }
        Heading(Art.icon[13], L("Готовые подборки", "Ready-made"))
        FlowRow2 { Quick.entries.forEach { k -> IconChoice(k.icon(), Sieve.label(k, f), Sieve.quick == k) { Sieve.quick = if (Sieve.quick == k) Quick.ALL else k } } }
        Heading(Art.icon[0], L("Что", "What"))
        FlowRow2 {
            (Cat.entries.map { it.name } + st.mine('c').map { "~" + it.name }).forEach { key ->
                val k = n { it.kindKey == key }
                if (k > 0 || key in Sieve.cats) IconChoice(Sieve.catIcon(st, key), Sieve.catName(key) + " · " + k, key in Sieve.cats) { Sieve.cats = Sieve.cats.toggle(key) }
            }
        }
        Heading(Art.icon2[6], L("Когда носить", "When to wear"))
        FlowRow2 {
            (Warmth.all.map { it.toString() } + st.mine('w').map { "~" + it.name }).forEach { key ->
                val k = n { key in it.whenKeys }
                if (k > 0 || key in Sieve.warm) IconChoice(Sieve.wearIcon(st, key), Sieve.wearName(key) + " · " + k, key in Sieve.warm) { Sieve.warm = Sieve.warm.toggle(key) }
            }
        }
        Heading(Art.icon2[13], L("Где лежит", "Where it is kept"))
        FlowRow2 {
            (Place.entries.map { it.name } + st.mine('p').map { "~" + it.name }).forEach { key ->
                val k = n { it.where == key }
                if (k > 0 || key in Sieve.places) IconChoice(Sieve.placeIcon(st, key), Sieve.placeName(st, key) + " · " + k, key in Sieve.places) { Sieve.places = Sieve.places.toggle(key) }
            }
        }
        val sizes = (st.sizes + Sieve.sizes).distinct()
        if (sizes.isNotEmpty()) {
            Heading(Art.icon[14], L("Размер", "Size"))
            FlowRow2 { sizes.forEach { z -> Woven(z + " · " + n { it.size == z }, z in Sieve.sizes) { Sieve.sizes = Sieve.sizes.toggle(z) } } }
        }
        val tags = (st.tags + Sieve.tags).distinct()
        if (tags.isNotEmpty()) {
            Heading(Art.icon[11], L("Метки", "Tags"))
            FlowRow2 { tags.forEach { t -> Woven(t + " · " + n { t in it.tags }, t in Sieve.tags) { Sieve.tags = Sieve.tags.toggle(t) } } }
        }
    }
}

private fun <T> Set<T>.toggle(x: T) = if (x in this) this - x else this + x
