package game

enum class RoleType(val good: Boolean) {
    TOWNSFOLK(true),
    OUTSIDER(true),
    MINION(false),
    DEMON(false)
}

/** [abilityText] is the official English wording; use `Role.ability` in messages so config overrides apply. */
enum class Role(val type: RoleType, val abilityText: String) {
    // Townsfolk
    WASHERWOMAN(RoleType.TOWNSFOLK,
        "You start knowing that 1 of 2 players is a particular Townsfolk."),
    LIBRARIAN(RoleType.TOWNSFOLK,
        "You start knowing that 1 of 2 players is a particular Outsider. (Or that zero are in play.)"),
    INVESTIGATOR(RoleType.TOWNSFOLK,
        "You start knowing that 1 of 2 players is a particular Minion."),
    CHEF(RoleType.TOWNSFOLK,
        "You start knowing how many pairs of evil players there are."),
    EMPATH(RoleType.TOWNSFOLK,
        "Each night, you learn how many of your 2 alive neighbours are evil."),
    FORTUNE_TELLER(RoleType.TOWNSFOLK,
        "Each night, choose 2 players: you learn if either is a Demon. There is a good player that registers as a Demon to you."),
    UNDERTAKER(RoleType.TOWNSFOLK,
        "Each night*, you learn which character died by execution today."),
    MONK(RoleType.TOWNSFOLK,
        "Each night*, choose a player (not yourself): they are safe from the Demon tonight."),
    RAVENKEEPER(RoleType.TOWNSFOLK,
        "If you die at night, you are woken to choose a player: you learn their character."),
    VIRGIN(RoleType.TOWNSFOLK,
        "The 1st time you are nominated, if the nominator is a Townsfolk, they are executed immediately."),
    SLAYER(RoleType.TOWNSFOLK,
        "Once per game, during the day, publicly choose a player: if they are the Demon, they die."),
    SOLDIER(RoleType.TOWNSFOLK,
        "You are safe from the Demon."),
    MAYOR(RoleType.TOWNSFOLK,
        "If only 3 players live & no execution occurs, your team wins. If you die at night, another player might die instead."),
    // Outsiders
    BUTLER(RoleType.OUTSIDER,
        "Each night, choose a player (not yourself): tomorrow, you may only vote if they are voting too."),
    DRUNK(RoleType.OUTSIDER,
        "You do not know you are the Drunk. You think you are a Townsfolk character, but you are not."),
    RECLUSE(RoleType.OUTSIDER,
        "You might register as evil & as a Minion or Demon, even if dead."),
    SAINT(RoleType.OUTSIDER,
        "If you die by execution, your team loses."),
    // Minions
    POISONER(RoleType.MINION,
        "Each night, choose a player: they are poisoned tonight and tomorrow day."),
    SPY(RoleType.MINION,
        "Each night, you see the Grimoire. You might register as good & as a Townsfolk or Outsider, even if dead."),
    SCARLET_WOMAN(RoleType.MINION,
        "If there are 5 or more players alive & the Demon dies, you become the Demon."),
    BARON(RoleType.MINION,
        "There are extra Outsiders in play. [+2 Outsiders]"),
    // Demon
    IMP(RoleType.DEMON,
        "Each night*, choose a player: they die. If you kill yourself this way, a Minion becomes the Imp.");

    val displayName get() = name.lowercase().split('_').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }

    companion object {
        // Order the Storyteller wakes roles in; roles not listed don't wake that night.
        val FIRST_NIGHT = listOf(POISONER, SPY, WASHERWOMAN, LIBRARIAN, INVESTIGATOR, CHEF, EMPATH, FORTUNE_TELLER, BUTLER)
        val OTHER_NIGHTS = listOf(POISONER, MONK, SCARLET_WOMAN, IMP, RAVENKEEPER, EMPATH, FORTUNE_TELLER, UNDERTAKER, BUTLER, SPY)
    }
}