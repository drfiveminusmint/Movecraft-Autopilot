package net.countercraft.movecraft.autopilot.brain.action;

import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import org.bukkit.World;

public class TranslateAction implements Action {
    private final MovecraftLocation displacement;
    private final World world;
    private final AutoCraft craft;
    private int repeatCount = 0;

    public TranslateAction(AutoCraft craft, MovecraftLocation displacement, World world) {
        this.displacement = displacement;
        this.world = world;
        this.craft = craft;
    }

    public TranslateAction(AutoCraft craft,MovecraftLocation displacement, World world, int repeatCount) {
        this(craft, displacement, world);
        this.repeatCount = repeatCount;
    }

    @Override
    public int getRepeatCount() {
        return repeatCount;
    }
    @Override
    public void setRepeatCount(int repeatCount) {
        this.repeatCount = repeatCount;
    }

    @Override
    public int start() {
        this.repeatCount--;
        craft.translate(world, displacement.getX(), displacement.getY(), displacement.getZ());
        return craft.getTickCooldown();
    }
}
