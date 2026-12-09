package command

import config.bulbBlock
import game.Game
import game.Seat
import org.bukkit.block.Block
import org.bukkit.block.data.type.CopperBulb
import plugin

/** Records the nomination, turns every bulb off and announces it. */
fun Game.openNomination(nominator: Seat, nominee: Seat) {
    nominate(nominator, nominee)
    bulbsOff()
    broadcast("<yellow>${nominator.name} nominates ${nominee.name}. Light your bulbs to vote. Needs $votesNeeded.")
}

/** Records [raised] as the votes for [nominee], turns every bulb off and announces the result. */
fun Game.countVotes(nominee: Seat, raised: List<Seat>): String {
    vote(nominee, raised)
    bulbsOff()
    val names = raised.joinToString { it.name }.ifEmpty { "nobody" }
    val block = onTheBlock?.let { "${it.name} is on the block." } ?: "Nobody is on the block."
    broadcast("<yellow>${raised.size} votes for ${nominee.name} ($names). $block")
    return "Votes counted."
}

fun Game.bulbOf(seat: Seat): Block? {
    val key = plugin.bulbs.seats[seatNumber(seat)] ?: return null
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
