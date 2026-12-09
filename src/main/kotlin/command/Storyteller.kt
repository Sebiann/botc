package command

import game.Game
import game.Phase
import game.Reminder
import game.Role
import game.RoleType
import io.papermc.paper.command.brigadier.CommandSourceStack
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.incendo.cloud.annotation.specifier.Greedy
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.CommandDescription
import org.incendo.cloud.annotations.Permission
import org.incendo.cloud.annotations.processing.CommandContainer

@Suppress("unused", "UnstableApiUsage")
@CommandContainer
class Storyteller {
    @Command("botc night")
    @Permission("botc.command.storyteller")
    fun night(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        game.startNight()
        game.updateDisplays()
        game.broadcast("<dark_gray>Night ${game.day + 1} falls. Close your eyes.")
        wakeOrder(game)
    }

    @Command("botc day")
    @Permission("botc.command.storyteller")
    fun day(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        game.startDay()
        game.updateDisplays()
        val dead = game.diedTonight.joinToString { it.name }
        game.broadcast("<yellow>Day ${game.day} dawns. " + if (dead.isEmpty()) "Nobody died." else "$dead died.")
        "Day ${game.day} started."
    }

    @Command("botc kill <player>")
    @Permission("botc.command.storyteller")
    @CommandDescription("Kills a player. During the day it's announced at once, at night at dawn.")
    fun kill(css: CommandSourceStack, @Argument("player") target: Player) = css.reply {
        val game = css.storytellerGame()
        val seat = game.seatOf(target)
        val day = game.phase == Phase.DAY
        game.resolve { game.kill(seat) }
        if (day) game.broadcast("<red>${seat.name} died.")
        "${seat.name} is dead."
    }

    @Command("botc remind <player> <reminder>")
    @Permission("botc.command.storyteller")
    @CommandDescription("Toggles a reminder token, e.g. POISONED or PROTECTED.")
    fun remind(css: CommandSourceStack, @Argument("player") target: Player, @Argument("reminder") reminder: Reminder) = css.reply {
        val game = css.storytellerGame()
        val seat = game.seatOf(target)
        val added = seat.reminders.add(reminder)
        if (!added) seat.reminders -= reminder
        game.updateDisplays()
        if (added) "${seat.name} is now $reminder." else "Removed $reminder from ${seat.name}."
    }

    @Command("botc setrole <player> <role> [believes]")
    @Permission("botc.command.storyteller")
    @CommandDescription("Changes a player's role, e.g. when the Imp passes to a Minion. A Drunk believes [believes], or a random Townsfolk not in play.")
    fun setRole(
        css: CommandSourceStack,
        @Argument("player") target: Player,
        @Argument("role") role: Role,
        @Argument("believes") believes: Role?,
    ) = css.reply {
        val game = css.storytellerGame()
        val seat = game.seatOf(target)
        require(believes == null || role == Role.DRUNK) { "Only the Drunk believes they're another role" }
        require(believes == null || believes.type == RoleType.TOWNSFOLK) { "The Drunk must believe they're a Townsfolk" }
        val shown = if (role != Role.DRUNK) null else believes ?: Role.entries
            .filter { r -> r.type == RoleType.TOWNSFOLK && game.seats.none { it != seat && (it.role == r || it.believes == r) } }
            .random()
        // In setup the player isn't told yet; begin reveals the final role.
        if (game.phase == Phase.SETUP) { seat.role = role; seat.believes = shown }
        else game.resolve { seat.role = role; seat.believes = shown }
        "${seat.name} is now the ${role.label}" + (shown?.let { " (thinks ${it.label})" } ?: "") + "."
    }

    @Command("botc tell <player> <message>")
    @Permission("botc.command.storyteller")
    @CommandDescription("Privately tells a player something, e.g. their night information.")
    fun tell(css: CommandSourceStack, @Argument("player") target: Player, @Argument("message") @Greedy message: String) = css.reply {
        css.storytellerGame().seatOf(target)
        target.msg("<light_purple>Storyteller: </light_purple>$message")
        "Told ${target.name}."
    }

    @Command("botc nominate <nominator> <nominee>")
    @Permission("botc.command.storyteller")
    @CommandDescription("Records a nomination and turns every seat's bulb off for the vote.")
    fun nominate(css: CommandSourceStack, @Argument("nominator") nominator: Player, @Argument("nominee") nominee: Player) = css.reply {
        val game = css.storytellerGame()
        css.player().nominate(game, game.seatOf(nominator), game.seatOf(nominee))
        "Players light their bulbs to vote. Use /botc count when they're done."
    }

    @Command("botc count")
    @Permission("botc.command.storyteller")
    @CommandDescription("Counts the lit bulbs as votes for the current nomination.")
    fun count(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        val nominee = game.votingOn ?: error("No vote is open")
        count(game, nominee, game.seats.filter { it.canVote && it.bulbLit(game) })
    }

    @Command("botc execute")
    @Permission("botc.command.storyteller")
    @CommandDescription("Executes whoever is on the block.")
    fun execute(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        game.resolve {
            val text = game.execute()?.let { "${it.name} was executed." } ?: "Nobody was executed."
            game.broadcast("<red>$text") // inside resolve, so it comes before any winner announcement
            text
        }
    }

    @Command("botc grimoire")
    @Permission("botc.command.storyteller")
    fun grimoire(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        "Grimoire:\n" + game.seats.mapIndexed { i, s -> s.grimoireLine(i) }.joinToString("\n")
    }

    @Command("botc order")
    @Permission("botc.command.storyteller")
    @CommandDescription("Shows who to wake tonight, in order.")
    fun order(css: CommandSourceStack) = css.reply { wakeOrder(css.storytellerGame()) }

    @Command("botc book roles")
    fun roles(css: CommandSourceStack) = css.reply { css.player().openBook(roleBook()); "Opened the role book." }

    @Command("botc book roles give")
    fun rolesGive(css: CommandSourceStack) = css.reply { css.player().inventory.addItem(roleBook().toItem()); "Gave the role book." }

    @Command("botc book seats")
    fun seats(css: CommandSourceStack) = css.reply { css.player().openBook(game().seatBook()); "Opened the seat book." }

    @Command("botc book seats give")
    fun seatsGive(css: CommandSourceStack) = css.reply { css.player().inventory.addItem(game().seatBook().toItem()); "Gave the seat book." }
}

fun wakeOrder(game: Game): String {
    val evil = if (game.day == 0 && game.hasEvilInfo) "Minion info, Demon info, " else ""
    return "Wake order: $evil" + game.nightOrder().joinToString { "${it.shownRole.label} (${it.name})" }
}

/** First night, 7+ players: evil players learn each other; the Demon also gets 3 bluffs. */
fun sendEvilInfo(game: Game) {
    val minions = game.seats.filter { it.role.type == RoleType.MINION }
    val demon = game.seats.first { it.role.type == RoleType.DEMON }
    val bluffs = game.bluffs()
    val labels = bluffs.joinToString { it.label }
    minions.forEach { Bukkit.getPlayer(it.player)?.msg("Your Demon is <red>${demon.name}</red>. Minions: ${minions.joinToString { m -> m.name }}") }
    Bukkit.getPlayer(demon.player)?.msg("Your Minions: <red>${minions.joinToString { it.name }}</red>. Bluffs: <gold>$labels</gold>")
    Bukkit.getPlayer(demon.player)?.inventory?.addItem(bluffBook(bluffs).toItem())
    Bukkit.getPlayer(game.storyteller)?.msg("Demon bluffs: $labels")
}
