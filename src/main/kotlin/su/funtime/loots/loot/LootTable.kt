package su.funtime.loots.loot

import java.nio.file.Path

internal data class LootTable(val path: Path, val category: String, val pool: LootPool)
