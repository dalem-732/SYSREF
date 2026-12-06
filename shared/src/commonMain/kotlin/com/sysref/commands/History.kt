package com.sysref.commands

/** How many recent search queries are kept. */
const val HISTORY_LIMIT = 10

private const val MIN_QUERY_LENGTH = 2
private const val MAX_QUERY_LENGTH = 200
private val SPACES = Regex("\\s+")

/** Trimmed query with inner whitespace collapsed; empty if it is too short to be worth remembering. */
fun normalizeQuery(query: String): String {
    val value = query.trim().replace(SPACES, " ")
    return if (value.length < MIN_QUERY_LENGTH || value.length > MAX_QUERY_LENGTH) "" else value
}

/**
 * Puts [query] on top of [history], newest first. A query that differs only in case or ё/е
 * replaces the older copy instead of being stored twice. At most [limit] entries are kept.
 */
fun addToHistory(history: List<String>, query: String, limit: Int = HISTORY_LIMIT): List<String> {
    val value = normalizeQuery(query)
    if (value.isEmpty()) return history
    val folded = foldRu(value)
    return (listOf(value) + history.filter { foldRu(it) != folded }).take(limit)
}

fun removeFromHistory(history: List<String>, query: String): List<String> = history.filter { it != query }

/** Cleans a loaded list: drops blanks and duplicates, keeps the order and the limit. */
fun sanitizeHistory(history: List<String>, limit: Int = HISTORY_LIMIT): List<String> =
    history.asReversed().fold(emptyList<String>()) { acc, query -> addToHistory(acc, query, limit) }

/**
 * Search history and the last values typed into placeholders.
 * Android keeps them in SharedPreferences, desktop in JSON files next to favorites.json.
 */
interface HistoryStorage {
    fun loadQueries(): List<String>
    fun saveQueries(queries: List<String>)
    fun loadParams(): Map<String, String>
    fun saveParams(params: Map<String, String>)
}

/** In-memory storage for previews and tests. */
class MemoryHistoryStorage(
    private var queries: List<String> = emptyList(),
    private var params: Map<String, String> = emptyMap(),
) : HistoryStorage {
    override fun loadQueries(): List<String> = queries
    override fun saveQueries(queries: List<String>) {
        this.queries = queries.toList()
    }
    override fun loadParams(): Map<String, String> = params
    override fun saveParams(params: Map<String, String>) {
        this.params = params.toMap()
    }
}
