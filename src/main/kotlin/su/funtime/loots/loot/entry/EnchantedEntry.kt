package su.funtime.loots.loot.entry

import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import org.bukkit.inventory.meta.EnchantmentStorageMeta
import su.funtime.items.item.properties.key
import su.funtime.loots.loot.LootEntry
import kotlin.random.Random

internal class EnchantedEntry(private val base: LootEntry, specs: List<EnchantSpec>) : LootEntry {
    private val enchants = specs.map { spec ->
        val name = if (spec.name == "sweeping") "sweeping_edge" else spec.name
        RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).getOrThrow(key(name)) to spec
    }

    override fun create() = base.create()?.also { stack ->
        val meta = stack.itemMeta
        for ((enchantment, spec) in enchants) {
            val level = spec.draw(Random.Default)
            if (spec.stored) {
                require(meta is EnchantmentStorageMeta) { "stored_enchantments requires ENCHANTED_BOOK" }
                if (level == 0) meta.removeStoredEnchant(enchantment)
                else meta.addStoredEnchant(enchantment, level, true)
            } else {
                if (level == 0) meta.removeEnchant(enchantment)
                else meta.addEnchant(enchantment, level, true)
            }
        }
        check(stack.setItemMeta(meta))
    }
}
