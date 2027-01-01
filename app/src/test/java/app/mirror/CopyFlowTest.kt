package app.mirror

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.mirror.data.Backup
import app.mirror.data.Seed
import app.mirror.data.state
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

/** The real activity, from the button on the first screen through the system file picker to the wardrobe on the disk. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xxhdpi")
class CopyFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun aNewPhoneTakesTheWardrobeFromTheFile() {
        val a = rule.activity
        val dir = File(a.cacheDir, "src").apply { mkdirs() }; File(dir, "t1.webp").writeBytes(byteArrayOf(1, 2))
        val s = Seed.demo().let { d -> d.copy(items = d.items.mapIndexed { i, x -> if (i == 3) x.copy(photo = "t1.webp", art = -1) else x }) }
        val zip = ByteArrayOutputStream().also { Backup.save(s, dir, it) }.toByteArray()
        val uri = Uri.parse("content://files/mirror.zip")
        rule.runOnUiThread { shadowOf(a.contentResolver).registerInputStream(uri, ByteArrayInputStream(zip)) }

        rule.onNodeWithText("I have a wardrobe copy").performScrollTo().performClick()
        rule.waitForIdle()
        val asked = shadowOf(a).nextStartedActivityForResult
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, asked.intent.action)
        rule.runOnUiThread { shadowOf(a).receiveResult(asked.intent, Activity.RESULT_OK, Intent().setData(uri)) }
        rule.waitUntil(10_000) { File(a.filesDir, "things/t1.webp").exists() && runCatching { state(File(a.filesDir, "mirror.json").readText()).items.size == s.items.size }.getOrDefault(false) }
        val back = state(File(a.filesDir, "mirror.json").readText())
        assertEquals(s.days, back.days); assertTrue(back.onboarded); assertEquals(s.name, back.name)
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithText("I have a wardrobe copy").assertDoesNotExist() }.isSuccess }
    }
}
