package su.funtime.loots.api

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import su.funtime.loots.loot.*

object FunLootsAPI {
    internal var manager: LootManager? = null

    private fun current(): LootManager {
        check(Bukkit.isPrimaryThread())
        return checkNotNull(manager) { "FunLoots disabled" }
    }

    @JvmStatic fun isReady() = Bukkit.isPrimaryThread() && manager?.ready == true
    @JvmStatic fun ids() = current().tables.keys.toSet()

     
    @JvmStatic fun generate(id: String): List<ItemStack>? = current().generate(id)

     
    @JvmStatic fun give(player: Player, id: String): Int? =
        generate(id)?.let { LootGenerator.give(player, it) }
}
