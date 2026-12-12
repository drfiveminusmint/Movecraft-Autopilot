package net.countercraft.movecraft.autopilot.craft;

import net.countercraft.movecraft.autopilot.MovecraftAutopilot;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.logging.Level;

public class NPCManager extends BukkitRunnable {
    private HashSet<AutoCraft> NPCs = new HashSet<>();
    private static NPCManager instance;
    public static void init() {
        instance = new NPCManager();
    }
    public static NPCManager getInstance() {return instance;}

    public HashSet<AutoCraft> getNPCs() {
        return NPCs;
    }

    public void addNPC(AutoCraft npc) {
        NPCs.add(npc);
    }

    public void removeNPC(AutoCraft npc) {
        NPCs.remove(npc);
    }

    @Override
    public void run() {
        for(AutoCraft npc : NPCs) {
            if (npc.getActionCooldown() > 0) {
                npc.decActionCoolown();
                continue;
            }
            if (npc.getOngoingAction() != null) {
                if (npc.getOngoingAction().isActive())
                    continue;
            }
            npc.getBrain().onUpdate();
            Action action = npc.getBrain().getAction();
            if (action != null) {
                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "Acting with type " + action.getClass().getSimpleName());
                npc.doAction(action);
            }

        }
    }
}
