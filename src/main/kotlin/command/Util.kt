package command

import game.Role
import io.papermc.paper.command.brigadier.CommandSourceStack
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import plugin

private val mm = MiniMessage.miniMessage()

fun CommandSender.msg(text: String) = sendMessage(mm.deserialize(plugin.config.prefix + text))

/** Runs [block] and sends its result; a failed require/check from Game is shown to the sender as an error. */
fun CommandSourceStack.reply(block: () -> String) {
    try {
        sender.msg("<green>" + block())
    } catch (e: RuntimeException) {
        if (e !is IllegalArgumentException && e !is IllegalStateException) throw e
        sender.msg("<red>" + mm.escapeTags(e.message ?: "Something went wrong"))
    }
}

fun CommandSourceStack.player() = sender as? Player ?: error("Only players can do that")
fun game() = plugin.game ?: error("No game is running. Use /botc create")
fun CommandSourceStack.storytellerGame() =
    game().also { check(it.storyteller == player().uniqueId) { "Only the Storyteller can do that" } }
/** The role's name as configured in role-names, or its normal name. */
val Role.label get() = plugin.config.roleNames[this] ?: displayName
