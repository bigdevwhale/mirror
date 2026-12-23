package app.mirror

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import app.mirror.data.Portrait
import app.mirror.data.Seed
import app.mirror.domain.Cat
import app.mirror.domain.Now
import app.mirror.domain.hangPortrait
import app.mirror.domain.weekStart
import app.mirror.ui.LocalFiles
import app.mirror.ui.LookView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
class LookTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun photo(dir: File, name: String, color: Int) {
        val b = Bitmap.createBitmap(60, 60, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        File(dir, name).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun colours(): Set<Int> {
        lateinit var b: Bitmap
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(b))
        }
        return (0 until b.height step 4).flatMap { y -> (0 until b.width step 4).map { b.getPixel(it, y) } }.toSet()
    }

    /** #6: a skirt picked after a sweater showed the sweater's photo in its place. */
    @Test fun everyThingShowsItsOwnPhoto() {
        val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().filesDir, "look").apply { mkdirs() }
        val red = 0xFFFF0000.toInt(); val blue = 0xFF0000FF.toInt()
        photo(dir, "top.png", red); photo(dir, "skirt.png", blue)
        val base = Seed.demo()
        val top = base.items.first { it.cat == Cat.TOP }.copy(id = "t", photo = "top.png", rot = 0, zoom = 1f)
        val skirt = base.items.first { it.cat == Cat.BOTTOM }.copy(id = "b", photo = "skirt.png", rot = 0, zoom = 1f)
        val s = base.copy(items = listOf(top, skirt))
        var look by mutableStateOf(listOf("t"))
        rule.setContent { CompositionLocalProvider(LocalFiles provides dir) { Box(Modifier.size(300.dp)) { LookView(s, look, Modifier.size(300.dp)) } } }
        fun settle(want: Set<Int>) = runCatching { rule.waitUntil(5_000) { colours().containsAll(want) } }
        settle(setOf(red))
        assertTrue(red in colours())
        look = listOf("t", "b")
        settle(setOf(red, blue))
        assertTrue("sweater", red in colours())
        assertTrue("skirt", blue in colours())
    }

    /** #5: the look of this week can be swapped; the frame stays and the shine is paid once. */
    @Test fun portraitOfTheWeekIsSwapped() {
        Now.day = LocalDate.of(2026, 12, 23).toEpochDay().toInt()
        val a = weekStart(Now.day); val base = Seed.demo()
        val look = base.days.values.first()
        val s = base.copy(days = mapOf(a - 7 to look, a to look.copy(items = listOf("c3")), a + 1 to look.copy(items = listOf("c8"))),
            portraits = listOf(Portrait(a - 7, look.items, 4)), shine = 100)
        val one = s.hangPortrait(a)
        assertEquals(2, one.portraits.size); assertEquals(115, one.shine)
        val two = one.hangPortrait(a + 1)
        assertEquals(2, two.portraits.size); assertEquals(115, two.shine)
        assertEquals(Portrait(a + 1, listOf("c8"), one.portraits.last().frame), two.portraits.last())
        assertEquals(s.portraits.first(), two.portraits.first())
    }
}
