package command

import config.bulbKey
import io.papermc.paper.command.brigadier.CommandSourceStack
import org.bukkit.block.data.type.CopperBulb
import org.incendo.cloud.annotation.specifier.Range
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.CommandDescription
import org.incendo.cloud.annotations.Permission
import org.incendo.cloud.annotations.processing.CommandContainer
import plugin

@Suppress("unused", "UnstableApiUsage")
@CommandContainer
class Bulb {
    @Command("botc bulb set <seat>")
    @CommandDescription("Saves the copper bulb you're looking at as the vote light for a seat.")
    @Permission("botc.command.bulb")
    fun set(css: CommandSourceStack, @Argument("seat") @Range(min = "1", max = "15") seat: Int) = css.reply {
        val block = css.player().getTargetBlockExact(5)
        require(block?.blockData is CopperBulb) { "Look at a copper bulb" }
        plugin.setBulb(seat, block!!)
        "Seat $seat's bulb is at ${block.bulbKey}."
    }

    @Command("botc bulb list")
    @CommandDescription("Shows where each seat's copper bulb is.")
    @Permission("botc.command.bulb")
    fun list(css: CommandSourceStack) = css.reply {
        val bulbs = plugin.bulbs.seats
        if (bulbs.isEmpty()) "No bulbs saved. Look at one and use /botc bulb set <seat>."
        else "Bulbs:\n" + bulbs.toSortedMap().entries.joinToString("\n") { (seat, at) -> "$seat. $at" }
    }
}
