package command

import io.papermc.paper.command.brigadier.CommandSourceStack
import logger
import net.kyori.adventure.text.minimessage.MiniMessage
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.CommandDescription
import org.incendo.cloud.annotations.Permission
import org.incendo.cloud.annotations.processing.CommandContainer
import plugin
import java.util.logging.Level

@Suppress("unused", "unstableApiUsage")
@CommandContainer
class Reload {
    @Command("botc reload")
    @CommandDescription("Reloads config.yml.")
    @Permission("gac.command.botc.reload")
    fun reload(css: CommandSourceStack) {
        val mm = MiniMessage.miniMessage()
        try {
            plugin.reloadConfig()
            css.sender.sendMessage(mm.deserialize("${plugin.config.prefix}<green>Configuration reloaded."))
        } catch (e: Exception) {
            css.sender.sendMessage(mm.deserialize("<red>Failed to reload configuration: ${mm.escapeTags(e.message ?: e.toString())}"))
            logger.log(Level.SEVERE, "Error reloading configuration", e)
        }
    }
}
