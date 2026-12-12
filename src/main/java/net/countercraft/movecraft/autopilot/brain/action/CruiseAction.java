package net.countercraft.movecraft.autopilot.brain.action;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;

public class CruiseAction implements OngoingAction {
    private int repeatCount = 0;
    private boolean active = false;
    private CruiseDirection direction;
    private AutoCraft craft;

    public CruiseAction(AutoCraft craft, CruiseDirection direction) {
        this.direction = direction;
        this.craft = craft;
    }

    public CruiseAction(AutoCraft craft, CruiseDirection direction, int repeatCount) {
        this.direction = direction;
        this.craft = craft;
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
        craft.setCruising(true);
        craft.setCruiseDirection(direction);
        active = true;
        return craft.getTickCooldown();
    }

    @Override
    public void stop() {
        active = false;
        craft.setCruising(false);
    }

    @Override
    public boolean isActive() {
        return active;
    }
}
