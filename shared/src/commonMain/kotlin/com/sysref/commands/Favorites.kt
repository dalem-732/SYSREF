package com.sysref.commands

fun toggleFavorite(favorites: Set<String>, id: String): Set<String> =
    if (id in favorites) favorites - id else favorites + id

/**
 * In 1.5.0 the SELinux commands moved from rhel/logs to linux/selinux (openSUSE Leap 16
 * uses SELinux too), which changed their ids. Maps old ids to the new ones.
 */
val MOVED_FAVORITE_IDS: Map<String, String> = mapOf(
    "rhel/logs/getenforce" to "linux/selinux/getenforce",
    "rhel/logs/setenforce 0" to "linux/selinux/setenforce 0",
    "rhel/logs/setenforce 1" to "linux/selinux/setenforce 1",
    "rhel/logs/sestatus" to "linux/selinux/sestatus",
    "rhel/logs/ls -Z <файл>" to "linux/selinux/ls -Z <файл>",
    "rhel/logs/ps -eZ" to "linux/selinux/ps -eZ",
    "rhel/logs/id -Z" to "linux/selinux/id -Z",
    "rhel/logs/restorecon -Rv <путь>" to "linux/selinux/restorecon -Rv <путь>",
    "rhel/logs/semanage fcontext -l" to "linux/selinux/semanage fcontext -l",
    "rhel/logs/semanage fcontext -a -t httpd_sys_content_t '/srv/www(/.*)?'" to "linux/selinux/semanage fcontext -a -t httpd_sys_content_t '/srv/www(/.*)?'",
    "rhel/logs/semanage port -l" to "linux/selinux/semanage port -l",
    "rhel/logs/semanage port -a -t http_port_t -p tcp 8080" to "linux/selinux/semanage port -a -t http_port_t -p tcp 8080",
    "rhel/logs/semanage boolean -l" to "linux/selinux/semanage boolean -l",
    "rhel/logs/getsebool -a" to "linux/selinux/getsebool -a",
    "rhel/logs/setsebool httpd_can_network_connect on" to "linux/selinux/setsebool httpd_can_network_connect on",
    "rhel/logs/setsebool -P httpd_can_network_connect on" to "linux/selinux/setsebool -P httpd_can_network_connect on",
    "rhel/logs/audit2allow -w -a" to "linux/selinux/audit2allow -w -a",
    "rhel/logs/audit2allow -a -M <модуль>" to "linux/selinux/audit2allow -a -M <модуль>",
    "rhel/logs/sealert -a /var/log/audit/audit.log" to "linux/selinux/sealert -a /var/log/audit/audit.log",
    "rhel/logs/fixfiles onboot" to "linux/selinux/fixfiles onboot",
)

/** Rewrites favorites saved by older versions to the current ids. */
fun migrateFavorites(favorites: Set<String>): Set<String> =
    favorites.mapTo(linkedSetOf()) { MOVED_FAVORITE_IDS[it] ?: it }

/**
 * Search pane results.
 * Without the favorites chip it is plain [searchCommands]: nothing until a query is typed.
 * With the chip only favorites are searched, and an empty query lists all favorites
 * (platform filter still applies) in database order.
 */
fun filterCommands(
    commands: List<CommandEntry>,
    query: String,
    filter: SearchFilter,
    favorites: Set<String>,
    favoritesOnly: Boolean,
): List<CommandEntry> {
    if (!favoritesOnly) return searchCommands(commands, query, filter)
    val pool = commands.filter { it.id in favorites }
    if (query.isBlank()) return pool.filter { inFilter(it, filter) }.sortedBy { it.index }
    return searchCommands(pool, query, filter)
}

/**
 * Where favorites are kept. Android uses app-private SharedPreferences,
 * desktop uses a small JSON file in the user's config directory.
 */
interface FavoritesStorage {
    fun load(): Set<String>
    fun save(favorites: Set<String>)
}

/** In-memory storage for previews and tests. */
class MemoryFavoritesStorage(initial: Set<String> = emptySet()) : FavoritesStorage {
    private var favorites = initial
    override fun load(): Set<String> = favorites
    override fun save(favorites: Set<String>) {
        this.favorites = favorites.toSet()
    }
}
