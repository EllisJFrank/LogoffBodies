package com.ellisjfrank.logoffBodies.listeners

import com.ellisjfrank.logoffBodies.LogoffBodies
import com.ellisjfrank.logoffBodies.npc.Npc
import com.ellisjfrank.logoffBodies.npc.NpcManager
import net.minecraft.util.profiling.jfr.event.WorldLoadFinishedEvent
import org.bukkit.entity.Mannequin
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.world.ChunkLoadEvent
import org.bukkit.event.world.WorldLoadEvent
import org.bukkit.plugin.PluginLoadOrder
import org.slf4j.LoggerFactory

class LogoffBodiesListener: Listener {
    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        NpcManager.replaceNpcWithPlayer(event.player)
        NpcManager.killPlayerIfNeeded(event.player)
    }

    // This is a safety check to remove any leftover NPCs that didn't get removed properly
    // (if the server crashes for example)
    // If a NPC becomes untracked but is not removed, that would be a potential duping exploit
    @EventHandler
    fun onChunkLoad(event: ChunkLoadEvent) {
        NpcManager.clearLeftoverNpcsInChunk(event.chunk)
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