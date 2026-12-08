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

val mm: MiniMessage = MiniMessage.miniMessage()

fun CommandSender.msg(text: String) = sendMessage(mm.deserialize(plugin.config.prefix + text))

/** Runs [block] and sends its result; a failed require/check from Game is shown to the sender as an error. */
fun CommandSender.reply(block: () -> String) {
    try {
        msg("<green>" + block())
    } catch (e: RuntimeException) {
        if (e !is IllegalArgumentException && e !is IllegalStateException) throw e
        msg("<red>" + mm.escapeTags(e.message ?: "Something went wrong"))
    }
}

fun CommandSourceStack.reply(block: () -> String) = sender.reply(block)

fun CommandSourceStack.player() = sender as? Player ?: error("Only players can do that")
fun game() = plugin.game ?: error("No game is running. Use /botc create")
fun CommandSourceStack.storytellerGame() =
    game().also { check(it.storyteller == player().uniqueId) { "Only the Storyteller can do that" } }
/** The role's name as configured in role-names, or its normal name. */
val Role.label get() = plugin.config.roleNames[this] ?: displayName
/** The role's ability as configured in role-abilities, or the official wording. */
val Role.ability get() = plugin.config.roleAbilities[this] ?: abilityText
/** Tells a player which role they have and what it does. */
fun Role.reveal() = "You are the <gold>$label</gold>.\n<gray>$ability"
val Seat.name get() = Bukkit.getOfflinePlayer(player).name ?: player.toString().take(8) // fake debug players have no name
fun Game.seatOf(p: Player) = seat(p.uniqueId) ?: error("${p.name} isn't playing")
fun Game.broadcast(text: String) = everyone.forEach { Bukkit.getPlayer(it)?.msg(text) }

/** Runs [action], then tells anyone whose role changed (e.g. Scarlet Woman → Imp) and announces a winner. */
fun <T> Game.resolve(action: () -> T): T {
    val before = seats.map { it.shownRole } // the Drunk must never learn their true role
    val result = action()
    seats.forEachIndexed { i, s -> if (s.shownRole != before[i]) Bukkit.getPlayer(s.player)?.msg("You are now the <gold>${s.shownRole.label}</gold>.") }
    updateDisplays()
    winner?.let { broadcast("<gold>${it.name.lowercase().replaceFirstChar(Char::uppercase)} wins!") }
    return result
}
