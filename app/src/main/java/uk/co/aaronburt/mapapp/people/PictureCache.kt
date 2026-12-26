package uk.co.aaronburt.mapapp.people

import android.content.Context
import android.util.Base64
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.MessageDigest
import uk.co.aaronburt.mapapp.home.Vault

class PictureCache(context: Context) {
    private val folder = File(context.filesDir, "pictures")
    private var generation = 0

    @Synchronized
    fun generation(): Int = generation

    @Synchronized
    fun load(picture: String): ByteArray? = try {
        val file = file(picture)
        if (file.exists()) Vault.open(file.readText())?.let { Base64.decode(it, Base64.NO_WRAP) } else null
    } catch (_: IOException) {
        null
    }

    @Synchronized
    fun save(since: Int, picture: String, bytes: ByteArray) {
        if (since != generation) return
        try {
            folder.mkdirs()
            file(picture).writeText(Vault.seal(Base64.encodeToString(bytes, Base64.NO_WRAP)))
        } catch (_: IOException) {
            file(picture).delete()
        } catch (_: GeneralSecurityException) {
            file(picture).delete()
        }
    }

    @Synchronized
    fun keep(pictures: Set<String>) {
        val wanted = pictures.map { file(it).name }.toSet()
        folder.listFiles()?.filterNot { it.name in wanted }?.forEach { it.delete() }
    }

    @Synchronized
    fun clear() {
        generation++
        folder.deleteRecursively()
    }

    private fun file(picture: String) = File(
        folder,
        MessageDigest.getInstance("SHA-256").digest(picture.toByteArray()).joinToString("") { "%02x".format(it) },
    )
}
