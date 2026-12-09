package com.ellisjfrank.logoffBodies.npc

import com.destroystokyo.paper.profile.ProfileProperty
import com.ellisjfrank.logoffBodies.LogoffBodies
import io.papermc.paper.datacomponent.item.ResolvableProfile
import io.papermc.paper.persistence.PersistentDataKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import org.slf4j.LoggerFactory
import java.util.UUID

class Npc(
    private val mannequin: Mannequin,
    private val inventory: Array<ItemStack?>,
    // UUID of the player this NPC represents
    val playerUUID: UUID
) {
    val uuid = mannequin.uniqueId
    val name = mannequin.name
    val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun startLifespanTimer(lifespanMillis: Long, onEndOfLifespan: () -> Unit) {
        scope.launch {
            lifespanTimerJob(lifespanMillis, onEndOfLifespan)
        }
    }

    fun remove() {
        scope.cancel()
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

    private suspend fun lifespanTimerJob(lifespanMillis: Long, onEndOfLifespan: () -> Unit) = coroutineScope {
        delay(lifespanMillis)
        ensureActive()
        val plugin = Bukkit.getPluginManager().getPlugin(LogoffBodies::class.simpleName!!)!!
        Bukkit.getServer().scheduler.getMainThreadExecutor(plugin).execute(onEndOfLifespan)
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

            // This property is to mark the entity as having been created by this plugin
            // If the npc becomes untracked, clearLeftoverNpcsInChunk will recognize it by this tag and clear it
            val logoffBodiesProperty = ProfileProperty("LogoffBodies", "true")

            if (texturesProperty != null) {
                val profile = ResolvableProfile
                    .resolvableProfile()
                    .addProperty(texturesProperty)
                    .addProperty(logoffBodiesProperty)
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


            return Npc(
                mannequin,
                inventory,
                playerToCopy.uniqueId,
            )
        }

        fun isEntityNpc(entity: Entity): Boolean {
            if (entity !is Mannequin) {
                return false
            }

            val mannequin: Mannequin = entity

            val logOffBodiesProperty = mannequin
                .profile
                .properties()
                .firstOrNull { property -> property.name == "LogoffBodies" && property.value == "true" }

            return logOffBodiesProperty != null
        }
    }
}