package command

import game.Game
import game.Phase
import game.Role
import game.Seat
import io.papermc.paper.command.brigadier.CommandSourceStack
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.scoreboard.Criteria
import org.bukkit.scoreboard.DisplaySlot
import io.papermc.paper.scoreboard.numbers.NumberFormat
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
/** The role's ability as configured in role-abilities, or the official wording. */
val Role.ability get() = plugin.config.roleAbilities[this] ?: abilityText
/** Tells a player which role they have and what it does. */
fun Role.reveal() = "You are the <gold>$label</gold>.\n<gray>$ability"
val Seat.name get() = Bukkit.getOfflinePlayer(player).name ?: player.toString().take(8) // fake debug players have no name
fun Game.seatOf(p: Player) = seat(p.uniqueId) ?: error("${p.name} isn't playing")
fun Game.broadcast(text: String) = (seats.map { it.player } + storyteller).forEach { Bukkit.getPlayer(it)?.msg(text) }

/** Runs [action], then tells anyone whose role changed (e.g. Scarlet Woman → Imp) and announces a winner. */
fun Game.resolve(action: () -> Unit) {
    val before = seats.map { it.role }
    action()
    seats.forEachIndexed { i, s -> if (s.role != before[i]) Bukkit.getPlayer(s.player)?.msg("You are now the <gold>${s.role.label}</gold>.") }
    updateDisplays()
    winner?.let { broadcast("<gold>${it.name.lowercase().replaceFirstChar(Char::uppercase)} wins!") }
}

/**
 * Shows each player their role, the day and who's alive in the sidebar (the Storyteller gets the same without a role),
 * and makes their sky match the phase.
 */
fun Game.updateDisplays() {
    if (phase == Phase.LOBBY) return
    val time = when (phase) {
        Phase.NIGHT -> "<dark_gray>Night ${day + 1}"
        Phase.DAY -> "<yellow>Day $day"
        else -> "<gray>Game over"
    }
    // Night deaths stay secret until dawn.
    val shownAlive = alive + if (phase == Phase.NIGHT) diedTonight.size else 0
    val alive = "Alive: <green>$shownAlive</green>/${seats.size}"
    // Dead players and the Storyteller are invisible; the shared team below draws them see-through to everyone in the game.
    val ghosts = seats.map { it.player to (!it.alive && !(phase == Phase.NIGHT && it in diedTonight)) } + (storyteller to true)
    ghosts.forEach { (id, ghost) ->
        val p = Bukkit.getPlayer(id) ?: return@forEach
        if (ghost)
            p.addPotionEffect(PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false))
        else p.removePotionEffect(PotionEffectType.INVISIBILITY)
    }
    (seats.map { it.player to "Role: <gold>${it.shownRole.label}" } + (storyteller to "<light_purple>Storyteller")).forEach { (id, role) ->
        val player = Bukkit.getPlayer(id) ?: return@forEach
        val board = Bukkit.getScoreboardManager().newScoreboard
        val obj = board.registerNewObjective("botc", Criteria.DUMMY, mm.deserialize("<red><bold>BotC"))
        obj.displaySlot = DisplaySlot.SIDEBAR
        obj.numberFormat(NumberFormat.blank())
        board.registerNewTeam("botc").apply {
            setCanSeeFriendlyInvisibles(true)
            (seats.map { it.player } + storyteller).forEach { id -> Bukkit.getOfflinePlayer(id).name?.let(::addEntry) }
        }
        val lines = listOf(role, time, alive)
        lines.forEachIndexed { i, line ->
            obj.getScore("line$i").apply { score = lines.size - i; customName(mm.deserialize(line)) } // higher score shows on top
        }
        player.scoreboard = board
        // Per-player time, so the world's own clock and non-players are untouched.
        when (phase) {
            Phase.NIGHT -> player.setPlayerTime(18000, false) // midnight
            Phase.DAY -> player.setPlayerTime(6000, false) // noon
            else -> player.resetPlayerTime()
        }
    }
}

fun Game.clearDisplays() = (seats.map { it.player } + storyteller).forEach {
    Bukkit.getPlayer(it)?.apply {
        scoreboard = Bukkit.getScoreboardManager().mainScoreboard; resetPlayerTime(); removePotionEffect(PotionEffectType.INVISIBILITY)
    }
}
