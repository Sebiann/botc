package game

import game.Role.*
import java.util.UUID
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class GameTest {
    /** A started game whose seats have exactly [roles], in order, ready for day 1. */
    private fun game(vararg roles: Role): Game {
        val game = Game(UUID.randomUUID())
        repeat(roles.size) { game.lobby += UUID.randomUUID() }
        game.start(Random(0))
        game.seats.forEachIndexed { i, seat -> seat.role = roles[i] }
        game.begin()
        game.startDay()
        return game
    }

    private val Game.s get() = seats

    @Test
    fun nightCantStartFromLobby() {
        val g = Game(UUID.randomUUID())
        assertFailsWith<IllegalStateException> { g.startNight() }
        assertEquals(Phase.LOBBY, g.phase)
    }

    @Test
    fun beginNeedsExactlyOneDemon() {
        val g = Game(UUID.randomUUID())
        repeat(5) { g.lobby += UUID.randomUUID() }
        g.start(Random(0))
        g.seats.forEachIndexed { i, s -> s.role = listOf(CHEF, EMPATH, MONK, SOLDIER, MAYOR)[i]; s.believes = null }
        assertFailsWith<IllegalArgumentException> { g.begin() }
        assertEquals(Phase.SETUP, g.phase)
        g.seats[0].role = IMP
        g.begin()
        assertEquals(Phase.NIGHT, g.phase)
    }

    @Test
    fun tiedVoteLeavesNobodyOnTheBlock() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH, MONK, SOLDIER) // 7 alive: threshold 4
        g.nominate(g.s[0], g.s[1]); g.vote(g.s[1], g.s.take(4))
        assertEquals(g.s[1], g.onTheBlock)

        g.nominate(g.s[2], g.s[3]); g.vote(g.s[3], g.s.take(4))
        assertNull(g.onTheBlock)

        g.nominate(g.s[4], g.s[5]); g.vote(g.s[5], g.s.take(5)) // beats the tie
        assertEquals(g.s[5], g.onTheBlock)
    }

    @Test
    fun votesNeededRisesAboveWhoeverIsOnTheBlock() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH, MONK, SOLDIER) // 7 alive: threshold 4
        assertEquals(4, g.votesNeeded)
        g.nominate(g.s[0], g.s[1]); g.vote(g.s[1], g.s.take(5))
        assertEquals(6, g.votesNeeded) // 5 would only tie
    }

    @Test
    fun voteIsOpenFromNominationUntilCountedOrNightfall() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH)
        assertNull(g.votingOn)
        g.nominate(g.s[0], g.s[1])
        assertEquals(g.s[1], g.votingOn)
        g.vote(g.s[1], emptyList())
        assertNull(g.votingOn)

        g.nominate(g.s[2], g.s[3]) // never counted
        g.startNight()
        assertNull(g.votingOn)
    }

    @Test
    fun onlyOneExecutionPerDay() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH, MONK, SOLDIER)
        g.nominate(g.s[0], g.s[2]); g.vote(g.s[2], g.s.take(4))
        assertEquals(g.s[2], g.execute())
        assertNull(g.onTheBlock)
        assertFailsWith<IllegalStateException> { g.execute() }
        assertFailsWith<IllegalStateException> { g.nominate(g.s[1], g.s[3]) }
        g.startNight(); g.startDay()
        g.nominate(g.s[1], g.s[3]) // new day, allowed again
    }

    @Test
    fun voteBelowThresholdDoesNothing() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH) // threshold 3
        g.nominate(g.s[0], g.s[1]); g.vote(g.s[1], g.s.take(2))
        assertNull(g.onTheBlock)
    }

    @Test
    fun deadVoterSpendsGhostVote() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH, MONK)
        g.kill(g.s[5])
        g.nominate(g.s[0], g.s[1]); g.vote(g.s[1], listOf(g.s[5]))
        assertFalse(g.s[5].ghostVote)
        g.nominate(g.s[2], g.s[3])
        assertFailsWith<IllegalArgumentException> { g.vote(g.s[3], listOf(g.s[5])) }
    }

    @Test
    fun scarletWomanBecomesImpWithFiveAlive() {
        val g = game(IMP, SCARLET_WOMAN, WASHERWOMAN, CHEF, EMPATH)
        g.kill(g.s[0])
        assertEquals(IMP, g.s[1].role)
        assertNull(g.winner)
    }

    @Test
    fun scarletWomanDoesNothingWithFourAlive() {
        val g = game(IMP, SCARLET_WOMAN, WASHERWOMAN, CHEF, EMPATH)
        g.kill(g.s[4])
        g.kill(g.s[0])
        assertEquals(SCARLET_WOMAN, g.s[1].role)
        assertEquals(Winner.GOOD, g.winner)
        assertEquals(Phase.ENDED, g.phase)
    }

    @Test
    fun executedSaintLosesForGood() {
        val g = game(IMP, POISONER, SAINT, WASHERWOMAN, CHEF)
        g.nominate(g.s[0], g.s[2]); g.vote(g.s[2], g.s.take(3))
        g.execute()
        assertEquals(Winner.EVIL, g.winner)
    }

    @Test
    fun executedPoisonedSaintDoesNothing() {
        val g = game(IMP, POISONER, SAINT, WASHERWOMAN, CHEF)
        g.s[2].reminders += Reminder.POISONED
        g.nominate(g.s[0], g.s[2]); g.vote(g.s[2], g.s.take(3))
        g.execute()
        assertNull(g.winner)
    }

    @Test
    fun noVotingAtNight() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH)
        g.nominate(g.s[0], g.s[1])
        g.startNight()
        assertFailsWith<IllegalStateException> { g.vote(g.s[1], g.s.take(3)) }
    }

    @Test
    fun evilWinsWithTwoAlive() {
        val g = game(IMP, POISONER, WASHERWOMAN, CHEF, EMPATH)
        g.kill(g.s[2]); g.kill(g.s[3])
        assertNull(g.winner)
        g.kill(g.s[4])
        assertEquals(Winner.EVIL, g.winner)
    }
}
