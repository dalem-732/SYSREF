package com.sysref.commands

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaceholdersTest {
    @Test
    fun findsNamesInOrderWithoutDuplicates() {
        assertEquals(listOf("пользователь", "хост"), placeholderNames("ssh <пользователь>@<хост>"))
        assertEquals(listOf("файл1", "файл2"), placeholderNames("diff <файл1> <файл2>"))
        assertEquals(listOf("хост"), placeholderNames("openssl s_client -connect <хост>:443 -servername <хост>"))
    }

    @Test
    fun acceptsDotsDashesBackslashesAndInnerSpaces() {
        assertEquals(listOf("архив.tar.gz"), placeholderNames("tar -xzf <архив.tar.gz>"))
        assertEquals(listOf("merge-коммит"), placeholderNames("git revert -m 1 <merge-коммит>"))
        assertEquals(listOf("ДОМЕН\\группа"), placeholderNames("icacls x /grant <ДОМЕН\\группа>:F"))
        assertEquals(listOf("расширенный шаблон", "файл"), placeholderNames("grep -E '<расширенный шаблон>' <файл>"))
        assertEquals(listOf("url", "SSID"), placeholderNames("curl <url> <SSID>"))
    }

    @Test
    fun shellRedirectionsAreNotPlaceholders() {
        assertFalse(hasPlaceholders("cmd 2>&1 | tee out.log"))
        assertFalse(hasPlaceholders("sort < in.txt > out.txt"))
        assertFalse(hasPlaceholders("cat <<EOF"))
        assertEquals(
            listOf("хост"),
            placeholderNames("openssl s_client -connect <хост>:443 </dev/null 2>/dev/null"),
        )
        assertFalse(hasPlaceholders("echo <1abc>"))
        assertFalse(hasPlaceholders("echo <имя >"))
        assertFalse(hasPlaceholders("ls -la"))
    }

    @Test
    fun spansCoverBrackets() {
        val spans = findPlaceholders("rm <файл>")
        assertEquals(listOf(PlaceholderSpan("файл", 3, 9)), spans)
    }

    @Test
    fun fillsEveryOccurrenceAndKeepsEmptyOnes() {
        val template = "openssl s_client -connect <хост>:443 -servername <хост> -port <порт>"
        assertEquals(
            "openssl s_client -connect ya.ru:443 -servername ya.ru -port <порт>",
            fillPlaceholders(template, mapOf("хост" to "  ya.ru ", "порт" to "   ")),
        )
        assertEquals(template, fillPlaceholders(template, emptyMap()))
        assertEquals("ls -la", fillPlaceholders("ls -la", mapOf("x" to "y")))
    }

    @Test
    fun partsTellValuesFromGaps() {
        val parts = fillParts("scp <файл> <хост>:/tmp", mapOf("файл" to "a.txt"))
        assertEquals(
            listOf(
                FilledPart("scp ", FilledPart.Kind.TEXT),
                FilledPart("a.txt", FilledPart.Kind.VALUE),
                FilledPart(" ", FilledPart.Kind.TEXT),
                FilledPart("<хост>", FilledPart.Kind.EMPTY),
                FilledPart(":/tmp", FilledPart.Kind.TEXT),
            ),
            parts,
        )
    }

    @Test
    fun valuesAreInsertedVerbatim() {
        assertEquals("grep -r 'a b' \$HOME", fillPlaceholders("grep -r '<шаблон>' <каталог>", mapOf("шаблон" to "a b", "каталог" to "\$HOME")))
        assertEquals("echo <x>", fillPlaceholders("echo <имя>", mapOf("имя" to "<x>")))
    }

    @Test
    fun rememberedParamsSkipBlanksAndKeepRecentOnes() {
        var memory = rememberParams(emptyMap(), mapOf("хост" to " srv01 ", "порт" to ""))
        assertEquals(mapOf("хост" to "srv01"), memory)
        memory = rememberParams(memory, mapOf("хост" to "srv02", "пакет" to "nginx"))
        assertEquals(mapOf("хост" to "srv02", "пакет" to "nginx"), memory)
        assertEquals(listOf("хост", "пакет"), memory.keys.toList())

        val capped = rememberParams(mapOf("a" to "1", "b" to "2"), mapOf("c" to "3", "a" to "4"), limit = 2)
        assertEquals(mapOf("c" to "3", "a" to "4"), capped)
        assertTrue(rememberParams(emptyMap(), mapOf("x" to "y".repeat(501))).isEmpty())
    }
}
