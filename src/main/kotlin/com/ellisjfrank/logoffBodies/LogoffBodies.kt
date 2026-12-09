package com.ellisjfrank.logoffBodies

import com.ellisjfrank.logoffBodies.listeners.LogoffBodiesListener
import com.ellisjfrank.logoffBodies.npc.NpcManager
import org.bukkit.plugin.java.JavaPlugin

class LogoffBodies : JavaPlugin() {

    override fun onEnable() {
        NpcManager.clearLeftoverNpcs()
        this.server.pluginManager.registerEvents(LogoffBodiesListener(), this)
    }

    override fun onDisable() {
        NpcManager.removeAllNpcs()
    }
}
