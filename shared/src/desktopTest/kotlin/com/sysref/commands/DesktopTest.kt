package com.sysref.commands

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopTest {
    @Test
    fun bundledDatabaseParsesAndIdsAreUnique() {
        val file = File("src/commonMain/composeResources/files/commands.json")
        val commands = parseCommands(file.readText())
        assertTrue(commands.size > 1000)
        assertEquals(commands.size, commands.map { it.id }.toSet().size)
        commands.forEach {
            platformById(it.platform)
            categoryById(it.category)
        }
        assertEquals((0 until commands.size).toList(), commands.map { it.index })
    }

    @Test
    fun bundledDatabaseHasEnglishDescriptions() {
        val commands = parseCommands(File("src/commonMain/composeResources/files/commands.json").readText())
        val cyrillic = Regex("[А-Яа-яЁё]")
        // Placeholders stay as in the command; quoted names are real Russian Windows names.
        val placeholderOrQuote = Regex("""<[^>]+>|"[^"]*"""")
        commands.forEach { entry ->
            assertTrue(entry.descriptionEn.isNotBlank(), "no English description: ${entry.id}")
            assertTrue(entry.description(english = false) == entry.description, entry.id)
            entry.examples.forEach { example ->
                assertTrue(example.descriptionEn.isNotBlank(), "no English description for example ${example.command}")
                assertTrue(!cyrillic.containsMatchIn(example.descriptionEn.replace(placeholderOrQuote, "")), example.command)
            }
        }
        val apt = commands.first { it.command == "apt update" }
        assertEquals("Update package lists from configured repositories.", apt.description(english = true))
    }

    @Test
    fun settingsFileRoundTripAndBrokenFile() {
        val dir = Files.createTempDirectory("sysref").toFile()
        val storage = FileSettingsStorage(dir)
        assertEquals(AppSettings(), storage.load())
        storage.save(AppSettings(ThemeMode.LIGHT, AppLanguage.EN))
        assertEquals(AppSettings(ThemeMode.LIGHT, AppLanguage.EN), FileSettingsStorage(dir).load())
        File(dir, "settings.json").writeText("{ not json")
        assertEquals(AppSettings(), FileSettingsStorage(dir).load())
        File(dir, "settings.json").writeText("""{"theme":"system","extra":1}""")
        assertEquals(AppSettings(ThemeMode.SYSTEM, AppLanguage.SYSTEM), FileSettingsStorage(dir).load())
        dir.deleteRecursively()
    }

    @Test
    fun fileStorageRoundTrip() {
        val dir = Files.createTempDirectory("sysref").toFile()
        val file = File(dir, "nested/favorites.json")
        val storage = FileFavoritesStorage(file)
        assertEquals(emptySet(), storage.load())
        val ids = setOf("linux/nettools/nmap -A <хост>", "debian/packages/apt update")
        storage.save(ids)
        assertEquals(ids, FileFavoritesStorage(file).load())
        storage.save(emptySet())
        assertEquals(emptySet(), FileFavoritesStorage(file).load())
        dir.deleteRecursively()
    }

    @Test
    fun saveReplacesExistingFileWithoutLeftovers() {
        val dir = Files.createTempDirectory("sysref").toFile()
        val file = File(dir, "favorites.json")
        file.writeText("[\"old\"]")
        FileFavoritesStorage(file).save(setOf("linux/files/ls"))
        assertEquals(setOf("linux/files/ls"), FileFavoritesStorage(file).load())
        assertEquals(listOf("favorites.json"), dir.list()!!.toList())
        dir.deleteRecursively()
    }

    @Test
    fun saveToUnwritablePlaceDoesNotThrow() {
        val blocker = File.createTempFile("sysref", ".blk")
        FileFavoritesStorage(File(blocker, "favorites.json")).save(setOf("a"))
        blocker.delete()
    }

    @Test
    fun bundledDangerFlagsMarkDestructiveCommands() {
        val commands = parseCommands(File("src/commonMain/composeResources/files/commands.json").readText())
        val dangerous = commands.filter { it.danger }.map { it.command }
        assertTrue("rm -rf <каталог>" in dangerous)
        assertTrue("iptables -F" in dangerous)
        assertTrue(commands.first { it.command == "ls" }.danger.not())
    }

    @Test
    fun brokenFileGivesEmptyFavorites() {
        val file = File.createTempFile("sysref", ".json")
        file.writeText("{not json")
        assertEquals(emptySet(), FileFavoritesStorage(file).load())
        file.delete()
    }

    @Test
    fun newSectionsArePopulatedAndKeyCommandsExist() {
        val commands = parseCommands(File("src/commonMain/composeResources/files/commands.json").readText())
        val counts = commands.groupingBy { it.category }.eachCount()
        listOf("kubernetes", "nginx", "selinux", "git", "nettools").forEach { id ->
            assertTrue((counts[id] ?: 0) > 0, id)
        }
        val ids = commands.map { it.id }.toSet()
        listOf(
            "linux/kubernetes/kubectl get pods",
            "linux/kubernetes/kubectl delete -f <файл.yaml>",
            "linux/kubernetes/helm uninstall <релиз>",
            "linux/nginx/nginx -t",
            "linux/nginx/nginx -s reload",
            "linux/selinux/getenforce",
            "linux/selinux/setenforce 0",
            "linux/selinux/restorecon -Rv <путь>",
            "linux/selinux/semanage fcontext -l",
            "linux/selinux/audit2allow -w -a",
            "linux/git/git reset --hard",
            "linux/git/git push --force",
            "linux/git/git clean -fdx",
            "linux/network/ss -tulpn",
            "linux/nettools/tcpdump -i <интерфейс>",
            "linux/nettools/dig <имя>",
            "linux/nettools/mtr <хост>",
            "linux/nettools/nmap <хост>",
            "linux/nettools/curl -v <url>",
        ).forEach { id -> assertTrue(id in ids, id) }
        val dangerous = commands.filter { it.danger }.map { it.id }.toSet()
        listOf(
            "linux/git/git reset --hard",
            "linux/git/git push --force",
            "linux/git/git clean -fdx",
            "linux/kubernetes/kubectl delete -f <файл.yaml>",
            "linux/selinux/setenforce 0",
        ).forEach { id -> assertTrue(id in dangerous, id) }
    }

    @Test
    fun favoritesFileLocation() {
        val win = defaultFavoritesFile("Windows 11", { if (it == "APPDATA") "C:\\Users\\a\\AppData\\Roaming" else null }, "C:\\Users\\a")
        assertTrue(win.path.endsWith("favorites.json") && win.path.contains("SYSREF"))
        val linux = defaultFavoritesFile("Linux", { null }, "/home/a")
        assertEquals("/home/a/.config/sysref/favorites.json", linux.path)
        val xdg = defaultFavoritesFile("Linux", { if (it == "XDG_CONFIG_HOME") "/tmp/cfg" else null }, "/home/a")
        assertEquals("/tmp/cfg/sysref/favorites.json", xdg.path)
    }

    @Test
    fun bundledExamplesAreWellFormed() {
        val commands = parseCommands(File("src/commonMain/composeResources/files/commands.json").readText())
        val withExamples = commands.filter { it.examples.isNotEmpty() }
        val total = withExamples.sumOf { it.examples.size }
        assertTrue(withExamples.size >= 100, "commands with examples: ${withExamples.size}")
        assertTrue(total in 150..400, "examples: $total")
        val platforms = withExamples.map { it.platform }.toSet()
        listOf("debian", "rhel", "suse", "arch", "linux", "cmd", "ps").forEach { assertTrue(it in platforms, it) }
        val categories = withExamples.map { it.category }.toSet()
        listOf("git", "kubernetes", "nettools", "network", "docker").forEach { assertTrue(it in categories, it) }
        withExamples.forEach { entry ->
            assertTrue(entry.examples.size <= 5, entry.id)
            assertEquals(entry.examples.size, entry.examples.map { it.command }.toSet().size, entry.id)
            entry.examples.forEach { example ->
                assertTrue(example.command.isNotBlank() && example.description.isNotBlank(), entry.id)
                assertTrue(example.command != entry.command, entry.id)
                assertTrue('\n' !in example.command, entry.id)
            }
        }
        val find = commands.first { it.id == "linux/files/find <каталог> -name '<шаблон>'" }
        assertTrue(find.examples.any { it.command.endsWith("-delete") && it.danger })
    }

    @Test
    fun databasePlaceholdersUseAngleBrackets() {
        val commands = parseCommands(File("src/commonMain/composeResources/files/commands.json").readText())
        val names = commands.flatMap { placeholderNames(it.command) }.toSet()
        assertTrue("хост" in names && "пакет" in names && "файл" in names)
        val ssl = commands.first { it.command.startsWith("openssl s_client") && "</dev/null" in it.command }
        assertEquals(listOf("хост"), placeholderNames(ssl.command))
        assertTrue(commands.count { hasPlaceholders(it.command) } > 700)
    }

    @Test
    fun fileHistoryStorageRoundTrip() {
        val dir = Files.createTempDirectory("sysref").toFile()
        val storage = FileHistoryStorage(File(dir, "nested"))
        assertEquals(emptyList(), storage.loadQueries())
        assertEquals(emptyMap(), storage.loadParams())
        storage.saveQueries(listOf("nmap", "журнал"))
        storage.saveParams(mapOf("хост" to "srv01", "пакет" to "nginx"))
        val reloaded = FileHistoryStorage(File(dir, "nested"))
        assertEquals(listOf("nmap", "журнал"), reloaded.loadQueries())
        assertEquals(mapOf("хост" to "srv01", "пакет" to "nginx"), reloaded.loadParams())
        assertEquals(listOf("history.json", "params.json"), File(dir, "nested").list()!!.sorted())
        File(dir, "nested/history.json").writeText("{broken")
        assertEquals(emptyList(), FileHistoryStorage(File(dir, "nested")).loadQueries())
        dir.deleteRecursively()
    }

    @Test
    fun historyStorageNextToFavorites() {
        val linux = defaultConfigDir("Linux", { null }, "/home/a")
        assertEquals("/home/a/.config/sysref", linux.path)
        assertEquals(File(linux, "favorites.json"), defaultFavoritesFile("Linux", { null }, "/home/a"))
    }
}
