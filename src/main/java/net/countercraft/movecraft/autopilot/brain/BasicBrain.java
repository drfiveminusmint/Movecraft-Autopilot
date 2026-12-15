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
    private PathFinder pathFinder;
    private CruiseDirection direction;
    private Pose goalPose;
    private Action action;
    private int AIWaitTicks = 0;

    public BasicBrain(@NotNull AutoCraft craft, PathFinder pathFinder) {
        this.craft = craft;
        this.pathFinder = pathFinder;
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
        pathFinder.setGoal(goalPose, direction);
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
            action = pathFinder.nextAction();
        if (action == null) {
            if (pathFinder.isPathFinished()) {
                pathFinder.setGoal(goalPose, direction);
            }
            AIWaitTicks = 10;
        }
    }

    public void setPathFinder(PathFinder pathFinder) {this.pathFinder = pathFinder;}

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

    @Override
    public void onCollide() {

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
