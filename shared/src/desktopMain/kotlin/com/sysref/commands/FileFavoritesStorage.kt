package com.sysref.commands

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

class FileFavoritesStorage(private val file: File = defaultFavoritesFile()) : FavoritesStorage {
    private val serializer = ListSerializer(String.serializer())
    private val json = Json { prettyPrint = true }

    override fun load(): Set<String> = try {
        if (file.isFile) json.decodeFromString(serializer, file.readText()).toSet() else emptySet()
    } catch (error: Exception) {
        emptySet()
    }

    override fun save(favorites: Set<String>) {
        writeAtomically(file, json.encodeToString(serializer, favorites.sorted()))
    }
}

/** Per-user settings directory: `%APPDATA%\SYSREF` on Windows, `$XDG_CONFIG_HOME/sysref` or `~/.config/sysref` elsewhere. */
fun defaultConfigDir(
    osName: String = System.getProperty("os.name").orEmpty(),
    env: (String) -> String? = System::getenv,
    home: String = System.getProperty("user.home").orEmpty(),
): File = if (osName.startsWith("Windows", ignoreCase = true)) {
    File(env("APPDATA")?.takeIf { it.isNotBlank() } ?: "$home\\AppData\\Roaming", "SYSREF")
} else {
    File(env("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() } ?: "$home/.config", "sysref")
}

fun defaultFavoritesFile(
    osName: String = System.getProperty("os.name").orEmpty(),
    env: (String) -> String? = System::getenv,
    home: String = System.getProperty("user.home").orEmpty(),
): File = File(defaultConfigDir(osName, env, home), "favorites.json")
