package app.mirror.ui

import app.mirror.data.Item
import app.mirror.data.Status
import app.mirror.domain.Line
import app.mirror.domain.Season
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.domain.Cat
import app.mirror.domain.Facts
import app.mirror.domain.Frames
import app.mirror.domain.L
import app.mirror.domain.Mood
import app.mirror.domain.Now
import app.mirror.domain.Voice
import app.mirror.domain.compose
import app.mirror.domain.fits
import app.mirror.domain.wishOf
import app.mirror.domain.plural
import app.mirror.domain.icon
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalDensity
import kotlin.random.Random

@Composable
fun HomeScreen(app: App) {
    val s = app.s
    val night = Voice.hour().let { it >= 22 || it < 6 }
    val picking = app.mode == Mode.PICK
    LaunchedEffect(Unit) { if (app.mode == Mode.IDLE && app.line.text.isEmpty()) app.idle() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val H = maxHeight; val W = maxWidth
        Image(painterResource(if (night) Art.night else Art.room), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        if (!picking) TopBar(app, Modifier.statusBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp))

        val mw by animateDpAsState(if (picking) W * .5f else W * .66f, tween(450), label = "mw")
        val my by animateDpAsState(if (picking) H * .055f else H * .105f, tween(450), label = "my")
        val level = Frames.level(s.shine)
        // the speech card is tucked under the frame, so it is drawn first
        val cardY = my + mw * 1.31f - 18.dp
        SpeechCard(app, Modifier.align(Alignment.TopCenter).offset(y = cardY).padding(horizontal = 30.dp))
        Box(Modifier.align(Alignment.TopCenter).offset(y = my).width(mw).tap { if (app.mode == Mode.IDLE) app.idle(step = true) }) {
            MirrorView(level, app.line.mood, s, app.look, app.memoryGlass, Modifier.fillMaxWidth())
        }

        if (!picking) Dresser(app, Modifier.align(Alignment.TopCenter).offset(y = H * .655f).fillMaxWidth().padding(horizontal = 14.dp))
        AnimatedVisibility(picking, Modifier.align(Alignment.BottomCenter), enter = slideInVertically(tween(400)) { it }, exit = slideOutVertically(tween(300)) { it }) {
            // typing a name: the panel stands on the keyboard and gives up some height
            val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            Picker(app, Modifier.imePadding().height(if (typing) H * .4f else H * .47f))
        }
    }
}

@Composable
private fun TopBar(app: App, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(Voice.weekday(Now.day) + ", " + Voice.fmt(Now.day), style = body(14.sp, C.cream, italic = true))
            Text(app.s.name.ifEmpty { L("Свет мой", "My light") }, style = display(32.sp, C.cream))
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // shine: a little gem on a brass plate
                Row(Modifier.height(34.dp).painted(kit(Art.kCard), .085f, .3f, .085f, .3f, scale = .55f).tap { app.go(Screen.GALLERY); galleryTab = 1 }
                    .padding(start = 12.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(Art.gem[6]), null, Modifier.size(20.dp))
                    HGap(5.dp)
                    Text("${app.s.shine}", style = display(19.sp, C.kraftInk))
                }
                HGap(6.dp)
                // a photo of yourself for the diary
                Image(painterResource(Art.icon[1]), L("сфотографироваться", "take a photo of yourself"), Modifier.size(40.dp).tap { app.open(Sheet.Selfie(Now.day)) }.padding(2.dp))
                HGap(2.dp)
                Image(painterResource(Art.icon[11]), L("настройки", "settings"), Modifier.size(38.dp).tap { app.open(Sheet.Settings) }.padding(2.dp))
            }
            Gap(6.dp)
            Text(Voice.tStr(Now.t) + " · " + Voice.sky(Now.sky), style = mono(11.sp, C.cream, 1.sp), modifier = Modifier.tap { app.askLocation() })
        }
    }
}

@Composable
private fun SpeechCard(app: App, modifier: Modifier) {
    AnimatedContent(app.line.text, modifier, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "line") { t ->
        if (t.isNotEmpty()) Card(tilt = -1.6f, modifier = Modifier.padding(top = 10.dp)) {
            Text(t, style = voice(18.sp), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun Dresser(app: App, modifier: Modifier) {
    val s = app.s; val f = app.f
    when (app.mode) {
        Mode.SUGGEST -> Row(modifier.padding(top = 26.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Kraft(L("другой", "another"), small = true) { suggest(app, true) }
            Lacquer(L("надеваю", "wear it"), small = true) { app.pick(app.look) }
            Stitched(L("назад", "back"), color = C.cream) { app.toIdle() }
        }
        Mode.MEMORY -> Row(modifier.padding(top = 26.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Kraft(L("ещё день", "another day"), small = true) { memory(app, true) }
            Lacquer(L("надеть так же", "wear the same"), small = true) { app.pick(app.look.filter { s.item(it)?.status == Status.IN }) }
            Stitched(L("назад", "back"), color = C.cream) { app.toIdle() }
        }
        else -> Row(modifier, verticalAlignment = Alignment.Top) {
            WishCard(app, Modifier.weight(1f))
            HGap(12.dp)
            val today = s.days[Now.day]
            if (today != null) Box(Modifier.weight(1f).height(132.dp).tap { app.pick(today.items) }) {
                LookView(s, today.items, Modifier.fillMaxSize().padding(bottom = 16.dp))
                Text(L("сегодня на тебе", "today you wear").uppercase(), style = mono(9.sp, C.cream, 1.5.sp), modifier = Modifier.align(Alignment.BottomCenter))
            } else Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Lacquer(L("покажись", "show me"), Modifier.fillMaxWidth()) { app.pick() }
                Kraft(L("что надеть?", "what to wear?"), Modifier.fillMaxWidth(), small = true) { suggest(app, false) }
                Stitched(L("а год назад?", "a year ago?"), color = C.cream) { memory(app, false) }
            }
        }
    }
}

@Composable
private fun WishCard(app: App, modifier: Modifier) {
    val w = wishOf(app.f); val done = app.s.wishDone == Now.day
    Box(modifier.padding(top = 6.dp)) {
        Card(tilt = 1.4f, color = Color(0xFFF6EEDC), modifier = Modifier.fillMaxWidth().tap { app.say(Voice.wishHint(w, done)) }) {
            Column {
                Caption(L("желание зеркальца", "the mirror's wish"), color = C.lacquer)
                Gap(4.dp)
                Text(w.text, style = body(15.sp, C.ink, italic = true))
                Gap(2.dp)
                Text(if (done) "" else L("+20 блеска", "+20 shine"), style = mono(10.sp, C.ink2, .5.sp))
            }
        }
        Image(painterResource(Art.icon[8]), null, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-10).dp).size(34.dp).rotate(20f))
        if (done) Stamp(L("желание", "wish"), L("исполнено", "granted"), Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 14.dp), size = 74.dp)
    }
}

/* ---------------- what to wear / a year ago ---------------- */

private var sugN = 0
fun suggest(app: App, again: Boolean) {
    val s = app.s; val f = Facts(s)
    // things in a section put away «not now» wait for their season
    val away = s.awaySections
    val pool = s.items.filter { it.status == Status.IN && it.section !in away }
    if (pool.size < 3) { app.say(Line(Mood.JEALOUS, L("Мне нечего предложить – в шкафу почти пусто. Сфотографируй свои вещи.", "I have nothing to offer – the wardrobe is nearly empty. Photograph your things."))); return }
    if (again) sugN++
    val ids = compose(Now.need, Random(Now.day * 31 + sugN), pool, s.days[Now.day - 1]?.items) { it.fav * (if (f.dust(it) > 0) 4.0 else 1.0) }
    app.mode = Mode.SUGGEST; app.memoryGlass = false; app.look = ids
    app.say(Voice.suggest(s, f, ids))
}

private var memN = 0
fun memory(app: App, more: Boolean, season: Season? = null) {
    val s = app.s; val f = Facts(s)
    if (season != null) {
        val ids = f.seasonTop()
        if (ids.isEmpty()) return
        app.mode = Mode.MEMORY; app.memoryGlass = true; app.look = ids
        app.say(Voice.season(s, season))
        if (!s.gems.containsKey(4)) { app.update { it.copy(gems = it.gems + (4 to Now.day), newGem = 4, shine = it.shine + 25) }; app.open(Sheet.GemSet(4)) }
        return
    }
    val ms = f.memories()
    if (ms.isEmpty()) { app.say(Voice.noMemory()); return }
    if (more) memN++
    val (day, d) = ms[memN % ms.size]
    app.mode = Mode.MEMORY; app.memoryGlass = true; app.look = d.items
    app.say(Voice.memory(s, day, d))
}

/* ---------------- «Покажись»: the picker ---------------- */

@Composable
private fun Picker(app: App, modifier: Modifier) {
    val s = app.s; val f = app.f
    var tab by remember { mutableStateOf(Cat.TOP) }
    /** the search by name through every kind; null while it is closed */
    var q by remember { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxWidth().painted(kit(Art.kCloth), .01f, .1f, .01f, .02f, byHeight = false).tap { }.navigationBarsPadding().padding(top = 26.dp, bottom = 10.dp)) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.Bottom) {
            Text(L("Что на тебе сегодня?", "What are you wearing?"), style = display(26.sp), modifier = Modifier.weight(1f))
            if (app.picked.isNotEmpty()) Text(plural(app.picked.size, "вещь", "вещи", "вещей", "thing", "things"), style = mono(11.sp, C.ink2, .5.sp))
            if (q == null) Image(painterResource(Art.icon2[23]), L("найти", "find"), Modifier.padding(start = 8.dp).size(36.dp).tap { q = "" })
        }
        val typed = q
        if (typed != null) SearchTape(typed, { q = it }, Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { q = null }
        else Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Cat.entries.forEach { c ->
                val n = app.picked.count { s.item(it)?.cat == c }
                Woven(c.label + if (n > 0) " · $n" else "", tab == c, icon = Art.icon2[c.icon()]) { tab = c }
            }
        }
        val its = s.items.filter { it.status != Status.GONE && if (typed.isNullOrBlank()) it.cat == tab else Sieve.hit(s, it, typed.trim()) }
            .sortedWith(compareByDescending<Item> { fits(it) }.thenBy { f.idle(it) })
        if (its.isEmpty()) Text(if (typed.isNullOrBlank()) L("Здесь пока пусто. Сфотографируй вещь в шкафу.", "Nothing here yet. Photograph a thing in the wardrobe.")
            else L("«${typed.trim()}» не нашлось.", "No «${typed.trim()}»."), style = body(15.sp, C.ink2, italic = true), modifier = Modifier.weight(1f).padding(horizontal = 22.dp, vertical = 20.dp))
        else LazyRow(Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(its, key = { it.id }) { it ->
                val sel = it.id in app.picked
                val dust = f.dust(it)
                Column(Modifier.width(96.dp).padding(vertical = 4.dp).then(if (sel) Modifier.dashedBorder(C.thread) else Modifier).tap {
                    app.picked = if (sel) app.picked - it.id else app.picked + it.id
                    app.look = app.picked.toList()
                    if (!sel && dust > 0) app.say(Voice.spotted(it))
                }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        ThingPic(it, Modifier.size(80.dp, 96.dp), dim = dust > 0)
                        if (dust > 0) DustMarks(dust, Modifier.size(80.dp, 96.dp))
                    }
                    Gap(4.dp)
                    Text(it.title, style = mono(9.sp, if (sel) C.lacquer else C.ink2, .2.sp, androidx.compose.ui.text.font.FontWeight.Normal), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Stitched(L("отмена", "cancel")) { app.toIdle() }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val w = wishOf(f)
                if (app.picked.isNotEmpty() && s.wishDone != Now.day && w.ok(f, app.picked.toList())) Text(L("желание исполнится", "the wish comes true"), style = mono(9.5.sp, C.green, .8.sp))
            }
            Lacquer(L("показаться", "show")) { app.showLook(app.picked.toList()) }
        }
    }
}

/** Cobwebs from 60 idle days, a moth from 200. */
@Composable
fun DustMarks(level: Int, modifier: Modifier) {
    Box(modifier) {
        Image(painterResource(Art.icon[9]), null, Modifier.align(Alignment.TopEnd).size(if (level >= 2) 34.dp else 24.dp).rotate(0f), alpha = .8f)
        if (level >= 3) Image(painterResource(Art.icon[15]), null, Modifier.align(Alignment.Center).size(26.dp).rotate(-14f))
    }
}

var galleryTab by mutableStateOf(0)
