package com.sysref.commands

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Search history and remembered placeholder values in app-private SharedPreferences,
 * file "history": key "queries" (JSON array, newest first) and key "params" (JSON object).
 * JSON keeps the order, which a string set would lose.
 */
class SharedPrefsHistoryStorage(context: Context) : HistoryStorage {
    private val prefs = context.applicationContext
        .getSharedPreferences("history", Context.MODE_PRIVATE)
    private val queriesSerializer = ListSerializer(String.serializer())
    private val paramsSerializer = MapSerializer(String.serializer(), String.serializer())

    override fun loadQueries(): List<String> = runCatching {
        prefs.getString(QUERIES, null)?.let { sanitizeHistory(Json.decodeFromString(queriesSerializer, it)) }
    }.getOrNull() ?: emptyList()

    override fun saveQueries(queries: List<String>) {
        prefs.edit().putString(QUERIES, Json.encodeToString(queriesSerializer, queries)).apply()
    }

    override fun loadParams(): Map<String, String> = runCatching {
        prefs.getString(PARAMS, null)?.let { Json.decodeFromString(paramsSerializer, it) }
    }.getOrNull() ?: emptyMap()

    override fun saveParams(params: Map<String, String>) {
        prefs.edit().putString(PARAMS, Json.encodeToString(paramsSerializer, params)).apply()
    }

    private companion object {
        const val QUERIES = "queries"
        const val PARAMS = "params"
    }
}
