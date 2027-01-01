package app.mirror.data

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** The whole wardrobe in one file, and back: mirror.json and the photos in things/. */
object Backup {
    private const val JSON = "mirror.json"
    private const val THINGS = "things/"

    /** The photo files a wardrobe refers to. */
    fun files(s: State): Set<String> = (s.items.mapNotNull { it.photo } + s.selfies.values).toSet()

    fun save(s: State, photos: File, to: OutputStream) = ZipOutputStream(to).use { z ->
        z.putNextEntry(ZipEntry(JSON)); z.write(s.json().toByteArray()); z.closeEntry()
        files(s).map { File(photos, it) }.filter { it.isFile }.forEach { f ->
            z.putNextEntry(ZipEntry(THINGS + f.name)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
        }
    }

    /** Unpacks a copy into [dir] (its photos lie there by name); null if the file isn't a whole copy of a wardrobe. */
    fun read(from: InputStream, dir: File): State? = runCatching {
        var json: String? = null
        ZipInputStream(from).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.name == JSON) json = z.readBytes().decodeToString()
                else if (e.name.startsWith(THINGS) && !e.isDirectory) {
                    val name = e.name.removePrefix(THINGS)
                    if (plain(name)) File(dir, name).outputStream().use { z.copyTo(it) }
                }
            }
        }
        json?.let { state(it) }?.takeIf { s -> files(s).all(::plain) }
    }.getOrNull()

    /** A bare file name: nothing in a copy may point outside the photo folder. */
    private fun plain(name: String) = name.isNotEmpty() && name != "." && name != ".." && name.none { it == '/' || it == '\\' }
}
