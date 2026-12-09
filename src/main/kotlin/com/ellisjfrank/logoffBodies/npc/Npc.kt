package com.ellisjfrank.logoffBodies.npc

import com.destroystokyo.paper.profile.ProfileProperty
import com.ellisjfrank.logoffBodies.LogoffBodies
import io.papermc.paper.datacomponent.item.ResolvableProfile
import io.papermc.paper.persistence.PersistentDataKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.Mannequin
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.potion.PotionEffectType
import java.util.UUID

class Npc(
    private val mannequin: Mannequin,
    private val inventory: Array<ItemStack?>,
    // UUID of the player this NPC represents
    val playerUUID: UUID
) {
    val uuid = mannequin.uniqueId
    val name = mannequin.name

    fun startLifespanTimer(lifespanMillis: Long, onEndOfLifespan: () -> Unit) {
        CoroutineScope(Dispatchers.Default).launch {
            lifespanTimerJob(lifespanMillis, onEndOfLifespan)
        }
    }

    fun remove() {
        mannequin.remove()
    }

    fun dropInventory() {
        for (itemStack in inventory) {
            itemStack ?: continue

            val location = mannequin.location
            val world = location.world

            world.dropItem(
                location,
                itemStack,
            )
        }
    }

    fun replaceNpcWithPlayer(player: Player) {
        player.teleport(mannequin)
        player.setRotation(mannequin.location.rotation.pitch(), mannequin.location.rotation.yaw())
        player.health = mannequin.health

        player.clearActivePotionEffects()
        player.addPotionEffects(mannequin.activePotionEffects)

        remove()
    }

    private suspend fun lifespanTimerJob(lifespanMillis: Long, onEndOfLifespan: () -> Unit) {
        delay(lifespanMillis)
        val plugin = Bukkit.getPluginManager().getPlugin(LogoffBodies::class.simpleName!!)!!
        Bukkit.getScheduler().runTask(plugin) { _ ->
            onEndOfLifespan()
        }
    }

    companion object {
        fun ofPlayer(playerToCopy: Player): Npc {
            val world = playerToCopy.location.world

            val mannequin = world.spawnEntity(
                playerToCopy.location,
                EntityType.MANNEQUIN,
            ) as Mannequin

            mannequin.customName(playerToCopy.displayName())
            mannequin.isCustomNameVisible = true
            mannequin.description = null

            var texturesProperty: ProfileProperty? = null

            for (property in playerToCopy.playerProfile.properties) {
                if (property.name == "textures") {
                    texturesProperty = property
                }
            }

            if (texturesProperty != null) {
                val profile = ResolvableProfile
                    .resolvableProfile()
                    .addProperty(texturesProperty)
                    .build()

                mannequin.profile = profile
            }

            // Transfer all equipment to mannequin
            for (slot in EquipmentSlot.entries) {
                val playerItem = playerToCopy.equipment.getItem(slot)
                mannequin.equipment.setItem(slot, playerItem)
            }

            // Save inventory
            val inventory = playerToCopy.inventory.contents

            // Set mannequin health
            mannequin.health = playerToCopy.health

            // Set potion effects
            val effects = playerToCopy.activePotionEffects
            mannequin.addPotionEffects(effects)

            // Remove invisibility after setting potion effects
            mannequin.removePotionEffect(PotionEffectType.INVISIBILITY)

            // Marks the entity as created by this plugin, so that it can be deleted
            // if it becomes untracked prematurely (in case of a server crash)
            addPDCTag(mannequin)


            return Npc(
                mannequin,
                inventory,
                playerToCopy.uniqueId,
            )
        }

        fun isEntityNpc(entity: Entity): Boolean {
            return entity.persistentDataContainer.getOrDefault(
                getPDCKey(),
                PersistentDataType.BOOLEAN,
                false,
            )
        }

        private fun addPDCTag(mannequin: Mannequin) {
            mannequin.persistentDataContainer.set(
                getPDCKey(),
                PersistentDataType.BOOLEAN,
                true
            )
        }

        private fun getPDCKey(): NamespacedKey {
            val plugin = Bukkit.getPluginManager().getPlugin(LogoffBodies::class.simpleName!!)!!
            return NamespacedKey(plugin, "LogoffBodiesTag")
        }
    }
}