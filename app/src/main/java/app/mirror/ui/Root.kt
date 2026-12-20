package app.mirror.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import app.mirror.domain.Lang
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.domain.L

@Composable
fun Root(app: App) {
    Box(Modifier.fillMaxSize().background(C.cherryDark)) {
        AnimatedContent(app.screen, transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) }, label = "screen") { sc ->
            when (sc) {
                Screen.HOME -> HomeScreen(app)
                Screen.WARDROBE -> WardrobeScreen(app)
                Screen.CHRON -> ChronicleScreen(app)
                Screen.GALLERY -> GalleryScreen(app)
                Screen.TRUNK -> TrunkScreen(app)
            }
        }
        if (app.mode != Mode.PICK) Dock(app.screen, Modifier.align(Alignment.BottomCenter)) { app.go(it) }
        SheetHost(app) { Sheets(app) }
        FirstHint(app)
        Toast(app, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp))
        app.busy?.let { Busy(it) }
    }
}

@Composable
fun Busy(text: String) {
    Box(Modifier.fillMaxSize().background(C.veil).tap { }, contentAlignment = Alignment.Center) {
        Card(tilt = -1.5f) { Text(text, style = voice(19.sp), textAlign = TextAlign.Center) }
    }
}

/* ---------------- the chest of drawers: the bottom menu ---------------- */

private val DRAWERS = listOf(Screen.HOME, Screen.WARDROBE, Screen.CHRON, Screen.GALLERY, Screen.TRUNK)
/** left and right edges of each drawer front in the dock picture */
private val FRONT = listOf(.021f to .204f, .217f to .398f, .411f to .591f, .604f to .784f, .798f to .980f)

fun drawerName(s: Screen) = when (s) {
    Screen.HOME -> L("зеркало", "mirror"); Screen.WARDROBE -> L("шкаф", "wardrobe"); Screen.CHRON -> L("летопись", "diary")
    Screen.GALLERY -> L("галерея", "gallery"); Screen.TRUNK -> L("чемодан", "trunk")
}

@Composable
fun Dock(current: Screen, modifier: Modifier = Modifier, onGo: (Screen) -> Unit) {
    Column(modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, C.cherryDark), startY = 40f)).navigationBarsPadding()) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp).aspectRatio(Art.DOCK_RATIO)) {
            val w = maxWidth; val h = maxHeight
            val dockImg = ImageBitmap.imageResource(Art.dock)
            Image(painterResource(Art.dock), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            DRAWERS.forEachIndexed { i, sc ->
                val on = sc == current
                val (x0, x1) = FRONT[i]
                val pull by animateDpAsState(if (on) 5.dp else 0.dp, spring(dampingRatio = .55f), label = "pull")
                // an open drawer: a dark gap above it, the front sits a little lower and nearer
                if (on) Canvas(Modifier.offset(w * x0, h * .10f).size(w * (x1 - x0), h * .78f)) {
                    drawRect(Color(0xE6120705), Offset.Zero, Size(size.width, pull.toPx() + 3.dp.toPx()))
                }
                Box(
                    Modifier.offset(w * x0, h * .10f + pull).size(w * (x1 - x0), h * .78f).clipToBounds()
                        .graphicsLayer { if (on) { scaleX = 1.03f; scaleY = 1.03f; shadowElevation = 8f } }
                        .tap { onGo(sc) }
                ) {
                    if (on) Canvas(Modifier.fillMaxSize()) {
                        val iw = dockImg.width; val ih = dockImg.height
                        drawImage(dockImg, IntOffset((iw * x0).toInt(), (ih * .10f).toInt()), IntSize((iw * (x1 - x0)).toInt(), (ih * .78f).toInt()),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    }
                }
                val card = Art.dockCards[i]
                Box(Modifier.offset(w * card.x, h * card.y + pull).size(w * card.w, h * card.h), contentAlignment = Alignment.Center) {
                    Text(drawerName(sc).replaceFirstChar { it.uppercase() }, style = body(10.5.sp, if (on) C.lacquer else C.kraftInk).copy(fontWeight = FontWeight.SemiBold), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/** shortcut so composables can read the language flag without importing the domain object */
val Lang2 get() = Lang
