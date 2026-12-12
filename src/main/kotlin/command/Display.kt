package command

import game.Game
import game.Phase
import io.papermc.paper.scoreboard.numbers.NumberFormat
import org.bukkit.Bukkit
import plugin
import org.bukkit.inventory.meta.BookMeta
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.scoreboard.Criteria
import org.bukkit.scoreboard.DisplaySlot
import org.bukkit.scoreboard.Team

/**
 * Shows each player their role, the day and who's alive in the sidebar (the Storyteller gets the same without a role),
 * and makes their sky match the phase.
 */
fun Game.updateDisplays() {
    if (phase == Phase.LOBBY || phase == Phase.SETUP) return
    val time = when (phase) {
        Phase.NIGHT -> "<dark_gray>Night ${day + 1}"
        Phase.DAY -> "<yellow>Day $day"
        else -> "<gray>Game over"
    }
    // Night deaths stay secret until dawn.
    val shownAlive = alive + if (phase == Phase.NIGHT) diedTonight.size else 0
    val aliveLine = "Alive: <green>$shownAlive</green>/${seats.size}"
    val shownDead = seats.filter { !it.alive && !(phase == Phase.NIGHT && it in diedTonight) }.toSet()
    val pages = seatBook(shownDead).pages()
    val grimoirePages = grimoire().pages()
    val names = everyone.mapNotNull { Bukkit.getOfflinePlayer(it).name }
    Bukkit.getPlayer(storyteller)?.inventory?.forEach { item ->
        if (item.bookTitle == GRIMOIRE) item.editMeta(BookMeta::class.java) { it.pages(grimoirePages) }
    }
    everyone.forEach { id ->
        val player = Bukkit.getPlayer(id) ?: return@forEach
        val seat = seat(id)
        // Dead players are invisible; the shared team below draws them see-through to everyone in the game.
        if (seat in shownDead)
            player.addPotionEffect(PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false))
        else player.removePotionEffect(PotionEffectType.INVISIBILITY)

        player.inventory.forEach { item ->
            if (item.bookTitle == SEAT_BOOK) item.editMeta(BookMeta::class.java) { it.pages(pages) }
        }

        val role = seat?.let { "Role: <gold>${it.shownRole.label}" } ?: "<light_purple>Storyteller"
        val board = Bukkit.getScoreboardManager().newScoreboard
        val obj = board.registerNewObjective("botc", Criteria.DUMMY, mm.deserialize("<red><bold>BotC"))
        obj.displaySlot = DisplaySlot.SIDEBAR
        obj.numberFormat(NumberFormat.blank())
        board.registerNewTeam("botc").apply {
            setCanSeeFriendlyInvisibles(true)
            addEntries(names)
            // Players' eyes are closed at night: no nametags for them, but the Storyteller still sees everyone's.
            if (phase == Phase.NIGHT && seat != null) setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER)
        }
        val lines = listOf(role, time, aliveLine)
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

/** At night, hides other players from each seated player beyond the configured distance; shows everyone otherwise. */
fun Game.updateNightSight() {
    val players = everyone.mapNotNull(Bukkit::getPlayer)
    val range = plugin.config.nightSight
    for (viewer in players) for (other in players) {
        if (viewer == other) continue
        val near = viewer.world == other.world && viewer.location.distance(other.location) <= range
        if (phase != Phase.NIGHT || viewer.uniqueId == storyteller || near) viewer.showPlayer(plugin, other)
        else viewer.hidePlayer(plugin, other)
    }
}

fun Game.clearDisplays() = everyone.forEach {
    Bukkit.getPlayer(it)?.apply {
        everyone.mapNotNull(Bukkit::getPlayer).forEach { other -> showPlayer(plugin, other) }
        scoreboard = Bukkit.getScoreboardManager().mainScoreboard; resetPlayerTime(); removePotionEffect(PotionEffectType.INVISIBILITY)
        inventory.contents.forEachIndexed { i, item -> if (item.bookTitle in BOOK_TITLES || item.isClock) inventory.setItem(i, null) }
    }
}
