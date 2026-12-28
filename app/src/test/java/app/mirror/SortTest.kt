package app.mirror

import app.mirror.data.Day
import app.mirror.data.Item
import app.mirror.data.Portrait
import app.mirror.data.Sky
import app.mirror.data.State
import app.mirror.data.json
import app.mirror.data.state
import app.mirror.domain.Cat
import app.mirror.domain.Facts
import app.mirror.domain.Fam
import app.mirror.domain.Now
import app.mirror.domain.hangPortrait
import app.mirror.domain.show
import app.mirror.domain.unshow
import app.mirror.domain.weekStart
import app.mirror.ui.Quick
import app.mirror.ui.Sieve
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Sizes, tags, the row of small things, and a look taken out of the diary (#9, #10, #11, #13, #16). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SortTest {
    private fun thing(id: String, cat: Cat, size: String = "", tags: List<String> = emptyList()) =
        Item(id, id, cat, 2, Fam.GREY, added = Now.day - 100, size = size, tags = tags)
    private val s get() = State(born = Now.day - 100, items = listOf(
        thing("sweater", Cat.TOP, "M", listOf("дача", "тёплое")), thing("jeans", Cat.BOTTOM, "46"), thing("boots", Cat.SHOES, "38,5", listOf("дача")),
        thing("coat", Cat.OUTER, "S"), thing("ring", Cat.ACC), thing("skirt", Cat.BOTTOM, "8")))

    @Before fun pin() { Now.day = LocalDate.of(2026, 12, 20).toEpochDay().toInt(); Now.t = -3; Now.sky = Sky.SNOW; Sieve.clear(); Sieve.q = "" }
    @After fun clear() { Sieve.clear(); Sieve.q = "" }

    private fun found(st: State = s) = Sieve.found(st, Facts(st)).map { it.id }

    @Test fun savedAndRead() {
        val st = state(s.copy(cutDay = 5, cutWeek = 2).json())
        assertEquals(s.items, st.items)
        assertEquals(5, st.cutDay); assertEquals(2, st.cutWeek)
        // a wardrobe of 1.1.1 knows nothing of sizes and tags
        val old = state(s.copy(items = listOf(thing("a", Cat.TOP))).json())
        assertEquals("", old.items[0].size); assertTrue(old.items[0].tags.isEmpty()); assertEquals(null, old.cutDay)
    }

    @Test fun sizesInOrder() = assertEquals(listOf("8", "38,5", "46", "S", "M"), s.sizes)

    @Test fun sieve() {
        Sieve.quick = Quick.ALL
        Sieve.tags = setOf("дача")
        assertEquals(setOf("sweater", "boots"), found().toSet())
        Sieve.sizes = setOf("M", "46")
        assertEquals(listOf("sweater"), found())
        assertEquals(3, Sieve.count)
        Sieve.clear(); assertEquals(6, found().size)
    }

    @Test fun search() {
        Sieve.q = "ДАЧ"; assertEquals(setOf("sweater", "boots"), found().toSet())
        Sieve.q = "m"; assertTrue("sweater" in found())
        // a size is matched whole: «8» is not «38,5»
        Sieve.q = "8"; assertEquals(listOf("skirt"), found())
    }

    @Test fun rows() {
        assertEquals(listOf(0, 1, 2, 0, 3, 1), s.items.map { s.rowOf(it) })
        // whoever moved accessories keeps them where they put them
        assertEquals(1, s.copy(shelf = mapOf("ACC" to 1)).let { it.rowOf(it.item("ring")!!) })
    }

    @Test fun lookTakenAway() {
        val (worn, r) = s.show(listOf("sweater", "jeans"))
        assertTrue(r.total > 0)
        val cut = worn.unshow(Now.day)
        assertFalse(Now.day in cut.days)
        assertEquals(6, cut.items.size)
        val (again, r2) = cut.show(listOf("sweater", "jeans"))
        assertTrue(Now.day in again.days)
        assertEquals("no second reward for the same day", 0, r2.total)
        assertEquals(worn.shine, again.shine)
        // the next day earns as usual
        Now.day += 1
        assertTrue(again.show(listOf("coat")).second.total >= 10)
    }

    @Test fun portraitGoesWithItsDay() {
        val d = Now.day
        val st = s.copy(days = mapOf(d to Day(listOf("coat"), 0, Sky.SNOW), d - 1 to Day(listOf("jeans"), 0, Sky.SNOW), d - 20 to Day(listOf("ring"), 0, Sky.SNOW)),
            portraits = listOf(Portrait(d - 20, listOf("ring"), 0))).hangPortrait(d)
        val cut = st.unshow(d)
        assertEquals(listOf(d - 20), cut.portraits.map { it.day })
        assertEquals(weekStart(d), cut.cutWeek)
        assertEquals("a new portrait of the same week pays nothing more", cut.shine, cut.hangPortrait(d - 1).shine)
    }
}
