package com.sysref.commands

/**
 * Parameters in a command line are written as `<name>`: `ssh <пользователь>@<хост>`.
 * The name starts with a letter and may contain letters, digits, `_`, `.`, `-`, `\` and inner spaces
 * (`<архив.tar.gz>`, `<ДОМЕН\группа>`, `<расширенный шаблон>`). Shell redirections such as
 * `</dev/null 2>` or `2>&1` are not placeholders. tools/build_commands.py checks the database with the same rule.
 */
private val PLACEHOLDER = Regex("""<(\p{L}(?:[\p{L}\p{N}_.\\ -]*[\p{L}\p{N}_.\\-])?)>""")

/** One `<name>` occurrence; [start] and [end] cover the brackets (end is exclusive). */
data class PlaceholderSpan(val name: String, val start: Int, val end: Int)

fun findPlaceholders(text: String): List<PlaceholderSpan> =
    PLACEHOLDER.findAll(text).map { PlaceholderSpan(it.groupValues[1], it.range.first, it.range.last + 1) }.toList()

fun hasPlaceholders(text: String): Boolean = PLACEHOLDER.containsMatchIn(text)

/** Distinct placeholder names in order of first appearance: one input field per name. */
fun placeholderNames(text: String): List<String> = findPlaceholders(text).map { it.name }.distinct()

/** A piece of a filled command: plain text, a value the user typed, or a placeholder left empty. */
data class FilledPart(val text: String, val kind: Kind) {
    enum class Kind { TEXT, VALUE, EMPTY }
}

/**
 * Splits [template] into parts with each `<name>` replaced by `values[name]`.
 * Blank values leave the placeholder as it is, so a half-filled command still shows what is missing.
 * Values are inserted verbatim apart from trimming the ends; quoting is up to the user.
 */
fun fillParts(template: String, values: Map<String, String>): List<FilledPart> {
    val parts = mutableListOf<FilledPart>()
    var cursor = 0
    for (span in findPlaceholders(template)) {
        if (span.start > cursor) parts += FilledPart(template.substring(cursor, span.start), FilledPart.Kind.TEXT)
        val value = values[span.name]?.trim().orEmpty()
        parts += if (value.isEmpty()) {
            FilledPart(template.substring(span.start, span.end), FilledPart.Kind.EMPTY)
        } else {
            FilledPart(value, FilledPart.Kind.VALUE)
        }
        cursor = span.end
    }
    if (cursor < template.length) parts += FilledPart(template.substring(cursor), FilledPart.Kind.TEXT)
    return parts
}

fun fillPlaceholders(template: String, values: Map<String, String>): String =
    fillParts(template, values).joinToString("") { it.text }

/** How many remembered parameter values are kept (most recently used win). */
const val MAX_REMEMBERED_PARAMS = 100

/**
 * Remembers the non-blank [used] values for the next dialog with the same placeholder names.
 * The most recently used names go last; the oldest are dropped beyond [limit].
 */
fun rememberParams(
    remembered: Map<String, String>,
    used: Map<String, String>,
    limit: Int = MAX_REMEMBERED_PARAMS,
): Map<String, String> {
    val result = LinkedHashMap(remembered)
    for ((name, raw) in used) {
        val value = raw.trim()
        if (value.isEmpty() || value.length > MAX_PARAM_LENGTH) continue
        result.remove(name)
        result[name] = value
    }
    while (result.size > limit) result.remove(result.keys.first())
    return result
}

private const val MAX_PARAM_LENGTH = 500
