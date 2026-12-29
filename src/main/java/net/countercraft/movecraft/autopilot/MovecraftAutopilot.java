package net.countercraft.movecraft.autopilot;

import de.bsommerfeld.pathetic.bukkit.PatheticBukkit;
import net.countercraft.movecraft.autopilot.command.ComeHereCommand;
import net.countercraft.movecraft.autopilot.command.PilotNPCCommand;
import net.countercraft.movecraft.autopilot.craft.NPCManager;
import net.countercraft.movecraft.autopilot.event.AutoCraftListener;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class MovecraftAutopilot extends JavaPlugin {
    private static MovecraftAutopilot instance;

    @Override
    public void onEnable() {
        // Startup Pathetic
        PatheticBukkit.initialize(this);
        instance = this;
        NPCManager.init();
        NPCManager.getInstance().runTaskTimer(this, 0, 1);
        Bukkit.getServer().getPluginManager().registerEvents(new AutoCraftListener(), this);
        getCommand("pilotnpc").setExecutor(new PilotNPCCommand());
        getCommand("comehere").setExecutor(new ComeHereCommand());
    }

    @Override
    public void onDisable() {
        // Shutdown Pathetic to avoid a memory leak
        PatheticBukkit.shutdown();
    }

    public static MovecraftAutopilot getInstance() {
        return instance;
    }
}
