package game

enum class RoleType(val good: Boolean) {
    TOWNSFOLK(true),
    OUTSIDER(true),
    MINION(false),
    DEMON(false)
}

enum class Role(val type: RoleType) {
    // Townsfolk
    WASHERWOMAN(RoleType.TOWNSFOLK),
    LIBRARIAN(RoleType.TOWNSFOLK),
    INVESTIGATOR(RoleType.TOWNSFOLK),
    CHEF(RoleType.TOWNSFOLK),
    EMPATH(RoleType.TOWNSFOLK),
    FORTUNE_TELLER(RoleType.TOWNSFOLK),
    UNDERTAKER(RoleType.TOWNSFOLK),
    MONK(RoleType.TOWNSFOLK),
    RAVENKEEPER(RoleType.TOWNSFOLK),
    VIRGIN(RoleType.TOWNSFOLK),
    SLAYER(RoleType.TOWNSFOLK),
    SOLDIER(RoleType.TOWNSFOLK),
    MAYOR(RoleType.TOWNSFOLK),
    // Outsiders
    BUTLER(RoleType.OUTSIDER),
    DRUNK(RoleType.OUTSIDER),
    RECLUSE(RoleType.OUTSIDER),
    SAINT(RoleType.OUTSIDER),
    // Minions
    POISONER(RoleType.MINION),
    SPY(RoleType.MINION),
    SCARLET_WOMAN(RoleType.MINION),
    BARON(RoleType.MINION),
    // Demon
    IMP(RoleType.DEMON);

    val displayName get() = name.lowercase().split('_').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }

    companion object {
        // Order the Storyteller wakes roles in; roles not listed don't wake that night.
        val FIRST_NIGHT = listOf(POISONER, SPY, WASHERWOMAN, LIBRARIAN, INVESTIGATOR, CHEF, EMPATH, FORTUNE_TELLER, BUTLER)
        val OTHER_NIGHTS = listOf(POISONER, MONK, SCARLET_WOMAN, IMP, RAVENKEEPER, EMPATH, FORTUNE_TELLER, UNDERTAKER, BUTLER, SPY)
    }
}