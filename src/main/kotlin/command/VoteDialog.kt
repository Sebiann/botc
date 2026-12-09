package command

import config.bulbBlock
import game.Game
import game.Seat
import org.bukkit.block.Block
import org.bukkit.block.data.type.CopperBulb
import org.bukkit.entity.Player
import plugin

/** Records the nomination, turns every bulb off and announces it. */
fun Player.nominate(game: Game, nominator: Seat, nominee: Seat) {
    game.nominate(nominator, nominee)
    game.bulbsOff()
    // TODO: make vote threshold look at other people on the block
    game.broadcast("<yellow>${nominator.name} nominates ${nominee.name}. Light your bulbs to vote. Needs ${game.voteThreshold}.")
}

fun count(game: Game, nominee: Seat, raised: List<Seat>): String {
    game.vote(nominee, raised)
    game.bulbsOff()
    val names = raised.joinToString { it.name }.ifEmpty { "nobody" }
    val block = game.onTheBlock?.let { "${it.name} is on the block." } ?: "Nobody is on the block."
    game.broadcast("<yellow>${raised.size} votes for ${nominee.name} ($names). $block")
    return "Votes counted."
}

fun Game.bulbOf(seat: Seat): Block? {
    val number = seats.indexOf(seat) + 1
    val key = plugin.bulbs.seats[number] ?: return null
    val block = bulbBlock(key) ?: return null
    return if (block.blockData is CopperBulb) block else null
}

fun Seat.bulbLit(game: Game): Boolean = (game.bulbOf(this)?.blockData as? CopperBulb)?.isLit == true
/** Turns every seat's bulb off. */
fun Game.bulbsOff() = seats.forEach { seat ->
    val block = bulbOf(seat) ?: return@forEach
    val bulb = block.blockData as CopperBulb
    bulb.isLit = false
    block.setBlockData(bulb, false)
}