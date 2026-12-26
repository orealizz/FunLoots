package su.funtime.loots.loot

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import kotlin.random.Random

internal object LootGenerator {
    fun generate(pool: LootPool, limit: Int): List<ItemStack> = buildList {
        for (reward in pool.entries) {
            var left = reward.roll.draw(Random.Default)
            if (left == 0) continue
            val stack = reward.item.create() ?: continue
            val max = stack.maxStackSize
            check(max > 0 && (left - 1) / max + 1 <= limit - size) { "Exceeded max-stacks: $limit" }
            while (left > 0) {
                stack.amount = minOf(left, max)
                left -= stack.amount
                add(if (left == 0) stack else stack.clone())
            }
        }
    }

    fun give(player: Player, stacks: List<ItemStack>): Int {
        var dropped = 0
        val inventory = player.inventory
        for (stack in stacks) {
            for (extra in inventory.addItem(stack).values) {
                dropped += extra.amount
                player.world.dropItem(player.location, extra)
            }
        }
        return dropped
    }
}
