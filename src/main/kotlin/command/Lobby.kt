package command

import game.Game
import game.Phase
import game.Setup
import io.papermc.paper.command.brigadier.CommandSourceStack
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.CommandDescription
import org.incendo.cloud.annotations.Permission
import org.incendo.cloud.annotations.processing.CommandContainer
import plugin

@Suppress("unused", "UnstableApiUsage")
@CommandContainer
class Lobby {
    @Command("botc create")
    @CommandDescription("Creates a game with you as the Storyteller.")
    @Permission("botc.command.create")
    fun create(css: CommandSourceStack) = css.reply {
        check(plugin.game.let { it == null || it.phase == Phase.ENDED }) { "A game is already running" }
        plugin.game = Game(css.player().uniqueId)
        "Game created. Players can now /botc join."
    }

    @Command("botc join")
    fun join(css: CommandSourceStack) = css.reply {
        val game = game()
        val id = css.player().uniqueId
        check(game.phase == Phase.LOBBY) { "The game has already started" }
        check(id != game.storyteller && id !in game.lobby) { "You're already in this game" }
        game.lobby += id
        Bukkit.getPlayer(game.storyteller)?.msg("${css.player().name} joined (${game.lobby.size} in the lobby).")
        "Joined. ${game.lobby.size} players in the lobby."
    }

    @Command("botc leave")
    fun leave(css: CommandSourceStack) = css.reply {
        val game = game()
        check(game.phase == Phase.LOBBY) { "You can't leave a game in progress" }
        check(game.lobby.remove(css.player().uniqueId)) { "You're not in the lobby" }
        Bukkit.getPlayer(game.storyteller)?.msg("${css.player().name} left (${game.lobby.size} in the lobby).")
        "Left the lobby."
    }

    @Command("botc joinall")
    @CommandDescription("Adds every online player to the lobby.")
    @Permission("botc.command.storyteller")
    fun joinAll(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        check(game.phase == Phase.LOBBY) { "The game has already started" }
        val added = Bukkit.getOnlinePlayers().filter { it.uniqueId != game.storyteller && it.uniqueId !in game.lobby }
        game.lobby += added.map { it.uniqueId }
        added.forEach { it.msg("You were added to the lobby.") }
        "Added ${added.size} players. ${game.lobby.size} players in the lobby."
    }

    @Command("botc start")
    @Permission("botc.command.storyteller")
    fun start(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        game.start()
        "Roles dealt to ${game.seats.size} players. Change them with /botc setrole, check with /botc grimoire, then /botc begin."
    }

    @Command("botc begin")
    @Permission("botc.command.storyteller")
    fun begin(css: CommandSourceStack) = css.reply {
        val game = css.storytellerGame()
        game.begin()
        // Everyone gets the role and seat books plus a blank one for notes; the Storyteller also gets the grimoire.
        val books = listOf(roleBook().toItem(), game.seatBook().toItem(), ItemStack.of(Material.WRITABLE_BOOK))
        css.player().inventory.addItem(*books.map { it.clone() }.toTypedArray(), game.grimoire().toItem(), clockItem())
        game.seats.forEach {
            val p = Bukkit.getPlayer(it.player) ?: return@forEach // offline or fake debug player
            p.msg(it.shownRole.reveal())
            p.inventory.addItem(*books.map { b -> b.clone() }.toTypedArray())
        }
        if (game.hasEvilInfo) sendEvilInfo(game)
        game.updateDisplays()
        val roles = game.seats.map { it.role }
        val (actual, expected) = Setup.actual(roles) to Setup.expected(roles)
        val note = if (actual == expected) "" else "\n<yellow>Note: $actual differs from the usual $expected."
        "Game started with ${game.seats.size} players. Night 1 begins.$note\n" + wakeOrder(game)
    }

    @Command("botc stop")
    @Permission("botc.command.storyteller")
    fun stop(css: CommandSourceStack) = css.reply {
        css.storytellerGame()
        plugin.game = null
        "Game stopped."
    }

    @Command("botc role")
    @CommandDescription("Shows your role again.")
    fun role(css: CommandSourceStack) = css.reply {
        val game = game()
        val seat = game.seat(css.player().uniqueId) ?: error("You're not in a game")
        check(game.phase != Phase.SETUP) { "Roles are still being set up" }
        seat.shownRole.reveal()
    }
}