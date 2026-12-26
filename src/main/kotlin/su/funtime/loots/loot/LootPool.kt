package su.funtime.loots.loot

import kotlin.random.Random

internal class LootPool(val entries: List<Reward>)

internal class Reward(val item: LootEntry, val roll: Roll)

internal class Roll(val chance: Double, private val count: IntRange) {
    init {
        require(chance in 0.0..100.0) { "weight must be 0..100" }
        require(count.first >= 1 && count.last <= 4096 && !count.isEmpty()) { "Invalid count $count" }
    }

    fun draw(random: Random): Int {
        if (chance < 100 && random.nextDouble(100.0) >= chance) return 0
        return if (count.first == count.last) count.first else count.random(random)
    }

    companion object {
        fun parse(weight: Double?, count: String?): Roll {
            val value = count ?: "1"
            return Roll(weight ?: 100.0, value.substringBefore('~').toInt()..value.substringAfter('~').toInt())
        }
    }
}
