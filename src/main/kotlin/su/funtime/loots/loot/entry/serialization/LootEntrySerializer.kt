package su.funtime.loots.loot.entry.serialization

import com.google.gson.JsonObject
import su.funtime.items.item.properties.ItemFeature
import su.funtime.items.item.serialization.ItemSerializer
import su.funtime.loots.configuration.loot.JSONLootConfiguration
import su.funtime.loots.loot.*
import su.funtime.loots.loot.entry.*

internal object LootEntrySerializer {
    private val legacyDamage = Regex("""\[Damage:(\d+)]""")

    fun read(table: JSONLootConfiguration, index: Int): Reward = try {
        val json = table.items[index].asJsonObject
        val p = json["properties"]?.asJsonObject ?: JsonObject().also { json.add("properties", it) }
        val roll = Roll.parse(json["weight"]?.asDouble, p["count"]?.asString)
        val specs = EnchantSpec.extract(p)
        val entry = when (val type = json["type"].asString) {
            "vanilla" -> {
                
                p.addProperty("count", 1)
                p.addProperty("uniqueItem", false)
                if (!p.has("identifier")) p.addProperty("identifier", "loot_${table.id.lowercase().replace('/', '_')}_$index")
                json["components"]?.asString?.let { components ->
                    json.addProperty("components", legacyDamage.replace(components, "[minecraft:damage=$1]"))
                }
                val definition = ItemSerializer.read(json, table.category)
                if (specs.any { it.stored }) require(definition.create().type == org.bukkit.Material.ENCHANTED_BOOK) {
                    "stored_enchantments requires ENCHANTED_BOOK"
                }
                ItemLootEntry(definition)
            }
            "funitems" -> {
                val id = p["identifier"].asString
                require(id.isNotBlank())
                FTItemLootEntry(table.id, id, json["feature"]?.let { ItemFeature.valueOf(it.asString) })
            }
            else -> error("Unknown type: $type")
        }
        Reward(if (specs.isEmpty()) entry else EnchantedEntry(entry, specs), roll)
    } catch (e: Exception) {
        throw IllegalArgumentException("${table.path} items[$index]: ${e.message}", e)
    }
}
