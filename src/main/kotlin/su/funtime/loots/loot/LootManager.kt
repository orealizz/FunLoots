package su.funtime.loots.loot

import org.bukkit.plugin.java.JavaPlugin
import su.funtime.loots.configuration.PluginConfiguration
import su.funtime.loots.configuration.loot.*
import su.funtime.loots.loot.entry.serialization.LootEntrySerializer
import java.util.concurrent.Executors
import java.util.logging.Level

internal class LootManager(private val plugin: JavaPlugin) {
    private val loader = JSONLootLoader(plugin.dataFolder.toPath())
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "FunLoots-IO").apply { isDaemon = true } }
    private var settings: PluginConfiguration? = null
    var tables: Map<String, LootTable> = emptyMap()
        private set
    var busy = false
        private set
    var categories: Set<String> = emptySet()
        private set
    val ready get() = settings != null

    fun close() { executor.shutdownNow() }

    fun generate(id: String) = tables[id]?.let { LootGenerator.generate(it.pool, settings!!.maxStacks) }

    
    private fun <T> update(io: () -> T, result: (Boolean) -> Unit, prepare: (T) -> Iterator<Unit>) {
        check(!busy)
        busy = true
        val future = executor.submit<T> { io() }
        var steps: Iterator<Unit>? = null
        fun advance() {
            val complete = try {
                if (!future.isDone) false else {
                    val iterator = steps ?: prepare(future.get()).also { steps = it }
                    if (iterator.hasNext()) {
                        iterator.next()
                        false
                    } else true
                }
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "FunLoots: ${e.message}", e)
                busy = false
                result(false)
                return
            }
            if (complete) {
                busy = false
                result(true)
            } else plugin.server.scheduler.runTaskLater(plugin, Runnable { advance() }, 1L)
        }
        advance()
    }

    fun reload(category: String?, result: (Boolean) -> Unit) {
        update({ loader.load(category) }, result) { (source, files) ->
            iterator {
                val config = source?.let(::PluginConfiguration) ?: checkNotNull(settings)
                val next = mutableMapOf<String, LootTable>()
                if (category != null) tables.filterTo(next) { it.value.category != category }
                var start = System.nanoTime()
                for (file in files) {
                    require(file.id !in next) { "Duplicate lootId ${file.id} in ${file.path}" }
                    val entries = ArrayList<Reward>(file.items.size())
                    for (i in 0 until file.items.size()) {
                        entries.add(LootEntrySerializer.read(file, i))
                        if (System.nanoTime() - start >= config.budget) {
                            yield(Unit)
                            start = System.nanoTime()
                        }
                    }
                    next[file.id] = LootTable(file.path, file.category, LootPool(entries))
                }
                categories = next.values.mapTo(sortedSetOf()) { it.category }.apply { remove("") }
                tables = next
                settings = config
            }
        }
    }

    fun create(id: String, result: (Boolean) -> Unit) {
        update({ loader.create(id) }, result) { file ->
            tables = tables + (id to LootTable(file.path, file.category, LootPool(emptyList())))
            if (file.category.isNotEmpty()) categories = categories + file.category
            emptyList<Unit>().iterator()
        }
    }

    fun delete(id: String, result: (Boolean) -> Unit) {
        val path = tables.getValue(id).path
        update({ loader.delete(path, id) }, result) {
            val category = tables.getValue(id).category
            tables = tables - id
            if (category.isNotEmpty() && tables.values.none { it.category == category }) categories = categories - category
            emptyList<Unit>().iterator()
        }
    }
}
