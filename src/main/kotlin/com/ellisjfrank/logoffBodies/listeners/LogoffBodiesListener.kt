package com.ellisjfrank.logoffBodies.listeners

import com.ellisjfrank.logoffBodies.LogoffBodies
import com.ellisjfrank.logoffBodies.npc.NpcManager
import org.bukkit.entity.Mannequin
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.slf4j.LoggerFactory

class LogoffBodiesListener: Listener {
    private val logger = LoggerFactory.getLogger(LogoffBodies::class.simpleName)

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        NpcManager.replaceNpcWithPlayer(event.player)
        NpcManager.killPlayerIfNeeded(event.player)
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        NpcManager.replacePlayerWithNpc(event.player)
    }

    @EventHandler
    fun onEntityDeath(event: EntityDeathEvent) {
        if (event.entity !is Mannequin) {
            return
        }

        NpcManager.onNpcDeath(event.entity.uniqueId)
    }
}