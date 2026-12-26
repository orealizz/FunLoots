package su.funtime.loots

import org.bukkit.plugin.java.JavaPlugin
import su.funtime.loots.api.FunLootsAPI
import su.funtime.loots.command.PluginCommand
import su.funtime.loots.loot.LootManager

class FunLoots : JavaPlugin() {
    override fun onEnable() {
        saveDefaultConfig()
        if (!dataFolder.resolve("loots").exists()) saveResource("loots/test.json", false)
        val chest = "loots/warden_city/chest.json"
        val installed = dataFolder.resolve(".warden-city-installed")
        if (!installed.exists()) {
            if (!dataFolder.resolve(chest).exists()) saveResource(chest, false)
            val example = "examples/warden_city/chest.json"
            if (!dataFolder.resolve(example).exists()) saveResource(example, false)
            installed.createNewFile()
        }
        val manager = LootManager(this)
        FunLootsAPI.manager = manager
        getCommand("funloots")!!.setExecutor(PluginCommand(manager))
        manager.reload(null) {}
    }

    override fun onDisable() {
        FunLootsAPI.manager?.close()
        FunLootsAPI.manager = null
    }
}
