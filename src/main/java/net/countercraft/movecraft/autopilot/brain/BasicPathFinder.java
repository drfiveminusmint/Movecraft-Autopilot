package net.countercraft.movecraft.autopilot.brain;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.MovecraftRotation;
import net.countercraft.movecraft.autopilot.MovecraftAutopilot;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import net.countercraft.movecraft.autopilot.brain.action.CruiseAction;
import net.countercraft.movecraft.autopilot.brain.action.RotateAction;
import net.countercraft.movecraft.autopilot.brain.action.TranslateAction;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import net.countercraft.movecraft.autopilot.util.DirectionUtils;
import net.countercraft.movecraft.autopilot.util.LocationUtils;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.processing.MovecraftWorld;
import net.countercraft.movecraft.processing.WorldManager;
import org.bukkit.World;
import org.jetbrains.annotations.Nullable;

import java.util.Deque;
import java.util.HashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.logging.Level;

/*
 * Extremely simple greedy pathfinder, currently ignores collisions
 */
public class BasicPathfinder implements CraftPathfinder {
    private Pose goalPose;
    private final AutoCraft craft;
    private final MovecraftWorld world;
    private final World bukkitWorld;
    private CruiseDirection craftDirection;
    private final Deque<Action> actionQueue = new ConcurrentLinkedDeque<>();

    private boolean pathDone = false;

    private static final int MAX_DEPTH = 120;

    public BasicPathfinder(AutoCraft craft) {
        this.craft = craft;
        this.world = craft.getMovecraftWorld();
        this.bukkitWorld = craft.getWorld();
    }

    @Override
    public void setGoal(Pose goal, CruiseDirection startingDirection) {
        goalPose = goal;
        craftDirection = startingDirection;
        recalculate();
    }

    @Override
    public void recalculate() {
        pathDone = false;
        actionQueue.clear();
        // run this on the worldmanager thread
        WorldManager.INSTANCE.submit(this::buildQueue);
    }



    private void buildQueue() {
        MovecraftLocation currentLocation = craft.getHitBox().getMidPoint();
        CruiseDirection currentDirection = craftDirection;

        int i = 0;
        while (currentLocation != goalPose.location() && i++ < MAX_DEPTH) {
            if (currentDirection.ordinal() >= 4)
                MovecraftAutopilot.getInstance().getLogger().log(Level.SEVERE, "currentDirection is not a cardinal direction!");
            int taxicabDistance = LocationUtils.minecraftDistance(currentLocation, goalPose.location());
            // get a list of moves that move us closer to the goal
            HashMap<CruiseDirection, MovecraftLocation> goodMoves = new HashMap<>();
            for (CruiseDirection direction : DirectionUtils.MOVING_DIRECTIONS) {
                MovecraftLocation movementDisplacement;
                if (direction.ordinal() < 4) {
                    movementDisplacement = LocationUtils.cruiseVector(
                            direction,
                            (Integer) craft.getType().getPerWorldProperty(CraftType.PER_WORLD_CRUISE_SKIP_BLOCKS, bukkitWorld) + 1
                    );
                } else {
                    movementDisplacement = LocationUtils.cruiseVector(
                            direction,
                            (Integer) craft.getType().getPerWorldProperty(CraftType.PER_WORLD_VERT_CRUISE_SKIP_BLOCKS, bukkitWorld) + 1
                    );
                }
                if (LocationUtils.minecraftDistance(goalPose.location(), currentLocation.add(movementDisplacement)) < taxicabDistance)
                    goodMoves.put(direction, movementDisplacement);
            }
            if (goodMoves.isEmpty() || taxicabDistance <= 2) {
                // this probably means we're one or two blocks off
                // rotate into place and teleport a short distance
                rotateTo(currentDirection, goalPose.direction());
                actionQueue.add(new TranslateAction(craft, goalPose.location().subtract(currentLocation), bukkitWorld));
                pathDone = true;
                return;
            }
            // check to see if our current direction is good
            if (goodMoves.containsKey(currentDirection)) {
                if (!LocationUtils.detectCollisionSafe(craft, goodMoves.get(currentDirection), world)) {
                    if(actionQueue.peekLast() instanceof CruiseAction action) {
                        action.setRepeatCount(action.getRepeatCount() + 1); // we can just repeat our last action if this is the case
                    } else {
                        actionQueue.add(new CruiseAction(craft, currentDirection));
                    }
                    currentLocation = currentLocation.add(goodMoves.get(currentDirection));
                    continue;
                } else
                    goodMoves.remove(currentDirection);

            }
            // check the other good moves
            boolean moveFound = false;
            for (CruiseDirection direction : goodMoves.keySet()) {
                if (LocationUtils.detectCollisionSafe(craft, goodMoves.get(direction), world)) continue;

                // this direction works, let's do it
                moveFound = true;

                // the first 4 directions are our cardinal directions
                if (direction.ordinal() <= 3) {
                    // rotate the craft to the right direction
                    rotateTo(currentDirection, direction);
                    currentDirection = direction;
                }

                actionQueue.add(new CruiseAction(craft, direction));
                currentLocation = currentLocation.add(goodMoves.get(direction));
                break;
            }
            if (moveFound) continue;

            if (i != 0) break;

            // If execution reaches here, this means that no legal move can get us closer to our goal.
            // hooo boy
            // our best bet is to ascend a bunch and see if we can fly over whatever we're colliding with
            // (or descend if we're already at the ceiling)
            // If this makes us hit something, the craft should recalculate
            if (LocationUtils.detectCollisionSafe(craft, LocationUtils.cruiseVector(CruiseDirection.UP,
                    (Integer) craft.getType().getPerWorldProperty(CraftType.PER_WORLD_VERT_CRUISE_SKIP_BLOCKS, bukkitWorld)), world)) {
                actionQueue.add(new CruiseAction(craft, CruiseDirection.DOWN, 6));
                currentLocation = currentLocation.translate(0, -6 * (Integer) craft.getType().getPerWorldProperty(CraftType.PER_WORLD_VERT_CRUISE_SKIP_BLOCKS, bukkitWorld), 0);
            } else {
                actionQueue.add(new CruiseAction(craft, CruiseDirection.UP, 6));
                currentLocation = currentLocation.translate(0, 6 * (Integer) craft.getType().getPerWorldProperty(CraftType.PER_WORLD_VERT_CRUISE_SKIP_BLOCKS, bukkitWorld), 0);
            }

        }
        pathDone = true;
    }

    private void rotateTo(CruiseDirection current, CruiseDirection target) {
        // return if not a cardinal direction
        if (target.ordinal() > 3) return;
        while (current != target) {
            if (current.getRotated2D(MovecraftRotation.CLOCKWISE) == target) {
                actionQueue.add(new RotateAction(craft, MovecraftRotation.CLOCKWISE));
                current = current.getRotated2D(MovecraftRotation.CLOCKWISE);
            } else {
                actionQueue.add(new RotateAction(craft, MovecraftRotation.ANTICLOCKWISE));
                current = current.getRotated2D(MovecraftRotation.ANTICLOCKWISE);
            }
        }
    }

    @Override
    public @Nullable Action nextAction() {
        return actionQueue.poll();
    }

    @Override
    public boolean isPathFinished() { return true; }

    public boolean debugIsQueueEmpty() { return actionQueue.isEmpty(); }
}
