package config

import org.spongepowered.configurate.objectmapping.ConfigSerializable

@ConfigSerializable
data class Config(
    /** MiniMessage prefix put in front of plugin messages. */
    val prefix: String = "<gray>[<red>BotC</red>]</gray> ",
)
