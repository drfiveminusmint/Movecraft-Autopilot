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
import net.countercraft.movecraft.autopilot.MovecraftAutopilot;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import net.countercraft.movecraft.autopilot.brain.action.TranslateAction;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import net.countercraft.movecraft.autopilot.util.LocationUtils;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.processing.MovecraftWorld;
import net.countercraft.movecraft.processing.WorldManager;
import org.bukkit.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Level;

public class AStarCraftPathfinder implements CraftPathfinder {

    private final AutoCraft craft;
    private final MovecraftWorld world;
    private final World bukkitWorld;
    private CruiseDirection startDirection;
    private Pose goal;

    private boolean pathDone = true;

    private Pathfinder pathfinder;
    private Queue<Action> actions = new ConcurrentLinkedQueue<>();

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
                .maxIterations(25_000) // iterating is very expensive, so cap this low ish
                .maxLength(200) // these paths can get pretty long

                // Physics & Math
                .neighborStrategy(neighborStrategy)
                .heuristicStrategy(HeuristicStrategies.LINEAR)
                .heuristicWeights(HeuristicWeights.create(
                        1, 0, // prefer grid aligned
                        6, // MASSIVELY prefer moving in straight lines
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
            for (PathPosition pos : result.getPath()) {
                // Debug
                MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "moving to" + pos.toString());
                // for debugging purposes ONLY
                MovecraftLocation newML = LocationUtils.movLocFromPosition(pos);
                actions.add(new TranslateAction(craft, newML.subtract(prevML), bukkitWorld));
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
