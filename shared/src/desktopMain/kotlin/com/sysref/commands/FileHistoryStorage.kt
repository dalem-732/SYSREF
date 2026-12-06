package com.sysref.commands

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Search history (`history.json`, newest first) and remembered placeholder values (`params.json`)
 * in the same directory as favorites.json. Both are saved atomically like favorites.
 */
class FileHistoryStorage(private val dir: File = defaultConfigDir()) : HistoryStorage {
    private val queriesSerializer = ListSerializer(String.serializer())
    private val paramsSerializer = MapSerializer(String.serializer(), String.serializer())
    private val json = Json { prettyPrint = true }
    private val queriesFile get() = File(dir, "history.json")
    private val paramsFile get() = File(dir, "params.json")

    override fun loadQueries(): List<String> = try {
        if (queriesFile.isFile) sanitizeHistory(json.decodeFromString(queriesSerializer, queriesFile.readText())) else emptyList()
    } catch (error: Exception) {
        emptyList()
    }

    override fun saveQueries(queries: List<String>) {
        writeAtomically(queriesFile, json.encodeToString(queriesSerializer, queries))
    }

    override fun loadParams(): Map<String, String> = try {
        if (paramsFile.isFile) json.decodeFromString(paramsSerializer, paramsFile.readText()) else emptyMap()
    } catch (error: Exception) {
        emptyMap()
    }

    override fun saveParams(params: Map<String, String>) {
        writeAtomically(paramsFile, json.encodeToString(paramsSerializer, params))
    }
}
