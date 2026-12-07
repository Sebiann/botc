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
        try {
            plugin.reloadConfig()
            css.sender.msg("<green>Configuration reloaded.")
        } catch (e: Exception) {
            css.sender.msg("<red>Failed to reload configuration: ${MiniMessage.miniMessage().escapeTags(e.message ?: e.toString())}")
            logger.log(Level.SEVERE, "Error reloading configuration", e)
        }
    }
}
