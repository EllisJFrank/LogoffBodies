package com.ellisjfrank.logoffBodies.npc

import com.ellisjfrank.logoffBodies.LogoffBodies
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.slf4j.LoggerFactory
import java.util.UUID

const val NPC_LIFESPAN_MILLIS: Long = 60_000

object NpcManager {
    private val logger = LoggerFactory.getLogger(LogoffBodies::class.simpleName)
    // Map of mannequin uuid to their Npc object
    private val trackedNpcs = mutableMapOf<UUID, Npc>()

    fun replacePlayerWithNpc(player: Player) {
        logger.info("Adding NPC")

        val npc = Npc.ofPlayer(player)

        npc.startLifespanTimer(
            NPC_LIFESPAN_MILLIS,
            onEndOfLifespan = {
                removeNpc(npc)
            }
        )

        logger.info("got npc name: ${npc.uuid}")

        trackedNpcs[npc.uuid] = npc
    }

    fun replaceNpcWithPlayer(player: Player) {
        logger.info("Removing npc of player with name ${player.name}")
        val npc = trackedNpcs.values.firstOrNull { npc -> player.name == npc.name }
            ?: return
        npc.replaceNpcWithPlayer(player)
        removeNpc(npc)
    }

    fun onNpcDeath(npcUUID: UUID) {
        val npc = trackedNpcs[npcUUID] ?: return
        DeadPlayersStore.addPlayer(npc.playerUUID)

        npc.dropInventory()

        trackedNpcs.remove(npcUUID)
    }

    fun killPlayerIfNeeded(player: Player) {
        // TODO: teleport player to location of npc death before killing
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
    fun clearLeftoverNpcs() {
        val server = Bukkit.getServer()
        for (world in server.worlds) {
            for (entity in world.entities) {
                if (Npc.isEntityNpc(entity)) {
                    entity.remove()
                }
            }
        }
    }

    private fun wasPlayerKilled(playerUUID: UUID): Boolean {
        return DeadPlayersStore.hasPlayerUUID(playerUUID)
    }

    private fun removeNpc(npc: Npc) {
        logger.info("Removed Npc")

        npc.remove()
        trackedNpcs.remove(npc.uuid)
    }
}