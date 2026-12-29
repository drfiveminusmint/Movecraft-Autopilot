package net.countercraft.movecraft.autopilot.brain;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftRotation;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import net.countercraft.movecraft.autopilot.brain.action.OngoingAction;
import net.countercraft.movecraft.autopilot.brain.action.RotateAction;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import net.countercraft.movecraft.autopilot.util.DirectionUtils;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.events.CraftReleaseEvent;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BasicBrain implements CraftBrain {
    private final AutoCraft craft;
    private CraftPathfinder craftPathfinder;
    private CruiseDirection direction;
    private Pose goalPose;
    private Action action;
    private int AIWaitTicks = 0;

    public BasicBrain(@NotNull AutoCraft craft, CraftPathfinder craftPathfinder) {
        this.craft = craft;
        this.craftPathfinder = craftPathfinder;
        // detect which direction our craft is facing
        direction = DirectionUtils.getCraftFacing(craft);
        if (direction == CruiseDirection.NONE) {
            // failsafe
            direction = CruiseDirection.NORTH;
        }
        // initialize our goal to right where we are
        goalPose = new Pose(craft.getHitBox().getMidPoint(), direction);
    }


    @Override
    @Nullable
    public Action getAction() {
        return action;
    }

    @Override
    public Pose getGoal() {
        return goalPose;
    }

    @Override
    public void overrideGoal(Pose goal) {
        goalPose = goal;
        craftPathfinder.setGoal(goalPose, direction);
    }

    @Override
    public void onUpdate() {
        if (AIWaitTicks-- > 0) return;
        // check if we're in the right position, or if we're only off by a rotation
        if (goalPose.location().equals(craft.getHitBox().getMidPoint())) {
            if(goalPose.direction() == direction) {
                action = null; // do nothing
                AIWaitTicks = 30;
            } else if(direction.getRotated2D(MovecraftRotation.CLOCKWISE) == goalPose.direction()) {
                AIWaitTicks = 10;
                action = new RotateAction(craft, MovecraftRotation.CLOCKWISE);
            } else {
                AIWaitTicks = 10;
                action = new RotateAction(craft, MovecraftRotation.ANTICLOCKWISE);
            }
            return;
        }
        // we're not in the right position, so handle pathfinding
        if (action == null || action.getRepeatCount() <= 0)
            action = craftPathfinder.nextAction();
        if (action == null) {
            if (craftPathfinder.isPathFinished()) {
                craftPathfinder.setGoal(goalPose, direction);
            }
            AIWaitTicks = 10;
        }
    }

    public void setPathFinder(CraftPathfinder craftPathfinder) {this.craftPathfinder = craftPathfinder;}

    @Override
    public void onRotate(MovecraftRotation rotation) {
        direction = direction.getRotated2D(rotation);
    }

    @Override
    public void onTranslate() {
        if (action != null) {
            action.setRepeatCount(action.getRepeatCount() - 1);
            if (action.getRepeatCount() < 0 && action instanceof OngoingAction stoppableAction)
                stoppableAction.stop();
        }
    }

    // when we bonk, reevaluate our path
    @Override
    public void onCollide() {
        System.out.println("bonk!");
        if (action instanceof OngoingAction o)
        {
            o.setRepeatCount(0);
            o.stop();
        }
        action = null;
        craftPathfinder.recalculate();
    }

    @Override
    public void onAttacked(@NotNull Craft other) {

    }

    @Override
    public void onSink() {

    }

    @Override
    public void onSunkBy(@NotNull OfflinePlayer player) {

    }

    @Override
    public void onRelease(CraftReleaseEvent.Reason reason) {

    }
}
