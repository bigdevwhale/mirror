package app.mirror.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import app.mirror.data.Day
import app.mirror.data.Portrait
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.data.Status
import app.mirror.domain.Cat
import app.mirror.domain.Frames
import app.mirror.domain.GEMS
import app.mirror.domain.L
import app.mirror.domain.Mood
import app.mirror.domain.Now
import app.mirror.domain.Voice
import app.mirror.domain.date
import app.mirror.domain.fits
import app.mirror.domain.hangPortrait
import app.mirror.domain.unshow
import app.mirror.domain.need
import app.mirror.domain.plural
import app.mirror.domain.weekStart
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

/* ================= Летопись: a month cross-stitched on linen ================= */

/** calendar or totals; totals for a month or a year */
var stats by mutableStateOf(false)
var year by mutableStateOf(false)

@Composable
fun ChronicleScreen(app: App) {
    val s = app.s
    var ym by remember { mutableStateOf(Now.date.withDayOfMonth(1)) }
    val step: (Long) -> LocalDate = { k -> if (stats && year) ym.plusYears(k) else ym.plusMonths(k) }
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(Art.gallery), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 104.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(L("вышито по дням", "stitched day by day"), style = body(14.sp, C.cream, italic = true))
                    Text(L("Летопись", "Diary"), style = display(34.sp, C.cream))
                }
                Kraft(L("год назад", "a year ago"), small = true) { app.go(Screen.HOME); memory(app, false) }
            }
            Gap(8.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Woven(L("календарь", "calendar"), !stats, icon = Art.icon[4]) { stats = false }
                Woven(L("итоги", "totals"), stats, icon = Art.icon[14]) { stats = true }
            }
            Gap(10.dp)
            // the embroidery hoop: linen in a wooden frame
            Column(
                Modifier.fillMaxWidth().weight(1f, false).shadow(14.dp, RectangleShape).background(Color(0xFF6E3A24)).padding(7.dp).background(C.brass).padding(2.dp)
                    .background(C.linen).drawBehind {
                        var x = 0f; while (x < size.width) { drawLine(Color(0x12785A3C), Offset(x, 0f), Offset(x, size.height), 1f); x += 4f }
                        var y = 0f; while (y < size.height) { drawLine(Color(0x12785A3C), Offset(0f, y), Offset(size.width, y), 1f); y += 4f }
                    }.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("‹", style = display(30.sp, C.lacquer), modifier = Modifier.tap { ym = step(-1) }.padding(horizontal = 10.dp))
                    Text(if (stats && year) "${ym.year}" else Voice.month(ym.monthValue) + " " + ym.year, style = display(27.sp), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    val can = step(1).withDayOfMonth(1) <= Now.date
                    Text("›", style = display(30.sp, if (can) C.lacquer else C.ink2.copy(alpha = .3f)), modifier = Modifier.tap { if (can) ym = step(1).let { if (it > Now.date) Now.date.withDayOfMonth(1) else it } }.padding(horizontal = 10.dp))
                }
                if (stats) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    Woven(L("за месяц", "month"), !year) { year = false }
                    Woven(L("за год", "year"), year) { year = true }
                }
                if (stats) { Totals(app, if (year) LocalDate.of(ym.year, 1, 1) else ym, if (year) LocalDate.of(ym.year, 12, 31) else ym.withDayOfMonth(ym.lengthOfMonth()), year); return@Column }
                Gap(6.dp)
                Row(Modifier.fillMaxWidth()) {
                    (if (Lang2.ru) listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс") else listOf("mo", "tu", "we", "th", "fr", "sa", "su")).forEach {
                        Text(it.uppercase(), style = mono(9.sp, C.ink2, 1.sp), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                Gap(4.dp)
                val first = ym.dayOfWeek.value - 1
                val n = ym.lengthOfMonth()
                val cells = List(first) { null } + (1..n).map { ym.withDayOfMonth(it) }
                val used = HashMap<String, Int>(); var count = 0
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        (0 until 7).forEach { k ->
                            val d = week.getOrNull(k)
                            Box(Modifier.weight(1f).height(48.dp)) {
                                if (d != null) {
                                    val key = d.toEpochDay().toInt()
                                    val day = s.days[key]
                                    if (day != null) { count++; day.items.forEach { used[it] = (used[it] ?: 0) + 1 } }
                                    DayStitch(app, key, day, d)
                                }
                            }
                        }
                    }
                    Gap(5.dp)
                }
                Gap(6.dp)
                val fav = used.maxByOrNull { it.value }
                Text(if (count == 0) L("Ни стежка. Покажись зеркальцу – и день вышьется сам.", "Not a stitch yet. Show yourself to the mirror and the day stitches itself.")
                else L("Вышито ${plural(count, "день", "дня", "дней")}, в ход пошло ${plural(used.size, "вещь", "вещи", "вещей")}. ", "${plural(count, "day", "days", "days")} stitched, ${used.size} things worn. ") +
                    (fav?.let { s.item(it.key)?.let { i -> L("Чаще всего – ${i.title.lowercase()}.", "Most often: ${i.title.lowercase()}.") } } ?: ""),
                    style = body(15.sp, C.ink, italic = true))
            }
        }
    }
}

@Composable
private fun DayStitch(app: App, key: Int, day: Day?, d: LocalDate) {
    val s = app.s
    val future = key > Now.day
    val portrait = s.portraits.any { it.day == key }
    val me = s.selfies[key]
    Box(Modifier.fillMaxSize().then(if (day != null || me != null) Modifier.tap { app.open(Sheet.DayLook(key)) } else Modifier)
        .then(if (key == Now.day) Modifier.border(1.5.dp, C.lacquer) else Modifier)) {
        if (me != null) FilePic(me, Modifier.fillMaxSize().padding(2.dp))
        else if (day != null) {
            val its = day.items.mapNotNull { s.item(it) }
            val main = its.firstOrNull { it.cat == Cat.DRESS } ?: its.firstOrNull { it.cat == Cat.TOP } ?: its.firstOrNull()
            val sec = its.firstOrNull { it.cat == Cat.OUTER } ?: its.firstOrNull { it.cat == Cat.BOTTOM } ?: main
            val c1 = Color(main?.col ?: 0xFF999999); val c2 = Color(sec?.col ?: 0xFF999999)
            Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                drawRect(c1.copy(alpha = .14f))
                val cw = size.width / 2; val ch = size.height / 2; val st = 2.6.dp.toPx()
                for (i in 0..1) for (j in 0..1) {
                    val o = Offset(i * cw, j * ch); val p = 3.dp.toPx()
                    drawLine(c1, Offset(o.x + p, o.y + p), Offset(o.x + cw - p, o.y + ch - p), st, StrokeCap.Round)
                    drawLine(c2, Offset(o.x + cw - p, o.y + p), Offset(o.x + p, o.y + ch - p), st, StrokeCap.Round)
                }
            }
        } else if (!future) Canvas(Modifier.fillMaxSize()) {
            var x = 4f; while (x < size.width) { var y = 4f; while (y < size.height) { drawCircle(Color(0x40785A3C), 1.3f, Offset(x, y)); y += 7f }; x += 7f }
        }
        Text("${d.dayOfMonth}", style = mono(9.sp, if (day != null || me != null) Color.White else C.ink2.copy(alpha = if (future) .35f else .8f), 0.sp, FontWeight.Medium),
            modifier = Modifier.padding(start = 3.dp, top = 1.dp).then(if (day != null || me != null) Modifier.background(Color(0x66000000)).padding(horizontal = 2.dp) else Modifier))
        if (portrait) Image(painterResource(Art.gem[10]), null, Modifier.align(Alignment.TopEnd).size(13.dp))
    }
}

@Composable
fun DaySheet(app: App, key: Int) {
    val s = app.s
    val d = s.days[key]
    val me = s.selfies[key]
    if (d == null && me == null) return
    var photo by remember { mutableStateOf(me != null) }
    val onPhoto = me != null && (photo || d == null)
    /** asking whether to take the photo or the look away; the question stands in place of the other buttons */
    var sure by remember(onPhoto) { mutableStateOf(false) }
    PaperSheet {
        Text(Voice.fmt(key), style = display(30.sp))
        Text(Voice.weekday(key) + (d?.let { ", " + Voice.tStr(it.t) + ", " + Voice.sky(it.sky) + (it.note?.let { n -> " · $n" } ?: "") } ?: ""), style = body(14.sp, C.ink2, italic = true))
        if (me != null && d != null) {
            Gap(6.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Woven(L("фото", "photo"), photo, icon = Art.icon[1]) { photo = true }
                Woven(L("что было надето", "what I wore"), !photo, icon = Art.icon[0]) { photo = false }
            }
        }
        Gap(10.dp)
        Box(Modifier.fillMaxWidth().height(if (photo && me != null) 330.dp else 250.dp).padding(horizontal = 30.dp).clip(Oval).background(Brush.radialGradient(listOf(Color(0xFFF6EFE0), Color(0xFFE3D5B8)))).border(4.dp, C.brass, Oval)) {
            if (photo && me != null) FilePic(me, Modifier.fillMaxSize())
            else if (d != null) LookView(s, d.items, Modifier.fillMaxSize().padding(horizontal = 34.dp, vertical = 26.dp))
        }
        Gap(10.dp)
        if (d != null) Text(Voice.list(s, d.items), style = voice(17.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        else Text(L("Что было надето – не отмечено.", "What you wore isn't marked."), style = voice(17.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Gap(14.dp)
        if (!sure) Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            if (d != null) Lacquer(L("надеть так же", "wear the same"), Modifier.fillMaxWidth(), small = true) { app.close(); app.pick(d.items.filter { s.item(it)?.status == Status.IN }) }
            else if (key == Now.day) Lacquer(L("отметить, что на мне", "mark what I wear"), Modifier.fillMaxWidth(), small = true) { app.close(); app.pick() }
            Gap(8.dp)
            Kraft(if (me == null) L("добавить фото", "add a photo") else L("сменить фото", "change the photo"), small = true) { app.replace(Sheet.Selfie(key)) }
        }
        // the portrait of this week can still be swapped
        if (!sure && weekStart(key) == weekStart(Now.day) && s.portraits.any { it.day == key }) {
            Gap(12.dp)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Stitched(L("выбрать другой образ недели", "pick another look of the week")) { app.replace(Sheet.Portrait) } }
        }
        // what is on the screen can be taken out of the diary: the photo, or the look
        Gap(10.dp)
        if (!sure) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Stitched(if (onPhoto) L("убрать фото", "remove the photo") else L("убрать образ из летописи", "remove the look from the diary"), color = C.ink2) { sure = true }
        } else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (onPhoto) L("Фото удалится насовсем.", "The photo will be gone for good.")
                else L("День исчезнет из летописи, а вещи останутся в шкафу.", "The day leaves the diary; the things stay in the wardrobe.") +
                    if (s.portraits.any { it.day == key }) L(" Портрет этого дня тоже снимется.", " The portrait of that day comes down too.") else "",
                style = body(14.sp, C.ink2), textAlign = TextAlign.Center)
            Gap(6.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Stitched(L("оставить", "keep")) { sure = false }
                Kraft(L("убрать", "remove"), small = true) {
                    if (onPhoto) { app.update { it.copy(selfies = it.selfies - key) }; me?.let { app.store.photo(it).delete() } } else app.update { it.unshow(key) }
                    if (app.s.days[key] == null && app.s.selfies[key] == null) app.close()
                    app.toast(if (onPhoto) L("Фото убрано", "Photo removed") else L("Образ убран из летописи", "The look is out of the diary"))
                }
            }
        }
    }
}

/** A photo of yourself for the diary: shot now, or taken from the gallery. */
@Composable
fun SelfieSheet(app: App, day: Int) {
    PaperSheet {
        Text(if (day == Now.day) L("Фото дня", "Photo of the day") else L("Фото за ", "Photo for ") + Voice.fmt(day), style = display(30.sp))
        Gap(6.dp)
        Text(L("Встань перед зеркалом или возьми готовый снимок. Он ляжет в летопись.", "Stand before a mirror, or take a picture you already have. It goes into the diary."), style = body(15.sp, C.ink2))
        Gap(18.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (day == Now.day) Lacquer(L("камера", "camera")) { app.close(); app.selfie(day, false) }
            Kraft(L("из галереи", "from gallery")) { app.close(); app.selfie(day, true) }
        }
    }
}

/* ================= Галерея: portraits of the week and the frame with its gems ================= */

@Composable
fun GalleryScreen(app: App) {
    val s = app.s
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(Art.gallery), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Column(Modifier.statusBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (galleryTab == 0) L("кто на свете всех милее", "who is the fairest of all") else L("рама растёт от блеска", "the frame grows with shine"), style = body(14.sp, C.cream, italic = true))
                    Text(L("Галерея", "Gallery"), style = display(34.sp, C.cream))
                }
                Woven(L("портреты", "portraits"), galleryTab == 0) { galleryTab = 0 }
                HGap(6.dp)
                Woven(L("рама", "frame"), galleryTab == 1) { galleryTab = 1 }
            }
        }
        if (galleryTab == 0) Portraits(app) else Rama(app)
    }
}

@Composable
private fun Portraits(app: App) {
    val s = app.s
    val ws = weekStart(Now.day)
    val mine = s.portraits.any { weekStart(it.day) == ws }
    val cells: List<Portrait?> = (if (mine) emptyList<Portrait?>() else listOf(null)) + s.portraits.takeLast(if (mine) 6 else 5).reversed()
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = 86.dp, bottom = 96.dp, start = 14.dp, end = 14.dp), verticalArrangement = Arrangement.SpaceEvenly) {
        cells.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                row.forEach { p -> PortraitFrame(app, p) }
                if (row.size == 1) Box(Modifier.width(150.dp))
            }
        }
    }
}

@Composable
private fun PortraitFrame(app: App, p: Portrait?) {
    val k = p?.frame ?: 0
    val pic = painterResource(Art.portrait[k])
    val hole = Art.portraitHole[k]
    Box(Modifier.width(140.dp).tap { if (p == null) app.open(Sheet.Portrait) else app.open(Sheet.DayLook(p.day)) }, contentAlignment = Alignment.BottomCenter) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(pic.intrinsicSize.width / pic.intrinsicSize.height)) {
            val w = maxWidth; val h = maxHeight
            val shape = if (k == 0 || k == 2) Oval else if (k == 4) androidx.compose.foundation.shape.RoundedCornerShape(topStartPercent = 50, topEndPercent = 50) else RectangleShape
            Box(Modifier.offset(w * hole.x, h * hole.y).size(w * hole.w, h * hole.h).clip(shape)
                .background(if (p == null) Color(0x55000000) else Color(0xFFE6DAC2)), contentAlignment = Alignment.Center) {
                if (p != null) LookView(app.s, p.items, Modifier.fillMaxSize().padding(6.dp))
                else Text("+", style = display(48.sp, C.cream.copy(alpha = .85f)))
            }
            Image(pic, null, Modifier.fillMaxSize())
        }
        val label = if (p == null) L("выбрать образ недели", "pick this week's look") else {
            val a = weekStart(p.day); val b = a + 6
            "${date(a).dayOfMonth}–${date(b).dayOfMonth} " + Voice.month(date(b).monthValue).take(3).lowercase()
        }
        Text(label, style = body(13.sp, C.kraftInk), modifier = Modifier.offset(y = 14.dp).shadow(3.dp, RectangleShape)
            .background(Brush.verticalGradient(listOf(C.brassLight, C.brass))).padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
fun PortraitSheet(app: App) {
    val s = app.s
    val ws = weekStart(Now.day)
    val keys = (0 until 7).map { ws + it }.filter { it <= Now.day && s.days.containsKey(it) }
    val hung = s.portraits.firstOrNull { weekStart(it.day) == ws }
    var sel by remember { mutableIntStateOf(hung?.day?.takeIf { it in keys } ?: keys.lastOrNull() ?: -1) }
    PaperSheet {
        Text(L("Кто на свете всех милее?", "Who is the fairest of all?"), style = display(28.sp))
        Text(if (hung == null) L("Выбери образ недели – зеркальце повесит портрет.", "Pick the look of the week – the mirror hangs the portrait.")
            else L("До конца недели портрет можно сменить.", "You can swap the portrait until the week ends."), style = body(14.sp, C.ink2, italic = true))
        Gap(10.dp)
        if (keys.isEmpty()) Text(L("На этой неделе зеркальцу ещё нечего вспомнить.", "The mirror has nothing to remember this week yet."), style = voice(18.sp))
        else {
            // opens at the chosen day, not at Monday
            val at = with(androidx.compose.ui.platform.LocalDensity.current) { (keys.indexOf(sel).coerceAtLeast(0) * 118).dp.roundToPx() }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(at)), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.forEach { k ->
                    Column(Modifier.width(110.dp).then(if (k == sel) Modifier.dashedBorder(C.thread) else Modifier).tap { sel = k }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        LookView(s, s.days[k]!!.items, Modifier.size(96.dp, 120.dp))
                        Text(Voice.weekday(k).uppercase(), style = mono(8.5.sp, C.ink2, .8.sp))
                    }
                }
            }
            Gap(14.dp)
            Lacquer(if (hung == null) L("повесить портрет", "hang the portrait") else L("сменить портрет", "swap the portrait"), Modifier.fillMaxWidth()) {
                app.update { it.hangPortrait(sel) }
                app.close()
                app.toast(if (hung == null) L("Всех милее – ты. +15 блеска", "The fairest is you. +15 shine") else L("Портрет сменён", "Portrait swapped")); app.checkGems()
            }
        }
    }
}

@Composable
fun Modifier.horizontalScroll2() = this.horizontalScroll(androidx.compose.foundation.rememberScrollState())

@Composable
private fun Rama(app: App) {
    val s = app.s
    val lv = Frames.level(s.shine)
    LaunchedEffect(Unit) { if (s.newGem != null) app.update { it.copy(newGem = null) } }
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().padding(top = 130.dp)) {
        val W = maxWidth
        val mw = W * .56f
        val cx = W / 2; val cy = mw * 1.31f / 2 + 40.dp
        Box(Modifier.align(Alignment.TopCenter).offset(y = 40.dp).width(mw)) { MirrorView(lv, Mood.ADMIRE, s, emptyList(), false, Modifier.fillMaxWidth()) }
        GEMS.indices.forEach { k ->
            val a = -Math.PI / 2 + (k + .5) * (Math.PI * 2 / 16)
            val x = cx + W * .41f * cos(a).toFloat(); val y = cy + mw * .86f * sin(a).toFloat()
            val got = s.gems.containsKey(k)
            Box(Modifier.offset(x - 22.dp, y - 22.dp).size(44.dp).then(if (!got) Modifier.clip(CircleShape).background(Color(0x40000000)).border(1.5.dp, C.brass.copy(alpha = .5f), CircleShape) else Modifier)
                .tap {
                    val g = GEMS[k]; val v = minOf(g.value(app.f), g.goal)
                    app.toast(if (got) "${g.stone} · ${g.title}\n${g.how}" else L("Пустое гнездо · ", "Empty socket · ") + g.title + "\n" + g.how + L("\nсейчас: $v из ${g.goal}", "\nnow: $v of ${g.goal}"))
                }, contentAlignment = Alignment.Center) {
                if (got) Image(painterResource(Art.gem[k]), null, Modifier.size(38.dp))
            }
        }
        val next = Frames.at.getOrNull(lv + 1)
        Column(Modifier.align(Alignment.TopCenter).offset(y = cy + mw * .86f + 36.dp).shadow(6.dp, RectangleShape).background(Brush.verticalGradient(listOf(C.brassLight, C.brass, C.brassDark)))
            .padding(horizontal = 18.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Frames.name(lv), style = display(22.sp, C.kraftInk))
            Text(("${s.shine} " + L("блеска", "shine") + (next?.let { L(" · до новой рамы ${it - s.shine}", " · ${it - s.shine} to the next frame") } ?: "")).uppercase(), style = mono(9.sp, C.kraftInk, .8.sp))
            Text(L("камней: ${s.gems.size} из 16", "gems: ${s.gems.size} of 16").uppercase(), style = mono(9.sp, C.kraftInk, .8.sp))
        }
    }
}

/* ================= Чемодан ================= */

private val CLIMS = listOf(Triple("мороз", "frost", -12), Triple("прохладно", "cool", 6), Triple("тепло", "warm", 18), Triple("жара", "hot", 28))

@Composable
fun TrunkScreen(app: App) {
    val s = app.s; val f = app.f
    var days by remember { mutableIntStateOf(4) }
    var clim by remember { mutableIntStateOf(when { Now.need >= 4 -> 0; Now.need >= 2 -> 1; Now.need == 1 -> 2; else -> 3 }) }
    var packed by remember { mutableStateOf(setOf<String>()) }
    val auto = remember(days, clim, s.items.size) {
        val n = need(CLIMS[clim].third)
        val pool = s.items.filter { it.status == Status.IN && fits(it, n) && !it.occ }
        fun take(c: Cat, k: Int) = pool.filter { it.cat == c }.sortedByDescending { f.wearsOf(it.id).size }.take(k)
        (if (n >= 2) take(Cat.OUTER, 1) else emptyList()) + take(Cat.TOP, minOf(5, (days + 1) * 2 / 3)) + take(Cat.BOTTOM, minOf(3, (days + 2) / 3)) +
            take(Cat.DRESS, if (n <= 2) 1 else 0) + take(Cat.SHOES, if (days > 3) 2 else 1) + take(Cat.ACC, if (n >= 4) 3 else 2)
    }
    androidx.compose.runtime.SideEffect { trunkAuto = auto.map { it.id }.toSet() }
    // the mirror's suggestion, minus what you took out, plus what you added yourself
    val pack = auto.filter { it.id !in app.trunkOut } + app.trunkAdd.mapNotNull { s.item(it) }.filter { a -> auto.none { it.id == a.id } || a.id in app.trunkOut }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val H = maxHeight
        Image(painterResource(Art.trunk), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.Center)
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(L("Чемодан в дорогу", "Packing the trunk"), style = display(28.sp, C.kraftInk))
            Gap(4.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("−", style = display(26.sp, C.lacquer), modifier = Modifier.tap { if (days > 1) { days--; packed = emptySet() } }.padding(horizontal = 12.dp))
                Text(plural(days, "день", "дня", "дней", "day", "days").uppercase(), style = mono(12.sp, C.kraftInk, 1.5.sp))
                Text("+", style = display(26.sp, C.lacquer), modifier = Modifier.tap { if (days < 21) { days++; packed = emptySet() } }.padding(horizontal = 12.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { CLIMS.forEachIndexed { k, c -> Woven(L(c.first, c.second), clim == k) { clim = k; packed = emptySet() } } }
            Gap(4.dp)
            Text(L("нажми вещь – под ремень · × – выложить · + – своя вещь", "tap – strap it · × – take out · + – your own"),
                style = body(13.sp, C.ink, italic = true), maxLines = 1,
                modifier = Modifier.background(C.paper.copy(alpha = .82f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        FlowRow2Center(Modifier.offset(y = H * .27f).padding(horizontal = 40.dp)) {
            pack.forEach { it ->
                val on = it.id in packed
                Box(Modifier.size(74.dp, 92.dp).rotate(if (on) -4f else 0f).tap { packed = if (on) packed - it.id else packed + it.id }) {
                    ThingPic(it, Modifier.fillMaxSize().padding(4.dp))
                    if (on) Box(Modifier.fillMaxWidth().height(10.dp).align(Alignment.Center).shadow(2.dp, RectangleShape).background(Brush.verticalGradient(listOf(Color(0xFF8A5A34), Color(0xFF6B4022)))))
                    Text("×", style = display(17.sp, C.lacquer), modifier = Modifier.align(Alignment.TopEnd).size(24.dp).clip(CircleShape).background(C.paper.copy(alpha = .85f))
                        .tap { packed = packed - it.id; if (it.id in app.trunkAdd) app.trunkAdd -= it.id else app.trunkOut += it.id }, textAlign = TextAlign.Center)
                }
            }
            // your own thing: opens the whole wardrobe with its own little filters
            Column(Modifier.size(74.dp, 92.dp).painted(kit(Art.kCard), .085f, .3f, .085f, .3f, byHeight = false, scale = .5f).tap { app.open(Sheet.TrunkAdd) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("+", style = display(30.sp, C.lacquer))
                Text(L("вещь", "thing"), style = body(15.sp, C.ink))
            }
        }
        if (pack.isEmpty()) Text(L("Нечего укладывать: в шкафу нет вещей под такую погоду.", "Nothing to pack: no things for that weather."), style = voice(18.sp), textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(40.dp))
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 104.dp)) {
            val all = pack.isNotEmpty() && packed.size == pack.size
            Lacquer(if (all) L("закрыть чемодан", "close the trunk") else L("уложено ${packed.size} из ${pack.size}", "packed ${packed.size} of ${pack.size}")) {
                if (!all) app.toast(L("Нажимай на вещи, чтобы перехватить их ремнём", "Tap the things to strap them in"))
                else { app.update { it.copy(packs = it.packs + 1, shine = it.shine + 10) }; app.toast(L("Чемодан закрыт. Счастливого пути! +10 блеска", "The trunk is closed. Bon voyage! +10 shine")); packed = emptySet(); app.trunkAdd = emptySet(); app.trunkOut = emptySet(); app.checkGems() }
            }
        }
    }
}

@Composable
fun FlowRow2Center(modifier: Modifier, content: @Composable () -> Unit) {
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
}


/* ---------------- итоги: the period in numbers, stitched onto the same linen ---------------- */

@Composable
private fun Totals(app: App, from: LocalDate, to0: LocalDate, year: Boolean) {
    val s = app.s; val f = app.f
    val a = from.toEpochDay().toInt(); val b = minOf(to0.toEpochDay().toInt(), Now.day)
    val days = s.days.filterKeys { it in a..b }
    val worn = HashMap<String, Int>(); days.values.forEach { d -> d.items.forEach { worn[it] = (worn[it] ?: 0) + 1 } }
    val live = f.live
    val inUse = live.count { it.id in worn }
    var best = 0; var run = 0
    for (d in a..b) { if (s.days.containsKey(d)) { run++; best = maxOf(best, run) } else run = 0 }
    val photos = s.selfies.keys.count { it in a..b }
    val she = s.sex == 'f'
    Column(Modifier.fillMaxWidth()) {
        if (days.isEmpty()) {
            Gap(30.dp)
            Text(L("За это время ни одного стежка – итоги появятся, когда покажешься зеркальцу.", "Not a stitch in this time – totals appear once you show yourself to the mirror."),
                style = voice(19.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Gap(30.dp)
            return
        }
        // three big numbers, divided by running stitches
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Big(days.size.toString(), L(plural2(days.size, "день вышит", "дня вышито", "дней вышито"), "days stitched"), Modifier.weight(1f))
            StitchV()
            Big("$inUse", L("из ${live.size} вещей в деле", "of ${live.size} things worn"), Modifier.weight(1f))
            StitchV()
            Big("$best", L("подряд – лучшая серия", "in a row – best run"), Modifier.weight(1f))
        }
        Gap(8.dp)
        // the wardrobe in use as a thread: sewn part and the part still waiting
        val share = if (live.isEmpty()) 0f else inUse.toFloat() / live.size
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val y = size.height / 2
            drawLine(C.ink2.copy(alpha = .3f), Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            drawLine(C.lacquer, Offset(0f, y), Offset(size.width * share, y), 4.dp.toPx(), StrokeCap.Round)
        }
        Text(L("${(share * 100).toInt()}% гардероба надето хоть раз", "${(share * 100).toInt()}% of the wardrobe worn at least once") + if (photos > 0) L(" · фото дня: $photos", " · day photos: $photos") else "",
            style = body(13.sp, C.ink2, italic = true))
        Gap(10.dp)
        Heading(Art.icon[6], if (she) L("Любимое", "Favourites") else L("Любимое", "Favourites"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            worn.entries.sortedByDescending { it.value }.take(5).forEach { (id, n) ->
                val it = s.item(id) ?: return@forEach
                Column(Modifier.tap { app.open(Sheet.Thing(id)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    ThingPic(it, Modifier.size(46.dp))
                    Text("×$n", style = display(15.sp, C.lacquer))
                }
            }
        }
        Gap(6.dp)
        Heading(Art.icon[0], L("Что носилось", "What was worn"))
        val byCat = Cat.entries.map { c -> c to days.values.sumOf { d -> d.items.count { s.item(it)?.cat == c } } }
        val top = maxOf(1, byCat.maxOf { it.second })
        Row(Modifier.fillMaxWidth().height(70.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            byCat.forEach { (c, n) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$n", style = display(14.sp))
                    // a column of cross-stitches, one per share of wears
                    if (n > 0) Canvas(Modifier.size(18.dp, (6 + 26f * n / top).dp)) {
                        val st = 1.6.dp.toPx(); val k = 5.dp.toPx(); var y = size.height - k
                        while (y > -1) { drawLine(C.thread, Offset(size.width / 2 - k / 2, y), Offset(size.width / 2 + k / 2, y + k), st, StrokeCap.Round); drawLine(C.thread, Offset(size.width / 2 + k / 2, y), Offset(size.width / 2 - k / 2, y + k), st, StrokeCap.Round); y -= k + 1.dp.toPx() }
                    }
                    Image(painterResource(Art.icon2[c.ordinal]), null, Modifier.size(26.dp))
                }
            }
        }
        Gap(6.dp)
        // colours as skeins of thread, bigger when worn more
        val cols = HashMap<Long, Int>(); days.values.forEach { d -> d.items.forEach { id -> s.item(id)?.let { cols[it.col] = (cols[it.col] ?: 0) + 1 } } }
        val tc = cols.entries.sortedByDescending { it.value }.take(9); val cm = maxOf(1, tc.firstOrNull()?.value ?: 1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Text(L("цвета:", "colours:"), style = body(13.sp, C.ink2, italic = true))
            tc.forEach { (c, n) -> Box(Modifier.size((12 + 14f * n / cm).dp).clip(CircleShape).background(Color(c)).border(1.dp, C.ink.copy(alpha = .3f), CircleShape)) }
        }
        Gap(8.dp)
        val idle = live.count { it.id !in worn }
        val cheap = live.mapNotNull { i -> f.costPerWear(i)?.let { i to it } }.minByOrNull { it.second }
        if (idle > 0) Text(L("Ни разу за ${if (year) "год" else "месяц"}: ${plural(idle, "вещь", "вещи", "вещей")} →", "Not once this ${if (year) "year" else "month"}: $idle things →"),
            style = body(15.sp, C.lacquer, italic = true), modifier = Modifier.tap { Sieve.clear(); Sieve.quick = Quick.FORGOT; app.go(Screen.WARDROBE) })
        val cold = days.entries.minByOrNull { it.value.t }
        val outer = cold?.value?.items?.mapNotNull { s.item(it) }?.let { l -> l.firstOrNull { it.cat == Cat.OUTER } ?: l.firstOrNull() }
        if (cold != null && outer != null) Text(L("Самый холодный день – ${Voice.fmt(cold.key)}, ${Voice.tStr(cold.value.t)}: спасал${if (outer.g == 'f') "а" else if (outer.g == 'p') "и" else if (outer.g == 'n') "о" else ""} ${outer.title.lowercase()}",
            "Coldest day – ${Voice.fmt(cold.key)}, ${Voice.tStr(cold.value.t)}: saved by the ${outer.title.lowercase()}"), style = body(15.sp, C.ink, italic = true),
            modifier = Modifier.tap { app.open(Sheet.DayLook(cold.key)) })
        if (cheap != null) Text(L("Выгоднее всего – ${cheap.first.title.lowercase()}: ${cheap.second} ₽ за выход", "Best value: ${cheap.first.title.lowercase()}, ${cheap.second} ₽ per wear"), style = body(15.sp, C.ink, italic = true))
    }
}

private fun plural2(n: Int, one: String, few: String, many: String): String {
    val m10 = n % 10; val m100 = n % 100
    return if (m10 == 1 && m100 != 11) one else if (m10 in 2..4 && m100 !in 12..14) few else many
}

@Composable
private fun Big(n: String, cap: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(n, style = display(30.sp, C.lacquer))
        Text(cap, style = body(12.sp, C.ink2, italic = true), textAlign = TextAlign.Center)
    }
}

@Composable
private fun StitchV() = Canvas(Modifier.width(2.dp).height(54.dp)) {
    drawLine(C.thread.copy(alpha = .6f), Offset(1f, 0f), Offset(1f, size.height), 1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 5f)))
}


/** what the mirror packed by itself, so the «+ вещь» sheet can show it as already in */
var trunkAuto by mutableStateOf(setOf<String>())

/** «+ вещь» in the trunk: the whole wardrobe, narrowed by kind or by name. */
@Composable
fun TrunkAddSheet(app: App) {
    val s = app.s
    var cat by remember { mutableStateOf<Cat?>(null) }
    var q by remember { mutableStateOf("") }
    val its = s.items.filter { it.status == Status.IN && (cat == null || it.cat == cat) && (q.isBlank() || it.title.contains(q.trim(), true)) }
    PaperSheet(maxHeight = 780.dp, footer = {
        val n = (trunkAuto - app.trunkOut + app.trunkAdd).size
        Lacquer(L("готово · в чемодане $n", "done · $n in the trunk"), Modifier.fillMaxWidth()) { app.close() }
    }) {
        Text(L("Положить в чемодан", "Put in the trunk"), style = display(28.sp))
        Text(L("Отмеченное булавкой уже в чемодане – нажми, чтобы выложить.", "Pinned things are already packed – tap to take out."), style = body(14.sp, C.ink2, italic = true))
        Field(q, L("Найти по названию", "Find by name")) { q = it }
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Woven(L("всё", "all"), cat == null, icon = Art.icon[3]) { cat = null }
            Cat.entries.forEach { c -> Woven(c.label, cat == c, icon = Art.icon2[c.ordinal]) { cat = c } }
        }
        Gap(8.dp)
        FlowRow2 {
            its.forEach { it ->
                val on = it.id in app.trunkAdd || (it.id in trunkAuto && it.id !in app.trunkOut)
                Box(Modifier.size(76.dp, 88.dp).then(if (on) Modifier.background(C.lacquer.copy(alpha = .12f)).border(2.dp, C.lacquer) else Modifier)
                    .tap {
                        if (on) { app.trunkAdd -= it.id; if (it.id in trunkAuto) app.trunkOut += it.id }
                        else { app.trunkAdd += it.id; app.trunkOut -= it.id }
                    }) {
                    ThingPic(it, Modifier.fillMaxSize().padding(5.dp))
                    if (on) Image(kit(Art.kPin), null, Modifier.align(Alignment.TopEnd).size(26.dp))
                }
            }
        }
        if (its.isEmpty()) Text(L("Ничего не нашлось.", "Nothing found."), style = voice(18.sp))
    }
}
