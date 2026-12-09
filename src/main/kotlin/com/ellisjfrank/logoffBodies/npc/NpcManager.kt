package com.ellisjfrank.logoffBodies.npc

import com.ellisjfrank.logoffBodies.LogoffBodies
import org.bukkit.Bukkit
import org.bukkit.Chunk
import org.bukkit.World
import org.bukkit.entity.Mannequin
import org.bukkit.entity.Player
import org.slf4j.LoggerFactory
import java.util.UUID

object NpcManager {
    private val logger = LoggerFactory.getLogger(LogoffBodies::class.simpleName)
    // Map of mannequin uuid to their Npc object
    private val trackedNpcs = mutableMapOf<UUID, Npc>()
    var npcLifespanMillis: Long = 60_000

    fun replacePlayerWithNpc(player: Player) {
        logger.info("Adding log-off body")

        // doesn't let player get added if
        if (trackedNpcs.values.firstOrNull { npc -> npc.playerUUID == player.uniqueId } != null) {
            logger.warn("Tried to add a log-off body that already exists (did not get added)")
            return
        }

        val npc = Npc.ofPlayer(player)

        npc.startLifespanTimer(
            npcLifespanMillis,
            onEndOfLifespan = {
                removeNpc(npc)
            }
        )

        trackedNpcs[npc.uuid] = npc
    }

    fun replaceNpcWithPlayer(player: Player) {
        val npc = trackedNpcs.values.firstOrNull { npc -> player.uniqueId == npc.playerUUID }
            ?: return

        logger.info("replacing npc of player with name ${player.name}")

        npc.replaceNpcWithPlayer(player)
        cleanupPlayerNPCs(player)
    }

    fun onNpcDeath(npcUUID: UUID) {
        val npc = trackedNpcs[npcUUID] ?: return
        DeadPlayersStore.addPlayer(npc.playerUUID)

        npc.dropInventory()

        trackedNpcs.remove(npcUUID)
    }

    fun killPlayerIfNeeded(player: Player) {
        if (!wasPlayerKilled(player.uniqueId)) return

        player.inventory.clear()
        player.kill()
        DeadPlayersStore.removePlayer(player.uniqueId)
    }

    fun removeAllNpcs() {
        for (npc in trackedNpcs.values) {
            removeNpc(npc)
        }
    }

    // Clears npcs that were made by this plugin but might not be tracked
    // If the server crashes while log off bodies are present, they will come back untracked after the server restarts
    // and never be cleared, leading to a potential duping exploit
    fun clearLeftoverNpcsInChunk(chunk: Chunk) {
        var entitiesRemoved = 0
        for (entity in chunk.entities) {
            if (entity is Mannequin) {
                // continue if this npc is tracked
                val mannequin = entity
                if (trackedNpcs.containsKey(mannequin.uniqueId)) {
                    continue
                }

                if (Npc.isEntityNpc(entity)) {
                    entitiesRemoved++
                    entity.remove()
                }
            }
        }

        if (entitiesRemoved > 0) {
            logger.warn("There were leftover Log-off bodies that got cleared")
        }
    }

    // removes all npcs of this player. Theoretically there should only be one, but this is safer
    private fun cleanupPlayerNPCs(player: Player) {
        for (npc in trackedNpcs.values) {
            if ( player.uniqueId == npc.playerUUID ) {
                removeNpc(npc)
            }
        }
    }

    private fun wasPlayerKilled(playerUUID: UUID): Boolean {
        return DeadPlayersStore.hasPlayerUUID(playerUUID)
    }

    private fun removeNpc(npc: Npc) {
        logger.info("Removed log-off body")

        npc.remove()
        trackedNpcs.remove(npc.uuid)
    }
}