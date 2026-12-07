package game

import game.RoleType.*
import kotlin.random.Random

data class Counts(val townsfolk: Int, val outsiders: Int, val minions: Int, val demons: Int)

/** The roles in play, already shuffled so they can be zipped with the seats. */
data class Deal(val roles: List<Role>, val drunkBelieves: Role?)

object Setup {
    // Official Trouble Brewing role counts for 5–15 players; index = players - 5.
    private val TABLE = listOf(
        Counts(3, 0, 1, 1),
        Counts(3, 1, 1, 1),
        Counts(5, 0, 1, 1),
        Counts(5, 1, 1, 1),
        Counts(5, 2, 1, 1),
        Counts(7, 0, 2, 1),
        Counts(7, 1, 2, 1),
        Counts(7, 2, 2, 1),
        Counts(9, 0, 3, 1),
        Counts(9, 1, 3, 1),
        Counts(9, 2, 3, 1),
    )

    fun counts(players: Int): Counts {
        require(players in 5..15) { "Trouble Brewing needs 5–15 players, got $players" }
        return TABLE[players - 5]
    }

    /** The official counts for [roles], with the Baron's 2 extra Outsiders. */
    fun expected(roles: List<Role>): Counts {
        val c = counts(roles.size)
        val baron = if (Role.BARON in roles) 2 else 0
        return c.copy(townsfolk = c.townsfolk - baron, outsiders = c.outsiders + baron)
    }

    fun actual(roles: List<Role>) = roles.groupingBy { it.type }.eachCount().let {
        Counts(it[TOWNSFOLK] ?: 0, it[OUTSIDER] ?: 0, it[MINION] ?: 0, it[DEMON] ?: 0)
    }

    fun deal(players: Int, random: Random = Random): Deal {
        val c = counts(players)
        fun pick(type: RoleType, n: Int) = Role.entries.filter { it.type == type }.shuffled(random).take(n)

        val minions = pick(MINION, c.minions)
        val baron = if (Role.BARON in minions) 2 else 0 // Baron: 2 Townsfolk become Outsiders
        val outsiders = pick(OUTSIDER, c.outsiders + baron)
        val townsfolk = pick(TOWNSFOLK, c.townsfolk - baron)
        val demons = pick(DEMON, c.demons)

        // The Drunk is told they're a Townsfolk that isn't in play.
        val drunkBelieves = if (Role.DRUNK in outsiders)
            Role.entries.filter { it.type == TOWNSFOLK && it !in townsfolk }.random(random) else null

        return Deal((townsfolk + outsiders + minions + demons).shuffled(random), drunkBelieves)
    }
}