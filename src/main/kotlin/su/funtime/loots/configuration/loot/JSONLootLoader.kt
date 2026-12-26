package su.funtime.loots.configuration.loot

import com.google.gson.JsonParser
import java.nio.file.*
import kotlin.io.path.*

internal class JSONLootLoader(private val dir: Path) {
    private val root = dir.resolve("loots")
    companion object {
        private val valid = Regex("[a-zA-Z0-9_-][a-zA-Z0-9_.-]{0,63}")
        fun validId(id: String) = id.split('/').let { it.size <= 2 && it.all(valid::matches) }
    }

    fun load(category: String?): Pair<String?, List<JSONLootConfiguration>> {
        val settings = if (category == null) dir.resolve("config.yml").readText() else null
        val folder = if (category == null) root else root.resolve(category.also { require(valid.matches(it)) })
        require(folder.isDirectory(LinkOption.NOFOLLOW_LINKS)) { "Unknown category: $category" }
        val tables = Files.walk(folder).use { paths ->
            paths.filter { it.extension == "json" && it.isRegularFile(LinkOption.NOFOLLOW_LINKS) }
                .map(::read).toList()
        }
        return settings to tables
    }

    private fun read(path: Path): JSONLootConfiguration = try {
        val json = path.bufferedReader().use { JsonParser.parseReader(it).asJsonObject }
        val id = json["lootId"].asString
        require(validId(id)) { "Invalid lootId: $id" }
        val relative = root.relativize(path)
        val category = if (relative.nameCount == 1) "" else relative.getName(0).toString()
        require(category.isEmpty() || valid.matches(category)) { "Invalid category: $category" }
        JSONLootConfiguration(path, category, id, json["items"].asJsonArray)
    } catch (e: Exception) {
        throw IllegalArgumentException("$path: ${e.message}", e)
    }

    fun create(id: String): JSONLootConfiguration {
        require(validId(id))
        val path = root.resolve("$id.json")
        if (path.parent != root) {
            path.parent.createDirectories()
            require(path.parent.isDirectory(LinkOption.NOFOLLOW_LINKS))
        }
        path.writeText("""
            {
              "lootId": "$id",
              "items": []
            }
        """.trimIndent() + "\n", options = arrayOf(StandardOpenOption.CREATE_NEW))
        return read(path)
    }

    fun delete(path: Path, id: String) {
        require(read(path).id == id) { "Changed lootId in $path" }
        Files.delete(path)
    }
}
