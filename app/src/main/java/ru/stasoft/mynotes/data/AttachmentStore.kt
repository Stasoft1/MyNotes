package ru.stasoft.mynotes.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Потоковое зашифрованное хранилище произвольных вложений. */
object AttachmentStore {
    @Volatile private var key: SecretKeySpec? = null

    fun setKey(master: ByteArray?) {
        key = master?.let {
            SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(it + "attachments".toByteArray()), "AES")
        }
    }

    fun dir(ctx: Context): File = File(ctx.filesDir, "attachments").also { it.mkdirs() }

    private fun cipher(mode: Int, iv: ByteArray) =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key ?: throw IllegalStateException("приложение заблокировано"), GCMParameterSpec(128, iv))
        }

    fun metadata(ctx: Context, uri: Uri): Triple<String, String, Long> {
        var name = "Вложение"
        var size = -1L
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst()) {
                it.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { i -> i >= 0 }?.let { i -> it.getString(i)?.let { v -> name = v } }
                it.getColumnIndex(OpenableColumns.SIZE).takeIf { i -> i >= 0 }?.let { i -> if (!it.isNull(i)) size = it.getLong(i) }
            }
        }
        return Triple(name, ctx.contentResolver.getType(uri) ?: "application/octet-stream", size)
    }

    fun save(ctx: Context, uri: Uri, storageName: String): Long {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val target = File(dir(ctx), storageName)
        var count = 0L
        try {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().buffered().use { raw ->
                    raw.write(iv)
                    CipherOutputStream(raw, cipher(Cipher.ENCRYPT_MODE, iv)).use { encrypted ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            encrypted.write(buffer, 0, n)
                            count += n
                        }
                    }
                }
            } ?: throw IllegalStateException("Не удалось открыть файл")
            return count
        } catch (e: Exception) {
            target.delete()
            throw e
        }
    }

    fun writeDecrypted(ctx: Context, storageName: String, output: OutputStream) {
        File(dir(ctx), storageName).inputStream().buffered().use { raw ->
            val iv = ByteArray(12)
            if (raw.read(iv) != iv.size) throw IllegalStateException("Повреждённое вложение")
            CipherInputStream(raw, cipher(Cipher.DECRYPT_MODE, iv)).use { it.copyTo(output, 64 * 1024) }
        }
    }

    fun delete(ctx: Context, storageName: String) { File(dir(ctx), storageName).delete() }

    fun sweep(ctx: Context, keep: Set<String>) {
        dir(ctx).listFiles()?.forEach { if (it.name !in keep) it.delete() }
    }

    fun newName(): String = UUID.randomUUID().toString().replace("-", "") + ".a"
}
