package com.ellisjfrank.logoffBodies.npc

import com.ellisjfrank.logoffBodies.LogoffBodies
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.UUID
import kotlin.uuid.toKotlinUuid

// A persistent store of players to be killed
object DeadPlayersStore {

    fun addPlayer(playerUUID: UUID) {
        val players = getPlayers().toMutableList()
        val uuidString = playerUUID.toKotlinUuid().toHexString()
        players.add(uuidString)
        updatePlayers(players)
    }

    fun removePlayer(playerUUID: UUID) {
        val players = getPlayers().toMutableList()
        val uuidString = playerUUID.toKotlinUuid().toHexString()
        players.remove(uuidString)
        updatePlayers(players)
    }

    fun getPlayers(): List<String> {
        val players = getPdc().getOrDefault(
            getKey(),
            PersistentDataType.LIST.listTypeFrom(
                PersistentDataType.STRING
            ),
            listOf()
        )

        return players
    }

    fun hasPlayerUUID(uuid: UUID): Boolean {
        val uuidString = uuid.toKotlinUuid().toHexString()
        return getPlayers().contains(uuidString)
    }

    private fun updatePlayers(players: List<String>) {
        getPdc().set(
            getKey(),
            PersistentDataType.LIST.listTypeFrom(
                PersistentDataType.STRING
            ),
            players
        )
    }

    private fun getPdc(): PersistentDataContainer {
        // Might cause issues if the first world changes
        val world = Bukkit.getServer().worlds.first()
        return world.persistentDataContainer
    }

    private fun getKey(): NamespacedKey {
        val plugin = Bukkit.getPluginManager().getPlugin(LogoffBodies::class.simpleName!!)!!
        return NamespacedKey(plugin, "players-to-kill")
    }
}