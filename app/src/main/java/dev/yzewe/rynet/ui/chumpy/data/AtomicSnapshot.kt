package dev.yzewe.rynet.ui.chumpy.data

import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

internal object AtomicSnapshot {
    @Synchronized
    fun read(file: File): String? = try {
        file.bufferedReader().use { it.readText() }
    } catch (_: FileNotFoundException) {
        null
    }

    @Synchronized
    fun write(file: File, text: String) {
        file.parentFile?.mkdirs()
        val temporary = File.createTempFile(file.name + ".", ".tmp", file.parentFile)
        try {
            temporary.outputStream().use { stream ->
                stream.write(text.toByteArray(Charsets.UTF_8))
                stream.fd.sync()
            }
            try {
                Files.move(temporary.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: IOException) {
                Files.move(temporary.toPath(), file.toPath(), REPLACE_EXISTING)
            }
        } finally {
            temporary.delete()
        }
    }
}
