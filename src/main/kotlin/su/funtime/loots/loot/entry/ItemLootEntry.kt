package su.funtime.loots.loot.entry

import su.funtime.items.item.ItemDefinition
import su.funtime.loots.loot.LootEntry

internal class ItemLootEntry(private val template: ItemDefinition) : LootEntry {
    override fun create() = template.create()
}
