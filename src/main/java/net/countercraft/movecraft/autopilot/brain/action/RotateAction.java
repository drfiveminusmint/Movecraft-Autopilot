package net.countercraft.movecraft.autopilot.brain.action;

import net.countercraft.movecraft.MovecraftRotation;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;

public class RotateAction implements Action {
    private final MovecraftRotation rotation;
    private final AutoCraft craft;
    private int repeatCount = 0;

    public RotateAction(AutoCraft craft, MovecraftRotation rotation) {
        this.craft = craft;
        this.rotation = rotation;
    }

    public RotateAction(AutoCraft craft, MovecraftRotation rotation, int repeatCount) {
        this(craft, rotation);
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
        // horrible hack: this needs to count as a subcraft or asyncManager will silently fail it
        // TODO get this fixed in Movecraft
        craft.rotate(rotation, craft.getHitBox().getMidPoint(), true);
        return 5;
    }
}
