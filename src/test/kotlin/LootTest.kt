package su.funtime.loots

import org.junit.jupiter.api.Assertions.*
import com.google.gson.JsonParser
import su.funtime.loots.loot.entry.EnchantSpec
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import su.funtime.loots.configuration.loot.JSONLootLoader
import su.funtime.loots.loot.Roll
import java.nio.file.*
import kotlin.io.path.*
import kotlin.random.Random

class LootTest {
    @TempDir lateinit var dir: Path

    @Test fun independentChances() {
        val random = Random(42)
        val block = Roll.parse(10.0, "1~3")
        val item = Roll.parse(25.0, "30~32")
        val results = IntArray(4)
        repeat(100_000) {
            val a = block.draw(random)
            val b = item.draw(random)
            check(a in 0..3 && (b == 0 || b in 30..32))
            results[(if (a > 0) 1 else 0) + (if (b > 0) 2 else 0)]++
        }
        listOf(67500, 7500, 22500, 2500).forEachIndexed { index, expected ->
            assertEquals(expected.toDouble(), results[index].toDouble(), 600.0)
        }
    }

    @Test fun bounds() {
        val random = Random(7)
        assertEquals(1, Roll.parse(null, null).draw(random))
        assertEquals(0, Roll.parse(0.0, "64").draw(random))
        assertEquals(4096, Roll.parse(100.0, "4096").draw(random))
        val range = Roll.parse(null, "1~3")
        assertEquals(setOf(1, 2, 3), List(100) { range.draw(random) }.toSet())
        for (invalid in listOf("-1", "3~1", "4097", "0", "1~2~3"))
            assertThrows(IllegalArgumentException::class.java) { Roll.parse(null, invalid) }
        for (invalid in listOf(-0.1, 101.0, Double.NaN))
            assertThrows(IllegalArgumentException::class.java) { Roll.parse(invalid, null) }
    }

    @Test fun lifecycle() {
        val loader = JSONLootLoader(dir)
        dir.resolve("config.yml").writeText("")
        val folder = dir.resolve("loots/events").createDirectories()
        val file = loader.create("first")
        assertEquals(0, file.items.size())
        assertThrows(FileAlreadyExistsException::class.java) { loader.create("first") }
        assertThrows(IllegalArgumentException::class.java) { loader.create("../escape") }
        folder.resolve("event.json").writeText(javaClass.getResource("/loots/test.json")!!.readText())
        assertEquals(2, loader.load(null).second.size)
        val event = loader.load("events").second.single()
        assertEquals("test", event.id)
        assertEquals(2, event.items.size())
        assertThrows(IllegalArgumentException::class.java) { loader.delete(file.path, "other") }
        loader.delete(file.path, "first")
        assertFalse(file.path.exists())
        folder.resolve("bad.json").writeText("{")
        assertThrows(IllegalArgumentException::class.java) { loader.load("events") }
    }

    @Test fun enchantmentRanges() {
        val props = JsonParser.parseString("""{
            "enchantments":{"sharpness":"0~5","mending":0},
            "stored_enchantments":{"fortune":4,"efficiency":"0~1"}
        }""").asJsonObject
        val specs = EnchantSpec.extract(props).associateBy { it.name }
        val rng = Random(31)
        assertTrue(props.entrySet().isEmpty())
        assertFalse(specs.getValue("sharpness").stored)
        assertTrue(specs.getValue("fortune").stored)
        assertEquals(4, specs.getValue("fortune").draw(rng))
        assertEquals(0, specs.getValue("mending").draw(rng))
        assertEquals((0..5).toSet(), List(300) { specs.getValue("sharpness").draw(rng) }.toSet())
        assertEquals(setOf(0, 1), List(100) { specs.getValue("efficiency").draw(rng) }.toSet())
        for (invalid in listOf("-1", "3~2", "256", "0~5~6"))
            assertThrows(IllegalArgumentException::class.java) { EnchantSpec("sharpness", false, invalid) }
    }

    @Test fun categoryIds() {
        val loader = JSONLootLoader(dir)
        dir.resolve("loots").createDirectories()
        val file = loader.create("warden_city/chest")
        assertEquals("warden_city", file.category)
        assertEquals(file.id, loader.load("warden_city").second.single().id)
        for (id in listOf("/absolute", "a/..", "../outside", "a/b/c", "bad//path"))
            assertThrows(IllegalArgumentException::class.java) { loader.create(id) }
    }

    @Test fun chestResources() {
        fun resource(folder: String) = JsonParser.parseString(
            javaClass.getResource("/$folder/warden_city/chest.json")!!.readText()
        ).asJsonObject
        val active = resource("loots")
        val example = resource("examples")
        assertEquals("warden_city/chest", active["lootId"].asString)
        val rows = active["items"].asJsonArray
        assertEquals(167, rows.size())
        var total = 0.0
        for (row in rows) {
            val entry = row.asJsonObject
            val weight = entry.remove("weight").asDouble
            assertTrue(weight > 0 && weight <= 100)
            total += weight
        }
        assertEquals(646.0 / 147, total / 100, 0.0001)
        assertEquals(example, active)
        for (row in rows) {
            val entry = row.asJsonObject
            val props = entry["properties"].asJsonObject
            Roll.parse(null, props["count"].asString)
            val specs = EnchantSpec.extract(props)
            if (specs.any { it.stored }) assertEquals("ENCHANTED_BOOK", entry["item"].asString)
            if (entry["type"].asString == "funitems") assertTrue(props["identifier"].asString.isNotBlank())
        }
    }
}
