package app.mirror

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import app.mirror.data.withWhens
import app.mirror.data.Seed
import app.mirror.data.Sky
import app.mirror.data.Store
import app.mirror.domain.Lang
import app.mirror.domain.Now
import app.mirror.domain.Season
import app.mirror.domain.hangPortrait
import app.mirror.domain.show
import app.mirror.domain.weekStart
import app.mirror.ui.App
import app.mirror.ui.LocalFiles
import app.mirror.ui.MirrorTheme
import app.mirror.ui.Mode
import app.mirror.ui.Root
import app.mirror.ui.Screen
import app.mirror.ui.Sheet
import app.mirror.ui.galleryTab
import app.mirror.ui.memory
import app.mirror.ui.suggest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** The screens drawn to PNGs from the demo wardrobe (`-Prender`, `-Plang=en`). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class RenderScreens {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out by lazy { File(System.getProperty("render.out") ?: "build/art", "screens").apply { mkdirs() } }

    private fun shot(name: String, setup: (App) -> Unit) {
        Lang.ru = System.getProperty("render.lang") != "en"
        Now.day = LocalDate.of(2026, 12, 20).toEpochDay().toInt(); Now.t = -3; Now.sky = Sky.SNOW
        app.mirror.ui.Sieve.clear(); app.mirror.ui.Sieve.quick = app.mirror.ui.Quick.SEASON; app.mirror.ui.Sieve.q = ""; app.mirror.ui.Sieve.searching = false; app.mirror.ui.stats = false; app.mirror.ui.year = false
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        File(ctx.filesDir, "mirror.json").delete()
        val store = Store(ctx, true)
        val hints = if (name.startsWith("23")) emptySet() else setOf("tag", "sieve", "add", "trunkadd", "pick", "home", "wardrobe", "totals", "chron", "frame", "gallery", "trunk").map { "hint:$it" }.toSet()
        store.update { Seed.demo().copy(season = Season.WINTER.name).let { it.copy(seen = it.seen + hints) } }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val scope = rememberCoroutineScope()
            val app = androidx.compose.runtime.remember { App(store, scope).also { a -> a.idle(); setup(a) } }
            CompositionLocalProvider(LocalFiles provides store.photos) { MirrorTheme { Root(app) } }
        }
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val image = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(out, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun home() = shot("1-home") { }
    @Test fun suggestion() = shot("2-suggest") { suggest(it, false) }
    @Test fun picker() = shot("3-pick") { it.pick(listOf("c3", "c8", "c15", "c12")) }
    @Test fun season() = shot("4-season") { memory(it, false, Season.WINTER); it.sheet = null }
    @Test fun wardrobe() = shot("5-wardrobe") { it.screen = Screen.WARDROBE }
    @Test fun tag() = shot("6-tag") { it.screen = Screen.WARDROBE; it.sheet = Sheet.Thing("c12") }
    @Test fun receipt() = shot("7-receipt") { a ->
        val (n, r) = a.s.show(listOf("c3", "c8", "c15", "c12"))
        a.update { n }; a.mode = Mode.IDLE; a.sheet = Sheet.Receipt(r, a.line, Now.day)
    }
    @Test fun chronicle() = shot("8-chronicle") { it.screen = Screen.CHRON }
    @Test fun gallery() = shot("9-gallery") { galleryTab = 0; it.screen = Screen.GALLERY }
    @Test fun frame() = shot("10-frame") { galleryTab = 1; it.screen = Screen.GALLERY }
    @Test fun trunk() = shot("11-trunk") { it.screen = Screen.TRUNK }
    @Test fun release() = shot("12-release") { it.screen = Screen.WARDROBE; it.sheet = Sheet.Release("c32", true) }
    @Test fun hello() = shot("13-hello") { it.sheet = Sheet.Hello }
    @Test fun settings() = shot("35-settings") { it.sheet = Sheet.Settings }
    @Test fun sieve() = shot("15-sieve") { it.screen = Screen.WARDROBE; app.mirror.ui.Sieve.places = setOf("HALL"); it.sheet = Sheet.Sieve }
    @Test fun edit() = shot("16-edit") { it.screen = Screen.WARDROBE; it.sheet = Sheet.Edit("c12") }
    @Test fun search() = shot("17-search") { it.screen = Screen.WARDROBE; app.mirror.ui.Sieve.searching = true; app.mirror.ui.Sieve.q = "свит" }
    @Test fun add() = shot("18-add") { it.screen = Screen.WARDROBE; it.update { s -> s.copy(mine = listOf(app.mirror.data.Mine('p', "Синяя коробка", 222), app.mirror.data.Mine('c', "Купальники", 200, 5), app.mirror.data.Mine('w', "На море", 212, 0))) }; it.sheet = Sheet.Add(app.mirror.ui.Draft("none.webp", 0x777777, true, 2, 5)) }
    @Test fun lists() = shot("19-lists") { it.update { s -> s.copy(mine = listOf(app.mirror.data.Mine('p', "Синяя коробка", 222), app.mirror.data.Mine('c', "Купальники", 200, 5), app.mirror.data.Mine('w', "На море", 212, 0), app.mirror.data.Mine('w', "В офис", 213, 2))) }; it.sheet = Sheet.Lists }
    @Test fun totals() = shot("20-totals") { it.screen = Screen.CHRON; app.mirror.ui.stats = true; app.mirror.ui.year = false }
    @Test fun totalsYear() = shot("21-totals-year") { it.screen = Screen.CHRON; app.mirror.ui.stats = true; app.mirror.ui.year = true }
    @Test fun trunkAdd() = shot("22-trunk-add") { it.screen = Screen.TRUNK; it.trunkAdd = setOf("c12"); it.sheet = Sheet.TrunkAdd }
    @Test fun hintHome() = shot("23-hint-home") { }
    @Test fun hintChron() = shot("23-hint-chron") { it.screen = Screen.CHRON }
    private fun sections(a: App) = a.update { s -> s.copy(
        mine = listOf(app.mirror.data.Mine('s', "На каждый день", 103), app.mirror.data.Mine('s', "Дальний угол", 222), app.mirror.data.Mine('s', "Лето", 212, 1), app.mirror.data.Mine('w', "В офис", 213, 2)),
        hidden = setOf("p:MEZZ", "w:5"), shelfNames = listOf("", "полки", ""),
        items = s.items.mapIndexed { i, x -> when { i % 5 == 0 -> x.copy(section = "Лето"); i % 3 == 0 -> x.copy(section = "На каждый день"); else -> x } }) }
    @Test fun sectionsTab() = shot("24-sections") { sections(it); it.screen = Screen.WARDROBE; app.mirror.ui.Sieve.section = "На каждый день"; app.mirror.ui.Sieve.quick = app.mirror.ui.Quick.ALL }
    @Test fun listsMore() = shot("25-lists-more") { sections(it); it.sheet = Sheet.Lists }
    @Test fun editMany() = shot("26-edit-many") { sections(it); it.update { s -> s.copy(items = s.items.map { x -> if (x.id == "c12") x.withWhens(listOf("2", "3", "~В офис"), s) else x }) }; it.screen = Screen.WARDROBE; it.sheet = Sheet.Edit("c12") }
    @Test fun portraitDay() = shot("27-portrait-day") { it.screen = Screen.GALLERY; galleryTab = 0; it.update { s -> s.hangPortrait(s.days.keys.filter { d -> d in weekStart(Now.day)..Now.day }.max()) }; it.sheet = Sheet.DayLook(it.s.portraits.last().day) }
    @Test fun portraitSwap() = shot("28-portrait-swap") { it.screen = Screen.GALLERY; galleryTab = 0; it.update { s -> s.hangPortrait(s.days.keys.filter { d -> d in weekStart(Now.day)..Now.day }.max()) }; it.sheet = Sheet.Portrait }
    @Test fun day() = shot("14-day") { it.screen = Screen.CHRON; it.sheet = Sheet.DayLook(Now.day - 2) }
    /** sizes and tags on a few things, for the tag, the sieve and the pickers */
    private fun marked(a: App) = a.update { s -> s.copy(items = s.items.mapIndexed { i, x -> x.copy(size = when (x.cat) { app.mirror.domain.Cat.SHOES -> "38"; app.mirror.domain.Cat.BOTTOM -> "46"; app.mirror.domain.Cat.ACC -> ""; else -> if (i % 2 == 0) "M" else "S" },
        tags = if (i % 4 == 0) listOf("дача", "к зелёному пальто") else if (i % 5 == 0) listOf("в театр") else emptyList()) }) }
    @Test fun tagMarks() = shot("29-tag-marks") { marked(it); it.screen = Screen.WARDROBE; it.sheet = Sheet.Thing("c12") }
    @Test fun sieveMarks() = shot("30-sieve-marks") { marked(it); it.screen = Screen.WARDROBE; app.mirror.ui.Sieve.tags = setOf("дача"); it.sheet = Sheet.Sieve }
    @Test fun addClean() = shot("31-add-clean") { marked(it); it.last = it.s.items[3]; it.screen = Screen.WARDROBE; it.sheet = Sheet.Add(app.mirror.ui.Draft("none.webp", 0x777777, true, cam = true)) }
    @Test fun photoFrom() = shot("32-photo-from") { it.sheet = Sheet.Selfie(Now.day) }
    @Test fun today() = shot("33-today") { a -> a.update { it.show(listOf("c3", "c8", "c15")).first }; a.screen = Screen.CHRON; a.sheet = Sheet.DayLook(Now.day) }
    @Test fun pinned() = shot("34-pinned") { marked(it); sections(it); it.screen = Screen.WARDROBE; app.mirror.ui.Sieve.quick = app.mirror.ui.Quick.ALL }
}
