package net.countercraft.movecraft.autopilot.event;

import net.countercraft.movecraft.autopilot.MovecraftAutopilot;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import net.countercraft.movecraft.autopilot.craft.NPCManager;
import net.countercraft.movecraft.combat.MovecraftCombat;
import net.countercraft.movecraft.combat.features.tracking.DamageRecord;
import net.countercraft.movecraft.combat.features.tracking.DamageTracking;
import net.countercraft.movecraft.combat.features.tracking.events.CraftDamagedByEvent;
import net.countercraft.movecraft.combat.features.tracking.events.CraftSunkByEvent;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.CraftManager;
import net.countercraft.movecraft.events.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.logging.Level;

public class AutoCraftListener implements Listener {
    @EventHandler
    public void onCraftCollide(CraftCollisionEvent event) {
        if (event.getCraft() instanceof AutoCraft autoCraft)
            autoCraft.getBrain().onCollide();
    }

    @EventHandler
    public void onCraftSink(CraftSinkEvent event) {
        if(event.getCraft() instanceof AutoCraft autoCraft)
            autoCraft.getBrain().onSink();
    }

    @EventHandler
    public void onCraftSunkBy(CraftSunkByEvent event) {
        if(event.getCraft() instanceof AutoCraft autoCraft) {
            if (event.getLastRecord() != null && event.getLastRecord().getCause() != null)
                autoCraft.getBrain().onSunkBy(event.getLastRecord().getCause());
        }
    }

    //TODO detect NPCs damaging each other
    @EventHandler
    public void onCraftDamaged(CraftDamagedByEvent event) {
        if (event.getCraft() instanceof AutoCraft autoCraft) {
            DamageRecord record = event.getDamageRecord();
            if (record != null) {
                if (CraftManager.getInstance().getCraftByPlayer(record.getCause().getPlayer()) != null)
                    autoCraft.getBrain().onAttacked(CraftManager.getInstance().getCraftByPlayer(record.getCause().getPlayer()));
            }
        }
    }

    @EventHandler
    public void onCraftRelease(CraftReleaseEvent event) {
        if (event.getCraft() instanceof AutoCraft autoCraft) {
            autoCraft.getBrain().onRelease(event.getReason());
            NPCManager.getInstance().removeNPC(autoCraft);
        }
    }

    @EventHandler
    public void onCraftRotate(CraftRotateEvent event) {
        if (event.getCraft() instanceof AutoCraft autoCraft)
            autoCraft.getBrain().onRotate(event.getRotation());
        MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "Rotate Detected!");
    }

    @EventHandler
    public void onCraftTranslate(CraftTranslateEvent event) {
        if (event.getCraft() instanceof AutoCraft autoCraft)
            autoCraft.getBrain().onTranslate();
        MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "Translate Detected!");
    }
}
