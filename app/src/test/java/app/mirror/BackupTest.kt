package app.mirror

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.mirror.data.Backup
import app.mirror.data.Mine
import app.mirror.data.Seed
import app.mirror.data.State
import app.mirror.data.Store
import app.mirror.data.json
import app.mirror.domain.Now
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** The wardrobe copy: everything comes back, and a wrong file changes nothing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Context>()
    private val photos get() = File(ctx.filesDir, "things")

    /** the demo wardrobe with a photo of a thing and a photo of the day */
    private val full by lazy { Seed.demo().let { s -> s.copy(
        items = s.items.mapIndexed { i, x -> if (i == 0) x.copy(photo = "t1_0.webp", art = -1, size = "46", tags = listOf("дача")) else x },
        selfies = mapOf(Now.day to "me1.webp"), mine = listOf(Mine('p', "Синяя коробка", 222)), lat = 55.75, lon = 37.62) } }

    @Before fun clean() { ctx.filesDir.listFiles()?.forEach { it.deleteRecursively() } }

    private fun zip(vararg e: Pair<String, ByteArray>) = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z -> e.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } } }.toByteArray()

    @Test fun everythingComesBack() = runBlocking {
        val old = Store(ctx, false)
        old.update { full }
        old.photo("t1_0.webp").writeBytes(byteArrayOf(1, 2, 3)); old.photo("me1.webp").writeBytes(byteArrayOf(4, 5)); old.photo("orphan.webp").writeBytes(byteArrayOf(9))
        val out = ByteArrayOutputStream(); old.save(out)
        clean()
        val new = Store(ctx, false)
        new.photo("other.webp").writeBytes(byteArrayOf(7))
        assertTrue(new.state.value.items.isEmpty())
        assertTrue(new.restore(ByteArrayInputStream(out.toByteArray())))
        assertEquals(full, new.state.value)
        assertEquals(setOf("t1_0.webp", "me1.webp"), photos.list()!!.toSet())
        assertArrayEquals(byteArrayOf(1, 2, 3), new.photo("t1_0.webp").readBytes())
        // and it is on the disk, not only in memory
        assertEquals(full, Store(ctx, false).state.value)
    }

    @Test fun aWrongFileChangesNothing() = runBlocking {
        val st = Store(ctx, false)
        st.update { full }; st.photo("t1_0.webp").writeBytes(byteArrayOf(1))
        val whole = ByteArrayOutputStream().also { Backup.save(full, photos, it) }.toByteArray()
        listOf("not a zip".toByteArray(), ByteArray(0), zip("folio.json" to "{}".toByteArray()), zip("mirror.json" to "{}".toByteArray()),
            zip("things/t1_0.webp" to byteArrayOf(8)), whole.copyOf(whole.size / 3)).forEachIndexed { i, b ->
            assertFalse("file $i", st.restore(ByteArrayInputStream(b)))
            assertEquals(full, st.state.value)
            assertArrayEquals(byteArrayOf(1), st.photo("t1_0.webp").readBytes())
        }
    }

    @Test fun nothingLeavesThePhotoFolder() = runBlocking {
        val st = Store(ctx, false)
        val json = State(born = 1).json().toByteArray()
        assertTrue(st.restore(ByteArrayInputStream(zip("mirror.json" to json, "things/../evil.webp" to byteArrayOf(1), "things/a/b.webp" to byteArrayOf(1)))))
        assertFalse(File(ctx.filesDir, "evil.webp").exists()); assertTrue(photos.list()!!.isEmpty())
        val bad = full.copy(selfies = mapOf(1 to "../mirror.json")).json().toByteArray()
        assertFalse(st.restore(ByteArrayInputStream(zip("mirror.json" to bad))))
    }
}
