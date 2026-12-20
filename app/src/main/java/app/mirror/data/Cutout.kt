package app.mirror.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.hypot

/** A photo of a thing → the thing alone on transparency, cropped and saved, plus its average colour. */
object Cutout {
    data class Result(val bitmap: Bitmap, val color: Int, val cut: Boolean)

    suspend fun read(ctx: Context, uri: Uri, max: Int = 1024): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var s = 1; while (maxOf(o.outWidth, o.outHeight) / s > max * 2) s *= 2
            val b = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return@runCatching null
            val rot = ctx.contentResolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
            val k = max.toFloat() / maxOf(b.width, b.height)
            val m = Matrix().apply { if (k < 1) postScale(k, k); postRotate(rot.toFloat()) }
            Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        }.getOrNull()
    }

    /** ML Kit subject segmentation first; if Play services can't, the old trick: flood the border colour away. */
    suspend fun cut(src: Bitmap): Result {
        val ml = runCatching { segment(src) }.getOrNull()
        val out = ml ?: flood(src)
        val cropped = crop(out) ?: src
        return Result(cropped, average(cropped), ml != null || cropped !== src)
    }

    private suspend fun segment(src: Bitmap): Bitmap? = suspendCancellableCoroutine { k ->
        val client = SubjectSegmentation.getClient(SubjectSegmenterOptions.Builder().enableForegroundBitmap().build())
        client.process(InputImage.fromBitmap(src, 0))
            .addOnSuccessListener { r -> k.resume(r.foregroundBitmap); client.close() }
            .addOnFailureListener { k.resume(null); client.close() }
    }

    private fun flood(src: Bitmap): Bitmap {
        val b = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = b.width; val h = b.height
        val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        val border = (0 until w).flatMap { listOf(it, it + (h - 1) * w) } + (0 until h).flatMap { listOf(it * w, it * w + w - 1) }
        fun ch(p: Int, s: Int) = p shr s and 255
        val bg = intArrayOf(16, 8, 0).map { s -> border.map { ch(px[it], s) }.sorted()[border.size / 2] }
        fun far(k: Int) = hypot(hypot((ch(px[k], 16) - bg[0]).toDouble(), (ch(px[k], 8) - bg[1]).toDouble()), (ch(px[k], 0) - bg[2]).toDouble())
        val seen = BooleanArray(w * h); val st = ArrayDeque<Int>()
        border.filter { far(it) < 46 }.forEach { if (!seen[it]) { seen[it] = true; st.add(it) } }
        while (st.isNotEmpty()) {
            val k = st.removeLast(); px[k] = 0
            val i = k % w; val j = k / w
            for (n in intArrayOf(if (i > 0) k - 1 else -1, if (i < w - 1) k + 1 else -1, if (j > 0) k - w else -1, if (j < h - 1) k + w else -1))
                if (n >= 0 && !seen[n] && far(n) < 46) { seen[n] = true; st.add(n) }
        }
        b.setPixels(px, 0, w, 0, 0, w, h)
        return b
    }

    private fun crop(b: Bitmap): Bitmap? {
        val w = b.width; val h = b.height; val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        var x0 = w; var y0 = h; var x1 = -1; var y1 = -1
        for (j in 0 until h) for (i in 0 until w) if (px[j * w + i] ushr 24 > 40) { if (i < x0) x0 = i; if (i > x1) x1 = i; if (j < y0) y0 = j; if (j > y1) y1 = j }
        if (x1 < 0 || (x1 - x0) * (y1 - y0) < w * h / 40) return null
        return Bitmap.createBitmap(b, x0, y0, x1 - x0 + 1, y1 - y0 + 1)
    }

    private fun average(b: Bitmap): Int {
        var r = 0L; var g = 0L; var bl = 0L; var n = 0L
        val step = maxOf(1, b.width * b.height / 40000)
        val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        var k = 0
        while (k < px.size) { val p = px[k]; if (p ushr 24 > 128) { r += p shr 16 and 255; g += p shr 8 and 255; bl += p and 255; n++ }; k += step }
        if (n == 0L) return 0x999999
        return ((r / n).toInt() shl 16) or ((g / n).toInt() shl 8) or (bl / n).toInt()
    }

    fun save(b: Bitmap, f: File) {
        val s = 720f / maxOf(b.width, b.height)
        val out = if (s < 1) Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true) else b
        f.outputStream().use {
            if (Build.VERSION.SDK_INT >= 30) out.compress(Bitmap.CompressFormat.WEBP_LOSSY, 86, it)
            else out.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
