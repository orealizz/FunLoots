package su.funtime.loots.loot.entry

import com.google.gson.JsonObject
import kotlin.random.Random

internal class EnchantSpec(val name: String, val stored: Boolean, value: String) {
    private val min = value.substringBefore('~').toInt()
    private val max = value.substringAfter('~').toInt()

    init { require(min in 0..255 && max in min..255) { "Invalid enchantment level: $name=$value" } }

    fun draw(random: Random) = if (min == max) min else random.nextInt(min, max + 1)

    companion object {
        fun extract(properties: JsonObject): List<EnchantSpec> = buildList {
            for (field in listOf("enchantments", "stored_enchantments")) {
                val map = properties.remove(field)?.asJsonObject ?: continue
                for ((name, value) in map.entrySet()) {
                    add(EnchantSpec(name, field == "stored_enchantments", value.asString))
                }
            }
        }
    }
}
