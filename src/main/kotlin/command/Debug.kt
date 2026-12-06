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

@Suppress("unused", "unstableApiUsage")
@CommandContainer
class Debug {
    @Command("botc debug vote [players]")
    @CommandDescription("Replaces any game with one of fake players at day 1 and opens a vote on the first seat.")
    @Permission("gac.command.botc.debug")
    fun vote(css: CommandSourceStack, @Argument("players") @Default("8") @Range(min = "5", max = "15") players: Int) = css.reply {
        val game = Game(css.player().uniqueId)
        repeat(players) { game.lobby += UUID.randomUUID() }
        game.start()
        game.startDay()
        game.seats.last().apply { alive = false; ghostVote = false } // to check dead players without a vote are left out
        plugin.game = game
        val nominee = game.seats.first()
        game.nominate(game.seats[1], nominee)
        css.player().openVote(game, nominee)
        "Debug game with $players fake players. Last seat is dead without a ghost vote. More: /botc debug nominate <seat> <seat>"
    }

    @Command("botc debug nominate <nominator> <nominee>")
    @CommandDescription("Nominates by seat number (1 = first seat), so fake players can be nominated. Opens the vote.")
    @Permission("gac.command.botc.debug")
    fun nominate(css: CommandSourceStack, @Argument("nominator") nominator: Int, @Argument("nominee") nominee: Int) = css.reply {
        val game = css.storytellerGame()
        fun seat(n: Int) = game.seats.getOrNull(n - 1) ?: error("No seat $n; seats are 1–${game.seats.size}")
        val target = seat(nominee)
        game.nominate(seat(nominator), target)
        game.broadcast("<yellow>${seat(nominator).name} nominates ${target.name}. Raise your hands to vote.")
        css.player().openVote(game, target)
        "Seat $nominator nominated seat $nominee."
    }
}
