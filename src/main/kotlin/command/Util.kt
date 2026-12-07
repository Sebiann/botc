package command

import game.Game
import game.Phase
import game.Role
import game.Seat
import io.papermc.paper.command.brigadier.CommandSourceStack
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.inventory.Book
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.scoreboard.Criteria
import org.bukkit.scoreboard.DisplaySlot
import io.papermc.paper.scoreboard.numbers.NumberFormat
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BookMeta
import plugin

private val mm = MiniMessage.miniMessage()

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
    val shownDead = seats.filter { !it.alive && !(phase == Phase.NIGHT && it in diedTonight) }.toSet()
    // Dead players and the Storyteller are invisible; the shared team below draws them see-through to everyone in the game.
    val ghosts = seats.map { it.player to (it in shownDead) } + (storyteller to true)
    ghosts.forEach { (id, ghost) ->
        val p = Bukkit.getPlayer(id) ?: return@forEach
        if (ghost)
            p.addPotionEffect(PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false))
        else p.removePotionEffect(PotionEffectType.INVISIBILITY)
    }
    val pages = seatBook(shownDead).pages()
    (seats.map { it.player } + storyteller).forEach { id ->
        Bukkit.getPlayer(id)?.inventory?.forEach { item ->
            if (item.isSeatBook) item.editMeta(BookMeta::class.java) { it.pages(pages) }
        }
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
        inventory.contents.forEachIndexed { i, item -> if (item.isSeatBook) inventory.setItem(i, null) }
        inventory.contents.forEachIndexed { i, item -> if (item.isRolesBook) inventory.setItem(i, null) }
    }
}

const val SEAT_BOOK = "Seats"
const val ROLES_BOOK = "Roles"

// shortcut: matches by title, so a book a player signs as "Seats" also counts; tag it with a PDC key if that matters
val ItemStack?.isSeatBook get() = this?.type == Material.WRITTEN_BOOK &&
    (itemMeta as BookMeta).title()?.let(PlainTextComponentSerializer.plainText()::serialize) == SEAT_BOOK

val ItemStack?.isRolesBook get() = this?.type == Material.WRITTEN_BOOK &&
        (itemMeta as BookMeta).title()?.let(PlainTextComponentSerializer.plainText()::serialize) == ROLES_BOOK

fun Book.toItem() = ItemStack.of(Material.WRITTEN_BOOK).apply {
    editMeta(BookMeta::class.java) { it.title(title()); it.author(author()); it.pages(pages()) }
}

/** A book whose pages are MiniMessage strings. Use dark colours, because white and gray are unreadable on book paper. */
fun book(title: String, pages: List<String>) =
    Book.book(Component.text(title), Component.text("Storyteller"), pages.map(mm::deserialize))

/** One role per page. The longest ability (Fortune Teller) still fits on one page. */
fun roleBook() = book(ROLES_BOOK, Role.entries.map {
    "<bold>${it.label}</bold>\n<dark_gray>${it.type.name.lowercase()}</dark_gray>\n\n${it.ability}"
})

/** Seat numbers, 12 per page (a page holds about 14 lines). */
fun Game.seatBook(dead: Set<Seat> = emptySet()) = book(SEAT_BOOK, seats.mapIndexed { i, s ->
    val line = "${i + 1}. ${s.name}"
    if (s in dead) "<st>$line</st>" else line
}.chunked(12).map { it.joinToString("\n") })