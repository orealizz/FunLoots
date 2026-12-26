package su.funtime.loots.loot.entry

import org.bukkit.Bukkit
import su.funtime.items.api.FunItemsAPI
import su.funtime.items.item.properties.ItemFeature
import su.funtime.loots.loot.LootEntry

internal class FTItemLootEntry(private val table: String, private val id: String, private val feature: ItemFeature?) : LootEntry {
    private var warned = false

    override fun create() = FunItemsAPI.getFTItem(id, feature).also { stack ->
        if (stack == null && !warned) {
            Bukkit.getLogger().warning("[FunLoots] $table: пропущен недоступный предмет FunItems $id (feature=$feature)")
        }
        warned = stack == null
    }
}
