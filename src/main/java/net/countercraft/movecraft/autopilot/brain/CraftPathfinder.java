package net.countercraft.movecraft.autopilot.brain;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import org.jetbrains.annotations.Nullable;

public interface CraftPathfinder {
    public void setGoal(Pose goal, CruiseDirection startingDirection);
    public void recalculate();
    @Nullable
    public Action nextAction();
    public boolean isPathFinished();
}
