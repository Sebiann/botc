package event

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent
import command.isClock
import command.updateDisplays
import game.Phase
import config.bulbKey
import org.bukkit.block.data.type.CopperBulb
import plugin
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.inventory.EquipmentSlot

class PlayerEvents : Listener {
    @EventHandler
    fun onJoin(e: PlayerJoinEvent) { plugin.game?.updateDisplays() }

    // Dying in Minecraft clears potion effects, so dead players would lose their ghost look.
    @EventHandler
    fun onRespawn(e: PlayerPostRespawnEvent) { plugin.game?.updateDisplays() }

    @EventHandler
    fun onPlayerInteract(e: PlayerInteractEvent) {
        if (e.hand != EquipmentSlot.HAND) return
        if (e.action.isRightClick && e.item.isClock && plugin.game?.storyteller == e.player.uniqueId) {
            e.isCancelled = true
            e.player.performCommand(if (plugin.game?.phase == Phase.NIGHT) "botc day" else "botc night")
            return
        }
        if (e.action != Action.RIGHT_CLICK_BLOCK) return
        val block = e.clickedBlock ?: return
        val bulb = block.blockData as? CopperBulb ?: return
        val number = plugin.bulbs.seats.entries.find { it.value == block.bulbKey }?.key ?: return
        e.isCancelled = true
        val game = plugin.game ?: return
        val seat = game.seatAt(number) ?: return
        if (game.votingOn == null || !seat.canVote) return
        if (seat.player != e.player.uniqueId && e.player.uniqueId != game.storyteller) return
        bulb.isLit = !bulb.isLit
        block.setBlockData(bulb, false)
    }
}