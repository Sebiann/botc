package game

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class SetupTest {
    @Test
    fun dealsValidSetups() = repeat(200) { seed ->
        for (n in 5..15) {
            val d = Setup.deal(n, Random(seed))
            assertEquals(n, d.roles.size)
            assertEquals(n, d.roles.toSet().size) // no duplicates
            assertEquals(1, d.roles.count { it.type == RoleType.DEMON })
            assertEquals(Role.DRUNK in d.roles, d.drunkBelieves != null)
            assertEquals(Setup.expected(d.roles), Setup.actual(d.roles)) // also checks the Baron adjustment
        }
    }
}
