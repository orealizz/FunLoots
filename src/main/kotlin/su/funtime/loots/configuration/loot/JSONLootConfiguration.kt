package su.funtime.loots.configuration.loot

import com.google.gson.JsonArray
import java.nio.file.Path

internal data class JSONLootConfiguration(val path: Path, val category: String, val id: String, val items: JsonArray)
