package command

import game.Game
import game.Seat
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.input.DialogInput
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.`object`.ObjectContents
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import plugin

/** Records the nomination, announces it and opens the vote sheet for this Storyteller. */
fun Player.nominate(game: Game, nominator: Seat, nominee: Seat) {
    game.nominate(nominator, nominee)
    game.broadcast("<yellow>${nominator.name} nominates ${nominee.name}. Raise your hands to vote.")
    openVote(game, nominee)
}

/** Storyteller's vote sheet: a checkbox with a head per seat that can vote, then count. */
@Suppress("UnstableApiUsage")
fun Player.openVote(game: Game, nominee: Seat) {
    val voters = game.seats.withIndex().filter { it.value.canVote }
    val inputs = voters.map { (i, seat) ->
        val label = Component.text()
            .append(Component.`object`(ObjectContents.playerHead(seat.player)))
            .append(Component.text(" " + seat.name + if (seat.alive) "" else " (ghost vote)"))
            .build()
        DialogInput.bool("seat$i", label).build()
    }

    val count = DialogAction.customClick({ response, _ ->
        val raised = voters.filter { (i, _) -> response.getBoolean("seat$i") == true }.map { it.value }
        // Dialog callbacks may arrive off the main thread; game state is only touched on it.
        Bukkit.getScheduler().runTask(plugin, Runnable { reply { count(game, nominee, raised) } })
    }, ClickCallback.Options.builder().uses(1).build())

    showDialog(Dialog.create { factory ->
        factory.empty()
            .base(
                DialogBase.builder(Component.text("Votes on ${nominee.name}"))
                    .body(listOf(DialogBody.plainMessage(Component.text("Needs ${game.voteThreshold} votes.", NamedTextColor.GRAY))))
                    .inputs(inputs)
                    .build()
            )
            .type(
                DialogType.confirmation(
                    ActionButton.create(Component.text("Count votes", NamedTextColor.GREEN), null, 150, count),
                    ActionButton.create(Component.text("Cancel"), null, 150, null),
                )
            )
    })
}

private fun count(game: Game, nominee: Seat, raised: List<Seat>): String {
    game.vote(nominee, raised)
    val names = raised.joinToString { it.name }.ifEmpty { "nobody" }
    val block = game.onTheBlock?.let { "${it.name} is on the block." } ?: "Nobody is on the block."
    game.broadcast("<yellow>${raised.size} votes for ${nominee.name} ($names). $block")
    return "Votes counted."
}
