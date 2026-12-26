package su.funtime.loots.loot

import org.bukkit.inventory.ItemStack

internal fun interface LootEntry {
    fun create(): ItemStack?
}
