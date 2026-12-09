package game

import java.util.UUID
import kotlin.random.Random

enum class Phase { LOBBY, SETUP, NIGHT, DAY, ENDED }
enum class Winner(val label: String) { GOOD("Good"), EVIL("Evil") }

class Game(val storyteller: UUID) {
    val lobby = mutableListOf<UUID>()
    var seats: List<Seat> = emptyList(); private set
    var phase = Phase.LOBBY; private set
    var day = 0; private set
    var winner: Winner? = null; private set
    val diedTonight = mutableListOf<Seat>()

    // Each player may nominate once and be nominated once per day.
    private val nominators = mutableSetOf<Seat>()
    private val nominated = mutableSetOf<Seat>()
    var onTheBlock: Seat? = null; private set
    var votingOn: Seat? = null; private set
    private var topVotes = 0
    private var executed = false // One execution (or none) per day; voting is over once it happens.

    /** Seated players and the Storyteller. */
    val everyone get() = seats.map { it.player } + storyteller
    val alive get() = seats.count { it.alive }
    /** With 7+ players, evil players learn each other on the first night. */
    val hasEvilInfo get() = seats.size >= 7
    val voteThreshold get() = (alive + 1) / 2 // Majority of alive players, rounded up
    /** Votes the current nominee needs to go on the block: the threshold, and more than whoever is already there (a tie clears the block). */
    val votesNeeded get() = maxOf(voteThreshold, topVotes + 1)

    fun seat(player: UUID) = seats.firstOrNull { it.player == player }
    /** Seat numbers start at 1, as players and bulbs.yml count them. */
    fun seatNumber(seat: Seat) = seats.indexOf(seat) + 1
    fun seatAt(number: Int) = seats.getOrNull(number - 1)

    fun start(random: Random = Random) {
        check(phase == Phase.LOBBY) { "Game already started" }
        val deal = Setup.deal(lobby.size, random)
        seats = lobby.zip(deal.roles) { p, r -> Seat(p, r, if (r == Role.DRUNK) deal.drunkBelieves else null) }
        phase = Phase.SETUP
    }

    fun begin() {
        check(phase == Phase.SETUP) { "Game already begun" }
        check(seats.isNotEmpty()) { "No players to begin" }
        require(seats.none { it.role == Role.DRUNK && it.believes == null }) { "Drunk must have a fake role" }
        require(seats.none { it.role == Role.DRUNK && it.believes?.type != RoleType.TOWNSFOLK }) { "Drunk must believe they're a Townsfolk" }
        require(seats.count { it.role.type == RoleType.DEMON } == 1) { "There must be exactly one Demon" }

        val taken = seats.map { it.role } + seats.mapNotNull { it.believes }
        val dupes = taken.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        require(dupes.isEmpty()) { "Roles in play twice: ${dupes.joinToString { it.displayName }}" }
        phase = Phase.NIGHT
    }

    /** Seats to wake tonight, in order. The Drunk wakes as the role they believe they are. */
    fun nightOrder(): List<Seat> {
        val order = if (day == 0) Role.FIRST_NIGHT else Role.OTHER_NIGHTS
        // The dead have no ability, except the Ravenkeeper on the night it dies; the Storyteller skips old ones.
        return order.flatMap { r -> seats.filter { it.shownRole == r && (it.alive || r == Role.RAVENKEEPER) } }
    }

    fun startNight() {
        check(phase == Phase.DAY) { "Night can only follow a day" }
        phase = Phase.NIGHT
        // Poison lasts until the Poisoner picks again; Monk protection and the Butler's master only last one night.
        seats.forEach { it.reminders -= setOf(Reminder.POISONED, Reminder.PROTECTED, Reminder.BUTLER_MASTER) }
        diedTonight.clear()
        votingOn = null
    }

    fun startDay() {
        check(phase == Phase.NIGHT) { "Day can only follow a night" }
        phase = Phase.DAY
        day++
        nominators.clear(); nominated.clear(); onTheBlock = null; topVotes = 0; executed = false; votingOn = null
    }

    fun nominate(nominator: Seat, nominee: Seat) {
        check(phase == Phase.DAY) { "Nominations only happen during the day" }
        check(!executed) { "Today's execution already happened" }
        require(nominator.alive) { "Dead players can't nominate" }
        require(nominator !in nominators) { "You already nominated today" }
        require(nominee !in nominated) { "That player was already nominated today" }
        nominators += nominator
        nominated += nominee
        votingOn = nominee
    }

    /** Records the hands raised for [nominee]. Dead voters spend their ghost vote. */
    fun vote(nominee: Seat, voters: Collection<Seat>) {
        check(phase == Phase.DAY) { "Votes only happen during the day" }
        check(!executed) { "Today's execution already happened" }
        require(nominee in nominated) { "That player wasn't nominated" }
        require(voters.all { it.canVote }) { "A dead player without a ghost vote can't vote" }
        voters.filter { !it.alive }.forEach { it.ghostVote = false }
        val votes = voters.size
        when {
            votes < voteThreshold || votes < topVotes -> {}
            votes == topVotes -> onTheBlock = null // tie: nobody is executed
            else -> { onTheBlock = nominee; topVotes = votes }
        }
        votingOn = null
    }

    /** Executes whoever is on the block, if anyone. */
    fun execute(): Seat? {
        check(phase == Phase.DAY) { "Executions only happen during the day" }
        check(!executed) { "Today's execution already happened" }
        executed = true
        val seat = onTheBlock ?: return null
        onTheBlock = null
        if (seat.role == Role.SAINT && Reminder.POISONED !in seat.reminders) winner = Winner.EVIL
        kill(seat)
        return seat
    }

    /** Up to 3 good roles not in play (and not the Drunk's fake role) for the Demon to pretend to be. */
    fun bluffs(random: Random = Random) =
        Role.entries.filter { r -> r.type.good && seats.none { it.role == r || it.believes == r } }.shuffled(random).take(3)

    fun kill(seat: Seat) {
        check(phase == Phase.NIGHT || phase == Phase.DAY) { "Nobody can die outside the night or day" }
        check(phase != Phase.NIGHT || Reminder.PROTECTED !in seat.reminders) { "That player is protected" }
        if (!seat.alive) return
        val aliveBefore = alive
        seat.alive = false
        if (phase == Phase.NIGHT) diedTonight += seat
        if (seat.role.type == RoleType.DEMON && seats.none { it.alive && it.role.type == RoleType.DEMON }) {
            val sw = seats.firstOrNull { it.alive && it.role == Role.SCARLET_WOMAN && Reminder.POISONED !in it.reminders }
            if (sw != null && aliveBefore >= 5) sw.role = Role.IMP
        }
        checkWinner()
    }

    private fun checkWinner() {
        winner = winner ?: when {
            seats.none { it.alive && it.role.type == RoleType.DEMON } -> Winner.GOOD
            alive <= 2 -> Winner.EVIL
            else -> null
        }
        if (winner != null) phase = Phase.ENDED
    }
}