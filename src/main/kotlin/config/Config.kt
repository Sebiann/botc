package config

import game.Role
import org.spongepowered.configurate.objectmapping.ConfigSerializable

@ConfigSerializable
data class Config(
    /** MiniMessage prefix put in front of plugin messages. */
    val prefix: String = "<gray>[<red>BotC</red>]</gray> ",
    /** Custom display names per role; roles not listed use their normal name. */
    val roleNames: Map<Role, String> = emptyMap(),
    /** Custom ability text per role; roles not listed use the official wording. */
    val roleAbilities: Map<Role, String> = emptyMap(),
)
