package com.ellisjfrank.logoffBodies

import com.ellisjfrank.logoffBodies.listeners.LogoffBodiesListener
import com.ellisjfrank.logoffBodies.npc.Npc
import com.ellisjfrank.logoffBodies.npc.NpcManager
import org.bukkit.plugin.java.JavaPlugin

class LogoffBodies : JavaPlugin() {

    override fun onEnable() {
        saveDefaultConfig()
        val config = config
        val npcLifespan = config.getLong("root.logoff-body-lifespan")
        NpcManager.npcLifespanMillis = npcLifespan * 1000

        this.server.pluginManager.registerEvents(LogoffBodiesListener(), this)
    }

    override fun onDisable() {
        NpcManager.removeAllNpcs()
    }
}
