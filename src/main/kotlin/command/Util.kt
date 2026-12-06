package command

import game.Game
import game.Role
import game.Seat
import io.papermc.paper.command.brigadier.CommandSourceStack
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.Bukkit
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
val Seat.name get() = Bukkit.getOfflinePlayer(player).name ?: player.toString()
fun Game.seatOf(p: Player) = seat(p.uniqueId) ?: error("${p.name} isn't playing")
fun Game.broadcast(text: String) = (seats.map { it.player } + storyteller).forEach { Bukkit.getPlayer(it)?.msg(text) }

/** Runs [action], then tells anyone whose role changed (e.g. Scarlet Woman → Imp) and announces a winner. */
fun Game.resolve(action: () -> Unit) {
    val before = seats.map { it.role }
    action()
    seats.forEachIndexed { i, s -> if (s.role != before[i]) Bukkit.getPlayer(s.player)?.msg("You are now the <gold>${s.role.label}</gold>.") }
    winner?.let { broadcast("<gold>${it.name.lowercase().replaceFirstChar(Char::uppercase)} wins!") }
}
