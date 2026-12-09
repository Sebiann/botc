package config

import org.bukkit.Bukkit
import org.bukkit.block.Block
import org.spongepowered.configurate.objectmapping.ConfigSerializable

/** The copper bulb in front of each seat, saved to bulbs.yml. */
@ConfigSerializable
data class Bulbs(
    /** Seat number (1 = first seat) to "world x y z". */
    val seats: Map<Int, String> = emptyMap(),
)

/** Where a bulb is, as saved in bulbs.yml. Block coordinates only, so it matches whichever way the player faced. */
val Block.bulbKey get() = "${world.name} $x $y $z"

/** The block a saved key points at, or null if its world isn't loaded. */
fun bulbBlock(key: String): Block? {
    val (world, x, y, z) = key.split(' ')
    return Bukkit.getWorld(world)?.getBlockAt(x.toInt(), y.toInt(), z.toInt())
}
