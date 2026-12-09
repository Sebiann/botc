package command

import io.papermc.paper.command.brigadier.CommandSourceStack
import logger
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.CommandDescription
import org.incendo.cloud.annotations.Permission
import org.incendo.cloud.annotations.processing.CommandContainer
import plugin
import java.util.logging.Level

@Suppress("unused", "UnstableApiUsage")
@CommandContainer
class Reload {
    @Command("botc reload")
    @CommandDescription("Reloads config.yml and bulbs.yml.")
    @Permission("botc.command.reload")
    fun reload(css: CommandSourceStack) {
        try {
            plugin.reloadConfig()
            css.sender.msg("<green>Configuration reloaded.")
        } catch (e: Exception) {
            css.sender.msg("<red>Failed to reload configuration: ${mm.escapeTags(e.message ?: e.toString())}")
            logger.log(Level.SEVERE, "Error reloading configuration", e)
        }
    }
}
