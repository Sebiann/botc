package game

import java.util.UUID

/** Reminder tokens the Storyteller places on a seat. */
enum class Reminder { POISONED, PROTECTED, RED_HERRING, BUTLER_MASTER, ABILITY_USED }

class Seat(val player: UUID, var role: Role, val believes: Role? = null) {
    var alive = true
    var ghostVote = true
    val reminders = mutableSetOf<Reminder>()

    /** The role the player was told they are; only differs for the Drunk. */
    val shownRole get() = believes ?: role
    val good get() = role.type.good
    val canVote get() = alive || ghostVote
}