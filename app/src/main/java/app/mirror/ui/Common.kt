package app.mirror.ui


import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.res.imageResource
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.data.Item
import app.mirror.data.State
import app.mirror.domain.Cat
import app.mirror.domain.Mood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/* ---------------- text ---------------- */

fun mono(size: TextUnit = 11.sp, color: Color = C.ink, spacing: TextUnit = 1.4.sp, weight: FontWeight = FontWeight.Medium) =
    TextStyle(fontFamily = Mono, fontSize = size, color = color, letterSpacing = spacing, fontWeight = weight)
fun body(size: TextUnit = 15.sp, color: Color = C.ink, italic: Boolean = false) =
    TextStyle(fontFamily = Body, fontSize = size, color = color, lineHeight = size * 1.32f, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal)
fun display(size: TextUnit = 30.sp, color: Color = C.ink) = TextStyle(fontFamily = Display, fontSize = size, color = color, lineHeight = size * 1.08f)
fun voice(size: TextUnit = 19.sp, color: Color = C.ink) = TextStyle(fontFamily = Voice, fontStyle = FontStyle.Italic, fontSize = size, color = color, lineHeight = size * 1.28f)

/** A tap without the ripple: these are objects, not Material buttons. */
fun Modifier.tap(onClick: () -> Unit) = this.clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onClick)

/* ---------------- pictures of things ---------------- */

private val cache = HashMap<String, ImageBitmap>()

/** A photo from things/. Keyed by its file: a slot that changes hands must not keep the previous photo. */
@Composable
private fun photo(path: String): androidx.compose.ui.graphics.ImageBitmap? = androidx.compose.runtime.key(path) {
    val bmp by produceState(cache[path], path) { if (value == null) value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(path)?.asImageBitmap() }?.also { cache[path] = it } }
    bmp
}

@Composable
fun FilePic(name: String, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Crop) {
    photo(File(LocalFiles.current, name).path)?.let { Image(it, null, modifier, contentScale = scale) }
}

@Composable
fun ThingPic(item: Item?, modifier: Modifier = Modifier, sepia: Boolean = false, dim: Boolean = false, align: Alignment = Alignment.Center) {
    if (item == null) return
    val filter = when {
        sepia -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(.393f, .769f, .189f, 0f, 0f, .349f, .686f, .168f, 0f, 0f, .272f, .534f, .131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
        dim -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.45f) })
        else -> null
    }
    if (item.rot != 0 || item.zoom != 1f) {
        // turned sideways, the picture fits into the swapped box first, so it never spills out
        BoxWithConstraints(modifier, contentAlignment = align) {
            val side = Math.floorMod(Math.round(item.rot / 90f), 2) == 1
            val inner = Modifier.requiredSize(if (side) maxHeight else maxWidth, if (side) maxWidth else maxHeight)
                .graphicsLayer { rotationZ = item.rot.toFloat(); scaleX = item.zoom; scaleY = item.zoom }
            ThingPic(item.copy(rot = 0, zoom = 1f), inner, sepia, dim, align)
        }
        return
    }
    if (item.photo != null) {
        photo(File(LocalFiles.current, item.photo).path)?.let { Image(it, null, modifier, alignment = align, contentScale = ContentScale.Fit, colorFilter = filter) }
    } else if (item.art >= 0) Image(painterResource(Art.cloth[item.art]), null, modifier, alignment = align, contentScale = ContentScale.Fit, colorFilter = filter)
}

val LocalFiles = androidx.compose.runtime.staticCompositionLocalOf { File(".") }

/** A look laid out like a flat-lay: coat behind, top over bottoms, shoes at the foot, accessories at the corners. */
@Composable
fun LookView(s: State, ids: List<String>, modifier: Modifier = Modifier, sepia: Boolean = false) {
    val its = ids.mapNotNull { s.item(it) }
    BoxWithConstraints(modifier) {
        val w = maxWidth; val h = maxHeight
        val outer = its.any { it.cat == Cat.OUTER }
        var tops = 0; var accs = 0
        val accPos = listOf(floatArrayOf(0f, 64f, 32f, 30f), floatArrayOf(68f, 0f, 30f, 26f), floatArrayOf(2f, 0f, 26f, 24f))
        val placed = its.map { i ->
            val p = when (i.cat) {
                Cat.OUTER -> floatArrayOf(0f, 4f, 52f, 66f, 1f)
                Cat.DRESS -> floatArrayOf(if (outer) 38f else 24f, 2f, 48f, 70f, 3f)
                Cat.TOP -> (if (tops > 0) floatArrayOf(if (outer) 54f else 46f, 12f, 40f, 36f, 2f) else floatArrayOf(if (outer) 38f else 22f, 2f, 48f, 40f, 3f)).also { tops++ }
                Cat.BOTTOM -> floatArrayOf(if (outer) 40f else 28f, 38f, 42f, 48f, 2f)
                Cat.SHOES -> floatArrayOf(56f, 74f, 40f, 24f, 4f)
                Cat.ACC -> (accPos[accs % 3] + floatArrayOf(5f)).also { accs++ }
            }
            i to p
        }.sortedBy { it.second[4] }
        placed.forEach { (i, p) ->
            ThingPic(i, Modifier.offset(w * p[0] / 100, h * p[1] / 100).size(w * p[2] / 100, h * p[3] / 100), sepia = sepia)
        }
    }
}

/* ---------------- the mirror ---------------- */

val Oval = GenericShape { size, _ -> addOval(Rect(Offset.Zero, size)) }

@Composable
fun MirrorView(level: Int, mood: Mood, s: State, look: List<String>, memory: Boolean, modifier: Modifier = Modifier) {
    val frame = painterResource(Art.frame[level])
    val ratio = frame.intrinsicSize.width / frame.intrinsicSize.height
    val hole = Art.frameHole[level]
    val mist by animateFloatAsState(if (look.isNotEmpty()) 1f else 0f, tween(450), label = "mist")
    BoxWithConstraints(modifier.aspectRatio(ratio)) {
        val w = maxWidth; val h = maxHeight; val pad = .012f
        Box(
            Modifier.offset(w * (hole.x - pad), h * (hole.y - pad)).size(w * (hole.w + 2 * pad), h * (hole.h + 2 * pad)).clip(Oval).background(Color(0xFF9AA3A8))
        ) {
            androidx.compose.animation.Crossfade(mood, animationSpec = tween(350), label = "face") { m ->
                Image(painterResource(Art.glass[m.ordinal]), null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.06f; scaleY = 1.06f; alpha = 1f - .82f * mist }, contentScale = ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().alpha(mist).background(Brush.radialGradient(
                if (memory) listOf(Color(0xA6F0E2C8), Color(0xBFAA9678)) else listOf(Color(0x8CEBF0F0), Color(0xB3A0AAAF)))))
            if (look.isNotEmpty()) LookView(s, look, Modifier.fillMaxSize().padding(horizontal = w * .07f, vertical = h * .07f), sepia = memory)
        }
        Image(frame, null, Modifier.fillMaxSize())
    }
}

/* ---------------- buttons: lacquer plate, kraft chit, stitched link ---------------- */

/** The main action: a dark cherry lacquer plate with a gilt inner rule, lettering like a shop sign. */
@Composable
fun Lacquer(text: String, modifier: Modifier = Modifier, small: Boolean = false, onClick: () -> Unit) {
    val img = kit(Art.kPlate)
    Box(
        modifier.height(if (small) 40.dp else 50.dp).painted(img, .11f, 0f, .11f, 0f).tap(onClick)
            .padding(horizontal = if (small) 24.dp else 30.dp).padding(bottom = 2.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = display(if (small) 17.sp else 20.sp, C.brassLight), maxLines = 1) }
}

/** A secondary action: a kraft paper chit with a punched hole, like a cloakroom ticket. */
@Composable
fun Kraft(text: String, modifier: Modifier = Modifier, small: Boolean = false, onClick: () -> Unit) {
    val img = kit(Art.kRibbon)
    Box(
        modifier.height(if (small) 34.dp else 44.dp).painted(img, .135f, 0f, .135f, 0f).tap(onClick)
            .padding(horizontal = if (small) 36.dp else 50.dp).padding(bottom = if (small) 5.dp else 7.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = voice(if (small) 16.sp else 18.sp, C.cherryDark), maxLines = 1, softWrap = false) }
}

/** A ticket: notched at both short ends. */
val TicketShape = GenericShape { size, _ ->
    val n = 5f * (size.height / 40f).coerceIn(.8f, 1.4f)
    moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height / 2 - n)
    quadraticTo(size.width - n, size.height / 2, size.width, size.height / 2 + n)
    lineTo(size.width, size.height); lineTo(0f, size.height); lineTo(0f, size.height / 2 + n)
    quadraticTo(n, size.height / 2, 0f, size.height / 2 - n); close()
}

/** A quiet action: italic words over a running stitch. */
@Composable
fun Stitched(text: String, modifier: Modifier = Modifier, color: Color = C.ink, onClick: () -> Unit) {
    Text(text, style = body(15.sp, color, italic = true), modifier = modifier.tap(onClick).padding(vertical = 6.dp, horizontal = 4.dp).drawBehind {
        drawLine(C.thread, Offset(0f, size.height - 2.dp.toPx()), Offset(size.width, size.height - 2.dp.toPx()), 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.dp.toPx())), cap = StrokeCap.Round)
    })
}

/** A filter or a tab: a woven clothing label with folded, stitched ends. */
@Composable
fun Woven(text: String, on: Boolean, modifier: Modifier = Modifier, icon: Int? = null, onClick: () -> Unit) {
    val img = kit(Art.kTape)
    val pin = kit(Art.kPin)
    Box(modifier.tap(onClick).padding(top = 4.dp, end = 4.dp)) {
        Row(
            Modifier.rotate(if (on) -2.5f else 0f).height(42.dp).painted(img, .02f, 0f, .02f, 0f).padding(start = 14.dp, end = if (on) 22.dp else 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) { Image(painterResource(icon), null, Modifier.size(28.dp)); HGap(6.dp) }
            Text(if (text.length > 1 && !text[1].isUpperCase()) text.replaceFirstChar { it.lowercase() } else text, style = body(16.sp, if (on) C.lacquer else C.ink).copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), maxLines = 1)
        }
        if (on) Image(pin, null, Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-10).dp).size(34.dp))
    }
}

/** A section heading: a painted icon and a serif title. */
@Composable
fun Heading(icon: Int, text: String, modifier: Modifier = Modifier, color: Color = C.ink) {
    Row(modifier.padding(top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(icon), null, Modifier.size(30.dp))
        HGap(8.dp)
        Text(text, style = display(22.sp, color))
    }
}

/** A choice with a big painted icon over a tape label. */
@Composable
fun IconChoice(icon: Int, text: String, on: Boolean, onClick: () -> Unit) = Woven(text, on, icon = icon, onClick = onClick)

/** A small brass label holder with a card: the name of a rail or shelf. */
@Composable
fun Holder(text: String, modifier: Modifier = Modifier, icon: Int? = null) {
    Row(modifier.height(30.dp).painted(kit(Art.kHolder), .1f, 0f, .1f, 0f).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Image(painterResource(icon), null, Modifier.size(20.dp)); HGap(4.dp) }
        Text(text, style = body(13.sp, C.kraftInk, italic = true), maxLines = 1)
    }
}

/* ---------------- sheets cut with pinking shears ---------------- */

val Pinked = GenericShape { size, _ ->
    val t = 7f * 2.6f; val d = 6f * 2.6f
    moveTo(0f, d); var x = 0f; var up = true
    while (x < size.width) { x += t / 2; lineTo(x.coerceAtMost(size.width), if (up) 0f else d); up = !up }
    lineTo(size.width, size.height); lineTo(0f, size.height); close()
}

@Composable
fun SheetHost(app: App, content: @Composable () -> Unit) {
    val open = app.sheet != null
    AnimatedVisibility(open, enter = fadeIn(tween(250)), exit = fadeOut(tween(250))) {
        Box(Modifier.fillMaxSize().background(C.veil).tap { app.close() })
    }
    AnimatedVisibility(open, enter = slideInVertically(tween(380)) { it }, exit = slideOutVertically(tween(300)) { it }, modifier = Modifier.fillMaxSize()) {
        // the sheet sits on top of the keyboard, so a field being typed into never hides under it
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) { content() }
    }
}

/** A plain paper sheet with a pinked top edge and a basting seam under it. */
@Composable
fun PaperSheet(modifier: Modifier = Modifier, maxHeight: Dp = 720.dp, footer: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().heightIn(max = maxHeight).painted(kit(Art.kCloth), .01f, .1f, .01f, .02f, byHeight = false)
            .tap { }.navigationBarsPadding().statusBarsPadding(),
    ) {
        Column(Modifier.weight(1f, false).verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = if (footer != null) 8.dp else 20.dp)) { content() }
        // the main button stays in reach while the choices scroll
        if (footer != null) Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 14.dp)) { footer() }
    }
}

/* ---------------- receipt from the mirror's «dry cleaner» ---------------- */

val Zigzag = GenericShape { size, _ ->
    val t = 14f; val d = 8f
    moveTo(0f, d); var x = 0f; var up = true
    while (x < size.width) { x += t / 2; lineTo(x.coerceAtMost(size.width), if (up) 0f else d); up = !up }
    lineTo(size.width, size.height - d); x = size.width; up = true
    while (x > 0) { x -= t / 2; lineTo(x.coerceAtLeast(0f), if (up) size.height else size.height - d); up = !up }
    close()
}

@Composable
fun Leader(left: String, right: String, color: Color = C.ink, letter: Boolean = false) {
    // the amount keeps its width, the words take what is left (wrapping if they must), dots fill the gap
    androidx.compose.ui.layout.Layout({
        Text(left, style = if (letter) body(15.sp, color) else mono(12.sp, color, .3.sp, FontWeight.Normal))
        Canvas(Modifier) {
            drawLine(color.copy(alpha = .45f), Offset(0f, size.height - 2f), Offset(size.width, size.height - 2f), 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5f, 4f)), cap = StrokeCap.Round)
        }
        Text(right, style = if (letter) display(19.sp, color) else mono(12.sp, color, .3.sp))
    }, Modifier.fillMaxWidth().padding(vertical = 3.dp)) { ms, c ->
        val gap = 8.dp.roundToPx(); val minDots = 16.dp.roundToPx()
        val r = ms[2].measure(androidx.compose.ui.unit.Constraints())
        val l = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = (c.maxWidth - r.width - minDots - 2 * gap).coerceAtLeast(0)))
        val h = maxOf(l.height, r.height)
        val dw = (c.maxWidth - l.width - r.width - 2 * gap).coerceAtLeast(0)
        val dots = ms[1].measure(androidx.compose.ui.unit.Constraints.fixed(dw, 8.dp.roundToPx()))
        layout(c.maxWidth, h) {
            l.place(0, h - l.height)
            dots.place(l.width + gap, h - dots.height - 3.dp.roundToPx())
            r.place(c.maxWidth - r.width, h - r.height)
        }
    }
}

/** A round ink stamp, a little crooked. */
@Composable
fun Stamp(top: String, mid: String, modifier: Modifier = Modifier, color: Color = C.stamp, size: Dp = 92.dp) {
    Box(modifier.size(size).rotate(-14f).alpha(.82f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(color, this.size.minDimension / 2 - 2.dp.toPx(), style = Stroke(2.4.dp.toPx()))
            drawCircle(color, this.size.minDimension / 2 - 7.dp.toPx(), style = Stroke(1.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(top.uppercase(), style = mono(8.sp, color, 1.sp))
            Text(mid.uppercase(), style = mono(13.sp, color, 1.sp))
        }
    }
}

/* ---------------- odds and ends ---------------- */

@Composable
fun Field(value: String, hint: String, modifier: Modifier = Modifier, numeric: Boolean = false, onDone: (() -> Unit)? = null, onChange: (String) -> Unit) {
    Box(modifier.fillMaxWidth().padding(vertical = 4.dp).drawBehind {
        drawLine(C.ink2, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
    }.padding(vertical = 8.dp)) {
        if (value.isEmpty()) Text(hint, style = body(16.sp, C.ink2.copy(alpha = .6f), italic = true))
        BasicTextField(value, onChange, textStyle = body(17.sp), singleLine = true, cursorBrush = SolidColor(C.thread), modifier = Modifier.fillMaxWidth(),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (onDone != null) onDone() else defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }), keyboardOptions = if (numeric) androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number) else androidx.compose.foundation.text.KeyboardOptions.Default)
    }
}

@Composable
fun Caption(text: String, modifier: Modifier = Modifier, color: Color = C.ink2) = Text(text.replaceFirstChar { it.uppercase() }, style = body(15.sp, color, italic = true), modifier = modifier)

/** A square-ish paper tile with a painted icon over a word: secondary actions that are still easy to hit. */
@Composable
fun Tile(icon: Int, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.widthIn(min = 92.dp).painted(kit(Art.kCard), .085f, .3f, .085f, .3f, byHeight = false, scale = .6f).tap(onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(icon), null, Modifier.size(32.dp))
        Text(text, style = body(15.sp, C.ink), maxLines = 1)
    }
}

@Composable
fun Toast(app: App, modifier: Modifier = Modifier) {
    AnimatedVisibility(app.toast != null, modifier, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }) {
        val t = remember(app.toast) { app.toast ?: "" }
        Box(Modifier.padding(horizontal = 28.dp).painted(kit(Art.kCard), .085f, .3f, .085f, .3f, byHeight = false, scale = .9f).padding(horizontal = 24.dp, vertical = 14.dp)) {
            Text(t, style = mono(11.5.sp, C.ink, .4.sp, FontWeight.Normal), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun HGap(w: Dp) = Spacer(Modifier.width(w))

/** Little laundry-care symbols that tell where a thing is: in the wardrobe, in the wash, lent out. */
@Composable
fun Care(kind: String, modifier: Modifier = Modifier.size(26.dp), color: Color = C.kraftInk) {
    Canvas(modifier) {
        val w = size.width; val h = size.height; val st = Stroke(1.6.dp.toPx())
        when (kind) {
            "wash" -> { // a tub with waves
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w * .1f, h * .3f); lineTo(w * .2f, h * .85f); lineTo(w * .8f, h * .85f); lineTo(w * .9f, h * .3f) }
                drawPath(p, color, style = st)
                val wv = androidx.compose.ui.graphics.Path().apply { moveTo(w * .14f, h * .42f); quadraticTo(w * .3f, h * .32f, w * .5f, h * .42f); quadraticTo(w * .7f, h * .52f, w * .86f, h * .42f) }
                drawPath(wv, color, style = st)
            }
            "hang" -> { // a square with a hanging line: dry on a line = in the wardrobe
                drawRect(color, Offset(w * .15f, h * .15f), Size(w * .7f, h * .7f), style = st)
                drawLine(color, Offset(w * .5f, h * .15f), Offset(w * .5f, h * .55f), st.width)
            }
            "lent" -> { // a circle with an arrow out
                drawCircle(color, w * .32f, Offset(w * .42f, h * .55f), style = st)
                drawLine(color, Offset(w * .55f, h * .42f), Offset(w * .9f, h * .1f), st.width)
                drawLine(color, Offset(w * .9f, h * .1f), Offset(w * .66f, h * .12f), st.width)
                drawLine(color, Offset(w * .9f, h * .1f), Offset(w * .88f, h * .34f), st.width)
            }
            "iron" -> {
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w * .1f, h * .8f); lineTo(w * .9f, h * .8f); lineTo(w * .82f, h * .38f); quadraticTo(w * .5f, h * .3f, w * .3f, h * .38f); close() }
                drawPath(p, color, style = st)
                drawCircle(color, 1.6.dp.toPx(), Offset(w * .55f, h * .6f))
            }
            "gone" -> { drawCircle(color, w * .38f, Offset(w / 2, h / 2), style = st); drawLine(color, Offset(w * .15f, h * .15f), Offset(w * .85f, h * .85f), st.width) }
        }
    }
}

/** The pinned card, the wish on the dresser: a little visiting card with a double rule. */
@Composable
fun Card(modifier: Modifier = Modifier, tilt: Float = 0f, color: Color = C.paper, content: @Composable () -> Unit) {
    val img = kit(Art.kCard)
    Box(modifier.rotate(tilt).painted(img, .085f, .3f, .085f, .3f, byHeight = false, scale = .9f).padding(horizontal = 20.dp, vertical = 16.dp)) { content() }
}

fun Modifier.dashedBorder(color: Color, r: Dp = 8.dp) = this.drawBehind {
    drawRoundRect(color, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))), cornerRadius = CornerRadius(r.toPx()))
}

@Composable
fun Row2(content: @Composable () -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { content() }

/* ---------------- the painted kit: Codex pictures stretched around text ---------------- */

/**
 * Draws [img] as a nine-slice behind the content: the borders (fractions of the picture) keep their look,
 * scaled so that the picture's height (or [scaleBy] = width) maps to [capScale] × the box; the middle stretches.
 */
fun Modifier.painted(img: androidx.compose.ui.graphics.ImageBitmap, l: Float, t: Float, r: Float, b: Float, byHeight: Boolean = true, scale: Float = 1f) = this.drawBehind {
    val iw = img.width; val ih = img.height
    val k = (if (byHeight) size.height / ih else size.width / iw) * scale
    val sx = intArrayOf(0, (iw * l).toInt(), (iw * (1 - r)).toInt(), iw)
    val sy = intArrayOf(0, (ih * t).toInt(), (ih * (1 - b)).toInt(), ih)
    val lw = (sx[1] * k).coerceAtMost(size.width / 2); val rw = ((iw - sx[2]) * k).coerceAtMost(size.width / 2)
    val th = (sy[1] * k).coerceAtMost(size.height / 2); val bh = ((ih - sy[2]) * k).coerceAtMost(size.height / 2)
    val dx = floatArrayOf(0f, lw, size.width - rw, size.width)
    val dy = floatArrayOf(0f, th, size.height - bh, size.height)
    for (i in 0..2) for (j in 0..2) {
        val sw = sx[i + 1] - sx[i]; val sh = sy[j + 1] - sy[j]
        val w = (dx[i + 1] - dx[i]); val h = (dy[j + 1] - dy[j])
        if (sw <= 0 || sh <= 0 || w <= 0f || h <= 0f) continue
        drawImage(img, androidx.compose.ui.unit.IntOffset(sx[i], sy[j]), androidx.compose.ui.unit.IntSize(sw, sh),
            androidx.compose.ui.unit.IntOffset(dx[i].toInt(), dy[j].toInt()), androidx.compose.ui.unit.IntSize((dx[i + 1].toInt() - dx[i].toInt()), (dy[j + 1].toInt() - dy[j].toInt())))
    }
}

@Composable
fun kit(id: Int) = androidx.compose.ui.graphics.ImageBitmap.imageResource(id)
