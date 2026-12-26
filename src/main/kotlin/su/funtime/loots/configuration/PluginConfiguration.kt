package su.funtime.loots.configuration

import org.bukkit.configuration.file.YamlConfiguration

internal class PluginConfiguration(source: String) {
    private val yaml = YamlConfiguration().apply { loadFromString(source) }
    val budget = number("load-budget-ms", 2, 1..10) * 1_000_000L
    val maxStacks = number("max-stacks", 128, 1..4096)

    private fun number(key: String, default: Int, range: IntRange): Int {
        if (!yaml.contains(key)) return default
        require(yaml.isInt(key) && yaml.getInt(key) in range) { "$key must be in $range" }
        return yaml.getInt(key)
    }
}
