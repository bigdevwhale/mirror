package app.mirror

import android.Manifest
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import app.mirror.data.Cutout
import app.mirror.data.Status
import app.mirror.data.Store
import app.mirror.data.Weather
import app.mirror.domain.L
import app.mirror.domain.Lang
import app.mirror.domain.Now
import app.mirror.domain.Season
import app.mirror.domain.tidy
import app.mirror.ui.App
import app.mirror.ui.Draft
import app.mirror.ui.LocalFiles
import app.mirror.ui.MirrorTheme
import app.mirror.ui.Mode
import app.mirror.ui.Root
import app.mirror.ui.Screen
import app.mirror.ui.Sheet
import app.mirror.ui.memory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var app: App
    private var shot: Uri? = null

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) shot?.let { cutAll(listOf(it), true) } }
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris -> if (uris.isNotEmpty()) cutAll(uris, false) }
    /** the system camera again, asked politely for the front lens (not every camera listens) */
    private val takeSelfie = registerForActivityResult(object : ActivityResultContracts.TakePicture() {
        override fun createIntent(context: android.content.Context, input: Uri) = super.createIntent(context, input).apply {
            putExtra("android.intent.extras.CAMERA_FACING", 1); putExtra("android.intent.extras.LENS_FACING_FRONT", 1); putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
        }
    }) { ok -> if (ok) shot?.let { saveSelfie(it) } }
    private val pickSelfie = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) saveSelfie(uri) }
    /** the day the photo of yourself is for */
    private var selfieDay = Now.day
    private val askPlace = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) weather() }

    private lateinit var store: Store
    private val saveFile = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri -> if (uri != null) saveCopy(uri) }
    private val openFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) restoreCopy(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (resources.configuration.smallestScreenWidthDp < 600 && !isInMultiWindowMode) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        Lang.ru = resources.configuration.locales[0].language == "ru"
        enableEdgeToEdge()
        store = Store(applicationContext, BuildConfig.DEMO)
        setContent {
            val scope = rememberCoroutineScope()
            val a = remember { App(store, scope, ::camera, { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, ::location, ::selfie, ::askSave, ::askRestore).also { app = it } }
            LaunchedEffect(Unit) {
                a.update { it.tidy() }
                weather()
                val s = a.s
                if (!s.onboarded) a.open(Sheet.Hello)
                else {
                    val season = Season.of(Now.date)
                    if (s.season != season.name) {
                        delay(1200)
                        a.update { it.copy(season = season.name) }
                        if (s.season != null) memory(a, false, season)
                    }
                }
                if (s.season == null) a.update { it.copy(season = Season.of(Now.date).name) }
            }
            BackHandler(a.sheet != null || a.screen != Screen.HOME || a.mode != Mode.IDLE) {
                when {
                    a.sheet != null -> a.close()
                    a.mode != Mode.IDLE -> a.toIdle()
                    else -> a.go(Screen.HOME)
                }
            }
            CompositionLocalProvider(LocalFiles provides store.photos) { MirrorTheme { Root(a) } }
        }
    }

    private fun camera() {
        val dir = File(cacheDir, "shots").apply { mkdirs() }
        val f = File(dir, "shot.jpg")
        shot = FileProvider.getUriForFile(this, "$packageName.files", f)
        runCatching { takePhoto.launch(shot!!) }.onFailure { app.toast(L("Камера не открылась", "The camera didn't open")) }
    }

    /** Cuts every photo out of its background, then the tags come one after another. */
    private fun cutAll(uris: List<Uri>, cam: Boolean) {
        lifecycleScope.launch {
            val drafts = mutableListOf<Draft>()
            uris.forEachIndexed { i, uri ->
                app.busy = if (uris.size == 1) L("Зеркальце вырезает вещь из фона…", "The mirror is cutting the thing out…")
                    else L("Зеркальце вырезает вещи из фона: ${i + 1} из ${uris.size}…", "The mirror is cutting things out: ${i + 1} of ${uris.size}…")
                val src = Cutout.read(this@MainActivity, uri) ?: return@forEachIndexed
                val r = Cutout.cut(src)
                val name = "t${System.currentTimeMillis()}_$i.webp"
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Cutout.save(r.bitmap, app.store.photo(name)) }
                drafts += Draft(name, r.color, r.cut, cam = cam)
            }
            app.busy = null
            if (drafts.isEmpty()) { app.toast(L("Не получилось открыть фото", "Couldn't open the photo")); return@launch }
            app.screen = Screen.WARDROBE
            drafts.forEachIndexed { i, d -> app.open(Sheet.Add(d.copy(n = i + 1, of = drafts.size))) }
        }
    }

    private fun selfie(day: Int, fromGallery: Boolean) {
        selfieDay = day
        if (fromGallery) {
            runCatching { pickSelfie.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.onFailure { app.toast(L("Галерея не открылась", "The gallery didn't open")) }
            return
        }
        val dir = File(cacheDir, "shots").apply { mkdirs() }
        shot = FileProvider.getUriForFile(this, "$packageName.files", File(dir, "me.jpg"))
        runCatching { takeSelfie.launch(shot!!) }.onFailure { app.toast(L("Камера не открылась", "The camera didn't open")) }
    }

    /** The photo of the day goes next to the things; the old one of the same day is replaced. */
    private fun saveSelfie(uri: Uri) {
        val day = selfieDay
        lifecycleScope.launch {
            val b = Cutout.read(this@MainActivity, uri, 1400) ?: run { app.toast(L("Не получилось открыть фото", "Couldn't open the photo")); return@launch }
            val name = "me${day}_${System.currentTimeMillis() % 100000}.webp"
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Cutout.save(b, app.store.photo(name)) }
            // the shine is for today's first photo; pictures for days gone by are put in for their own sake
            val fresh = day == Now.day && day !in app.s.selfies
            app.s.selfies[day]?.let { app.store.photo(it).delete() }
            app.update { it.copy(selfies = it.selfies + (day to name), shine = it.shine + if (fresh) 3 else 0) }
            if (!fresh) app.toast(L("Фото в летописи", "The photo is in the diary"))
            else if (app.s.days[day] == null) { app.toast(L("Фото дня в летописи. Теперь отметь, что на тебе", "The photo is in the diary. Now mark what you wear")); app.pick() }
            else app.toast(L("Фото дня в летописи. +3 блеска", "The photo is in the diary. +3 shine"))
        }
    }

    private fun askSave() {
        runCatching { saveFile.launch(L("Зеркальце", "Mirror") + " ${Now.date}.zip") }.onFailure { app.toast(L("Не получилось открыть файлы", "Couldn't open the files")) }
    }

    private fun askRestore() {
        runCatching { openFile.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }.onFailure { app.toast(L("Не получилось открыть файлы", "Couldn't open the files")) }
    }

    /** The system may have closed the app behind the file picker: wait until the screen is up again. */
    private suspend fun ready() { while (!::app.isInitialized) delay(50) }

    private fun saveCopy(uri: Uri) {
        lifecycleScope.launch {
            ready()
            app.busy = L("Зеркальце складывает шкаф в файл…", "The mirror is packing the wardrobe…")
            val ok = runCatching { store.save(contentResolver.openOutputStream(uri, "wt")!!) }.isSuccess
            app.busy = null
            app.toast(if (ok) L("Копия шкафа сохранена", "The wardrobe copy is saved") else L("Не получилось сохранить копию", "Couldn't save the copy"))
        }
    }

    private fun restoreCopy(uri: Uri) {
        lifecycleScope.launch {
            ready()
            app.busy = L("Зеркальце развешивает вещи…", "The mirror is hanging things back…")
            val ok = runCatching { store.restore(contentResolver.openInputStream(uri)!!) }.getOrDefault(false)
            app.busy = null
            if (ok) { app.restored(); weather(); app.toast(L("Шкаф на месте. Вещей: ", "The wardrobe is back. Things: ") + app.s.items.count { it.status != Status.GONE }) }
            else app.toast(L("В этом файле нет копии шкафа", "This file isn't a wardrobe copy"))
        }
    }

    private fun location() {
        if (Weather.hasLocation(this)) { weather(); app.toast(L("Смотрю в окно…", "Looking out of the window…")) }
        else askPlace.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    private fun weather() {
        lifecycleScope.launch {
            val p = Weather.place(this@MainActivity)?.also { pl -> app.update { it.copy(lat = pl.first, lon = pl.second) } }
                ?: app.s.lat?.let { it to app.s.lon!! }
                ?: return@launch
            if (Weather.load(p.first, p.second) && app.mode == Mode.IDLE) { app.idle(); app.s = app.s.copy() }
        }
    }
}

/** Switches the app language: "" follows the phone, "ru" or "en" pins it. */
fun setLanguage(tag: String) = AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
