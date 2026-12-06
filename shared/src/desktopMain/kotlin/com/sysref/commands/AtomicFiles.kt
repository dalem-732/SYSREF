package com.sysref.commands

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Writes [text] to a temp file in the same directory and moves it over [file], so a crash
 * never leaves a half-written file. Errors (read-only disk, no permission) are swallowed:
 * losing a favorite or a history entry must not crash the app.
 */
internal fun writeAtomically(file: File, text: String) {
    try {
        val target = file.absoluteFile.toPath()
        val dir = target.parent
        Files.createDirectories(dir)
        val tmp = Files.createTempFile(dir, "${target.fileName}.", ".tmp")
        try {
            Files.writeString(tmp, text)
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (error: AtomicMoveNotSupportedException) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(tmp)
        }
    } catch (error: IOException) {
        return
    } catch (error: SecurityException) {
        return
    }
}
