package command

import game.Game
import io.papermc.paper.command.brigadier.CommandSourceStack
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.CommandDescription
import org.incendo.cloud.annotations.Default
import org.incendo.cloud.annotations.Permission
import org.incendo.cloud.annotations.processing.CommandContainer
import org.incendo.cloud.annotation.specifier.Range
import plugin
import java.util.UUID

@Suppress("unused", "UnstableApiUsage")
@CommandContainer
class Debug {
    @Command("botc debug vote [players]")
    @CommandDescription("Replaces any game with one of fake players at day 1 and opens a vote on the first seat.")
    @Permission("botc.command.debug")
    fun vote(css: CommandSourceStack, @Argument("players") @Default("8") @Range(min = "5", max = "15") players: Int) = css.reply {
        val game = Game(css.player().uniqueId)
        repeat(players) { game.lobby += UUID.randomUUID() }
        game.start()
        game.begin()
        game.startDay()
        game.seats.last().apply { alive = false; ghostVote = false } // to check dead players without a vote are left out
        plugin.game = game
        css.player().nominate(game, game.seats[1], game.seats.first())
        "Debug game with $players fake players. Last seat is dead without a ghost vote. More: /botc debug nominate <seat> <seat>"
    }

    @Command("botc debug nominate <nominator> <nominee>")
    @CommandDescription("Nominates by seat number (1 = first seat), so fake players can be nominated. Opens the vote.")
    @Permission("botc.command.debug")
    fun nominate(css: CommandSourceStack, @Argument("nominator") nominator: Int, @Argument("nominee") nominee: Int) = css.reply {
        val game = css.storytellerGame()
        fun seat(n: Int) = game.seats.getOrNull(n - 1) ?: error("No seat $n; seats are 1–${game.seats.size}")
        css.player().nominate(game, seat(nominator), seat(nominee))
        "Seat $nominator nominated seat $nominee."
    }
}
