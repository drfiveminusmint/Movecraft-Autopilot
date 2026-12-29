package net.countercraft.movecraft.autopilot.brain;

import de.bsommerfeld.pathetic.api.pathing.INeighborStrategy;
import de.bsommerfeld.pathetic.api.pathing.Pathfinder;
import de.bsommerfeld.pathetic.api.pathing.configuration.PathfinderConfiguration;
import de.bsommerfeld.pathetic.api.pathing.heuristic.HeuristicStrategies;
import de.bsommerfeld.pathetic.api.pathing.heuristic.HeuristicWeights;
import de.bsommerfeld.pathetic.api.pathing.processing.ValidationProcessor;
import de.bsommerfeld.pathetic.api.pathing.processing.context.EvaluationContext;
import de.bsommerfeld.pathetic.api.wrapper.PathPosition;
import de.bsommerfeld.pathetic.api.wrapper.PathVector;
import de.bsommerfeld.pathetic.bukkit.provider.LoadingNavigationPointProvider;
import de.bsommerfeld.pathetic.engine.factory.AStarPathfinderFactory;
import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.MovecraftRotation;
import net.countercraft.movecraft.autopilot.MovecraftAutopilot;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import net.countercraft.movecraft.autopilot.brain.action.CruiseAction;
import net.countercraft.movecraft.autopilot.brain.action.RotateAction;
import net.countercraft.movecraft.autopilot.brain.action.TranslateAction;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import net.countercraft.movecraft.autopilot.util.LocationUtils;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.processing.MovecraftWorld;
import net.countercraft.movecraft.processing.WorldManager;
import org.bukkit.World;
import org.jetbrains.annotations.Nullable;

import java.awt.datatransfer.FlavorEvent;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.logging.Level;

public class AStarCraftPathfinder implements CraftPathfinder {

    private final AutoCraft craft;
    private final MovecraftWorld world;
    private final World bukkitWorld;
    private CruiseDirection startDirection;
    private Pose goal;

    private boolean pathDone = true;

    private Pathfinder pathfinder;
    private Deque<Action> actions = new ConcurrentLinkedDeque<>();

    public AStarCraftPathfinder(AutoCraft craft) {
        this.craft = craft;
        world = craft.getMovecraftWorld();
        bukkitWorld = craft.getWorld();
        final int cruiseLength = (Integer) craft.getType().getPerWorldProperty(CraftType.PER_WORLD_CRUISE_SKIP_BLOCKS, world) + 1;
        final int vertCruiseLength = (Integer) craft.getType().getPerWorldProperty(CraftType.PER_WORLD_VERT_CRUISE_SKIP_BLOCKS, world) + 1;
        final INeighborStrategy neighborStrategy = () -> List.of(
                // Stick move
                // Cardinals
                new PathVector(1, 0, 0), new PathVector(-1, 0, 0),
                new PathVector(0, 0, 1), new PathVector(0, 0, -1),
                new PathVector(0,1,0), new PathVector(0,1,0),
                // Diagonals
                new PathVector(1, 0, 1), new PathVector(-1, 0, -1),
                new PathVector(1, 0, -1), new PathVector(-1, 0, 1),
                new PathVector(1, 1, 1), new PathVector(-1, 1, -1),
                new PathVector(1, 1, -1), new PathVector(-1, 1, 1),
                new PathVector(1, -1, 1), new PathVector(-1, -1, -1),
                new PathVector(1, -1, -1), new PathVector(-1, -1, 1),
                new PathVector(1, 1, 0), new PathVector(-1, 1, 0),
                new PathVector(0, 1, 1), new PathVector(0, 1, -1),
                new PathVector(1, -1, 0), new PathVector(-1, -1, 0),
                new PathVector(0, -1, 1), new PathVector(0, -1, -1),
                // Cruise
                new PathVector(cruiseLength, 0, 0), new PathVector(-cruiseLength, 0, 0),
                new PathVector(0, 0, cruiseLength), new PathVector(0, 0, -cruiseLength),
                new PathVector(0,vertCruiseLength,0), new PathVector(0,vertCruiseLength,0)
        );
        final PathfinderConfiguration pfConfig = PathfinderConfiguration.builder()
                // Threading & Safety
                .async(false) // We manually handle async by running this on the WorldManager thread
                .fallback(true)
                .maxIterations(5_000) // iterating is very expensive, so cap this low ish
                .maxLength(200) // these paths can get pretty long

                // Physics & Math
                .neighborStrategy(neighborStrategy)
                .heuristicStrategy(HeuristicStrategies.LINEAR)
                .heuristicWeights(HeuristicWeights.create(
                        5, 0, // massively prefer grid aligned
                        0, // this stops us from cruising in a straight line
                        1)) // Slightly disfavor ascending/descending

                // TODO: hook into Movecraft's chunk caching
                .provider(new LoadingNavigationPointProvider())
                //.pathfindingHooks(List.of(new DebugPathfindingHook))
                //.costProcessors(List.of(new BasicCostProcessor()))
                .validationProcessors(List.of(new AirshipValidator(craft, world)))
                .build();
        pathfinder = new AStarPathfinderFactory().createPathfinder(pfConfig);
    }

    @Override
    public void setGoal(Pose goal, CruiseDirection startingDirection) {
        this.goal = goal; this.startDirection = startingDirection;
        recalculate();
    }

    @Override
    public void recalculate() {
        pathDone = false;
        actions.clear();
        // the pathfinder is very bad at finding paths over extremely short distances, so we give it a little help (cheat just a bit)
        if (LocationUtils.minecraftDistance(goal.location(), craft.getHitBox().getMidPoint()) <= 3) {
            rotateTo(startDirection, goal.direction());
            // teleport just a short distance
            actions.addLast(new TranslateAction(craft, goal.location().subtract(craft.getHitBox().getMidPoint()), bukkitWorld));
            return;
        }
        WorldManager.INSTANCE.submit(() -> pathfinder.findPath(LocationUtils.positionFromMovLoc(craft.getHitBox().getMidPoint()),
                LocationUtils.positionFromMovLoc(goal.location())).ifPresent(result -> {

            // debug
            if (result.successful())
                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "pathfinding success");
            if (result.hasFallenBack())
                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "pathfinding fallback");
            if (result.hasFailed())
                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "pathfinding failure");
            // Build action queue
            MovecraftLocation prevML = craft.getHitBox().getMidPoint();
            CruiseDirection direction = startDirection;
            for (PathPosition pos : result.getPath()) {
                // Debug
                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "moving to" + pos.toString());
                MovecraftLocation newML = LocationUtils.movLocFromPosition(pos);
                // skip our first point
                if (prevML.equals(newML)) {
                    continue;
                }
                MovecraftLocation delta = newML.subtract(prevML);
                int absLength = Math.abs(delta.getX()) + Math.abs(delta.getY()) + Math.abs(delta.getZ());
                // evil code; we're trying to check whether this MovecraftLocation only has a nonzero value along one axis,
                // and that it has an absolute magnitude above 1
                // we assume delta will never be zero
                if (absLength != 1 &&
                    delta.getX() * delta.getY() == 0 &&
                    delta.getY() * delta.getZ() == 0 &&
                    delta.getZ() * delta.getX() == 0) {
                    MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "breakpoint 1");
                    MovecraftLocation normalizedDelta = delta.scalarDivide(absLength);
                    MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "normalized vector is" + normalizedDelta);
                    // we're cruising
                    // sanity check and identify direction
                    for (CruiseDirection other : LocationUtils.DIRECTION_VECTORS.keySet()) {
                        MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "testing vs. " + other.name() + " : " + LocationUtils.DIRECTION_VECTORS.get(other));
                        if (LocationUtils.DIRECTION_VECTORS.get(other).equals(normalizedDelta)) {
                            if (other == direction && !actions.isEmpty() && actions.getLast() instanceof CruiseAction action) {
                                // add onto the current CruiseAction
                                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "Current direction is correct");
                                action.setRepeatCount(action.getRepeatCount() + 1);
                            } else {
                                // create new CruiseAction
                                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "Switching to " + other.name());
                                rotateTo(direction, other);
                                direction = other;
                                actions.addLast(new CruiseAction(craft, direction));
                            }
                            break;
                        }
                    }
                    // fallback
                } else actions.add(new TranslateAction(craft, delta, bukkitWorld));
                prevML = newML;
            }
            pathDone = true;
        }));

    }

    @Override
    public @Nullable Action nextAction() {
        return actions.poll();
    }

    @Override
    public boolean isPathFinished() {
        return pathDone;
    }

    private void rotateTo(CruiseDirection current, CruiseDirection target) {
        // return if not a cardinal direction
        if (target.ordinal() > 3) return;
        while (current != target) {
            if (current.getRotated2D(MovecraftRotation.CLOCKWISE) == target) {
                actions.add(new RotateAction(craft, MovecraftRotation.CLOCKWISE));
                current = current.getRotated2D(MovecraftRotation.CLOCKWISE);
            } else {
                actions.add(new RotateAction(craft, MovecraftRotation.ANTICLOCKWISE));
                current = current.getRotated2D(MovecraftRotation.ANTICLOCKWISE);
            }
        }
    }

    private static final class AirshipValidator implements ValidationProcessor {
        private final AutoCraft craft;
        private final MovecraftWorld world;

        public AirshipValidator(AutoCraft craft, MovecraftWorld world)
        {
            this.craft = craft; this.world = world;
        }

        @Override
        public boolean isValid(EvaluationContext evaluationContext) {
            MovecraftLocation moveLoc = new MovecraftLocation(evaluationContext.getCurrentPathPosition().getFlooredX(),
                    evaluationContext.getCurrentPathPosition().getFlooredY(),
                    evaluationContext.getCurrentPathPosition().getFlooredZ());
            //TODO: improve collision detection
            return !LocationUtils.detectCollisionSafe(craft, moveLoc.subtract(craft.getHitBox().getMidPoint()), world);
            //return true;
        }
    }
}
