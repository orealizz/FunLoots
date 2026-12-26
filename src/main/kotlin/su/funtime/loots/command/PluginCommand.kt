package su.funtime.loots.command

import org.bukkit.Bukkit
import su.funtime.loots.configuration.loot.JSONLootLoader
import org.bukkit.command.*
import su.funtime.library.extension.sendFormatted
import su.funtime.loots.loot.*
import java.util.logging.Level

internal class PluginCommand(private val manager: LootManager) : TabExecutor {
    private val syntax = mapOf(
        "reload" to "reload [category]", "create" to "create <id>",
        "delete" to "delete <id>", "give" to "give <player> <id>"
    )
    private val valid = Regex("[a-zA-Z0-9_-][a-zA-Z0-9_.-]{0,63}")

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        fun reply(text: String, vararg values: Pair<String, Any>): Boolean {
            sender.sendFormatted(text, *values)
            return true
        }
        fun denied() = reply("<#FF0000>[✘] <#FFFFE6>Недостаточно прав.")
        fun usage(value: String) = reply("<#FF6600>[i] <#FFFF00>/funloots <syntax>", "syntax" to value)
        val action = args.firstOrNull()?.lowercase()
        if (action == null || action !in syntax) {
            val allowed = syntax.filterKeys { sender.hasPermission("funloots.$it") }
            if (allowed.isEmpty()) return denied()
            allowed.values.forEach { usage(it) }
            return true
        }
        if (!sender.hasPermission("funloots.$action")) return denied()
        if (args.size !in when (action) {
                "give" -> 3..3
                "reload" -> 1..2
                else -> 2..2
            }) return usage(syntax.getValue(action))

        if (manager.busy && action != "give")
            return reply("<#FFFF00>[⚠] <#FFFFE6>Дождитесь завершения предыдущей операции.")
        if (!manager.ready && (action != "reload" || args.size > 1))
            return reply("<#FF0000>[✘] <#FFFFE6>Таблицы ещё не загружены.")

        val id = args.last()
        if (args.size > 1 && !(if (action == "reload") valid.matches(id) else JSONLootLoader.validId(id)))
            return reply("<#FF0000>[✘] <#FFFFE6>Недопустимое имя <#FFFF00><id><#FFFFE6>.", "id" to id)
        if ((action == "give" || action == "delete") && id !in manager.tables)
            return reply("<#FF0000>[✘] <#FFFFE6>Таблица <#FFFF00><id> <#FFFFE6>не найдена.", "id" to id)

        fun done(success: String): (Boolean) -> Unit = { ok ->
            if (ok) reply(success, "id" to id)
            else reply("<#FF0000>[✘] <#FFFFE6>Операция не выполнена. Подробности в консоли.")
        }
        when (action) {
            "reload" -> manager.reload(args.getOrNull(1), done(if (args.size == 1)
                "<#00FF00>[✔] Настройки и таблицы перезагружены."
                else "<#00FF00>[✔] <#FFFFE6>Категория <#FFFF00><id> <#FFFFE6>перезагружена."))
            "create" -> {
                if (id in manager.tables)
                    return reply("<#FF0000>[✘] <#FFFFE6>Таблица <#FFFF00><id> <#FFFFE6>уже существует.", "id" to id)
                manager.create(id, done("<#00FF00>[✔] <#FFFFE6>Создана таблица <#FFFF00><id><#FFFFE6>."))
            }
            "delete" -> manager.delete(id, done("<#00FF00>[✔] <#FFFFE6>Таблица <#FFFF00><id> <#FFFFE6>удалена."))
            "give" -> {
                val player = Bukkit.getPlayerExact(args[1])
                    ?: return reply("<#FF0000>[✘] <#FFFFE6>Игрок <#FFFF00><player> <#FFFFE6>не в сети.", "player" to args[1])
                val stacks = try {
                    manager.generate(id)!!
                } catch (e: Exception) {
                    Bukkit.getLogger().log(Level.SEVERE, "FunLoots: $id: ${e.message}", e)
                    return reply("<#FF0000>[✘] <#FFFFE6>Не удалось собрать награду из таблицы <#FFFF00><id><#FFFFE6>.", "id" to id)
                }
                if (stacks.isEmpty()) return reply("<#FF6600>[i] <#FFFFE6>Из таблицы <#FFFF00><id> <#FFFFE6>ничего не выпало.", "id" to id)
                val total = stacks.sumOf { it.amount }
                val dropped = LootGenerator.give(player, stacks)
                if (dropped == 0) reply("<#00FF00>[✔] <#FFFFE6>Игрок <#FFFF00><player> <#FFFFE6>получил награду из таблицы <#FFFF00><id><#FFFFE6>.",
                    "player" to player.name, "id" to id)
                else reply("<#FFFF00>[⚠] <#FFFFE6>В инвентарь игрока <#FFFF00><player> <#FFFFE6>поместилось <#FFFF00><amount> <#FFFFE6>из <#FFFF00><total> <#FFFFE6>предметов. Остальные выпали рядом.",
                    "player" to player.name, "amount" to total - dropped, "total" to total)
            }
        }
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String>? {
        val action = args.first().lowercase()
        if (args.size > 1 && !sender.hasPermission("funloots.$action")) return emptyList()
        val options = when {
            args.size == 1 -> syntax.keys.filter { sender.hasPermission("funloots.$it") }
            action == "give" && args.size == 2 -> return null
            action == "give" && args.size == 3 || action == "delete" && args.size == 2 -> manager.tables.keys
            action == "reload" && args.size == 2 -> manager.categories
            else -> return emptyList()
        }
        return options.filter { it.startsWith(args.last(), true) }
    }
}
