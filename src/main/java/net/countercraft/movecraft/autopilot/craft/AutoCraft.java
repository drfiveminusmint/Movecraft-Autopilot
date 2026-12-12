package net.countercraft.movecraft.autopilot.craft;

import net.countercraft.movecraft.autopilot.brain.CraftBrain;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import net.countercraft.movecraft.autopilot.brain.action.OngoingAction;
import net.countercraft.movecraft.autopilot.weapon.Weapon;
import net.countercraft.movecraft.craft.BaseCraft;
import net.countercraft.movecraft.craft.type.CraftType;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

public class AutoCraft extends BaseCraft {
    private CraftBrain brain;
    private int actionCooldown;
    private OngoingAction ongoingAction;
    private final ArrayList<Weapon> weapons = new ArrayList<>();
    public AutoCraft(@NotNull CraftType type, @NotNull World world) {
        super(type, world);
        // TODO: Detect Weapons
    }

    public CraftBrain getBrain() {
        return brain;
    }
    public void setBrain(CraftBrain brain) { this.brain = brain; }

    public int getActionCooldown() { return actionCooldown;}
    public OngoingAction getOngoingAction() { return ongoingAction; }
    public void decActionCoolown() { actionCooldown--; }

    public boolean doAction(Action action) {
        if (actionCooldown > 0 || (ongoingAction != null && ongoingAction.isActive())) return false;
        actionCooldown = action.start();
        if (action instanceof OngoingAction o) {
            ongoingAction = o;
        }
        return true;
    }
}
