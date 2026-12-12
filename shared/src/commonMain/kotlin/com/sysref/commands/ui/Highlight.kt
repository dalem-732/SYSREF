package com.sysref.commands.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.sysref.commands.FilledPart
import com.sysref.commands.findPlaceholders
import com.sysref.commands.foldRu

@Composable
internal fun rememberHighlight(
    text: String,
    query: String,
    base: Color,
    hit: Color,
    placeholder: Color? = null,
): AnnotatedString {
    val onHit = OnAmber
    return remember(text, query, base, hit, placeholder, onHit) { highlight(text, query, base, hit, placeholder, onHit) }
}

/** Query matches get [hit] as background; with [placeholder] set, `<name>` parameters are tinted too. */
internal fun highlight(
    text: String,
    query: String,
    base: Color,
    hit: Color,
    placeholder: Color? = null,
    hitText: Color = Color.Black,
): AnnotatedString = buildAnnotatedString {
    val hits = mutableListOf<IntRange>()
    val needle = foldRu(query.trim())
    if (needle.isNotEmpty()) {
        val hay = foldRu(text)
        var from = 0
        while (from < text.length) {
            val found = hay.indexOf(needle, from)
            if (found < 0) break
            hits += found until found + needle.length
            from = found + needle.length
        }
    }
    val params = if (placeholder == null) emptyList() else findPlaceholders(text).map { it.start until it.end }
    val cuts = (listOf(0, text.length) + (hits + params).flatMap { listOf(it.first, it.last + 1) }).distinct().sorted()
    cuts.zipWithNext().forEach { (start, end) ->
        val style = when {
            hits.any { start in it } -> SpanStyle(color = hitText, background = hit, fontWeight = FontWeight.Bold)
            placeholder != null && params.any { start in it } -> SpanStyle(color = placeholder)
            else -> SpanStyle(color = base)
        }
        withStyle(style) { append(text.substring(start, end)) }
    }
}

/** Preview of a filled command: typed values in amber, still-empty placeholders tinted. */
internal fun filledPreview(parts: List<FilledPart>, base: Color, value: Color, empty: Color): AnnotatedString =
    buildAnnotatedString {
        parts.forEach { part ->
            val color = when (part.kind) {
                FilledPart.Kind.TEXT -> base
                FilledPart.Kind.VALUE -> value
                FilledPart.Kind.EMPTY -> empty
            }
            withStyle(SpanStyle(color = color, fontWeight = if (part.kind == FilledPart.Kind.VALUE) FontWeight.Bold else null)) {
                append(part.text)
            }
        }
    }
