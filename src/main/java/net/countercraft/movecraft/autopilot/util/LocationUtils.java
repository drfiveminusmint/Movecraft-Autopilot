package net.countercraft.movecraft.autopilot.util;

import de.bsommerfeld.pathetic.api.wrapper.PathPosition;
import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.autopilot.MovecraftAutopilot;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.processing.MovecraftWorld;
import org.bukkit.Material;

import java.util.HashMap;
import java.util.logging.Level;

public class LocationUtils {

    // I don't trust the JVM to optimize this
    public static final HashMap<CruiseDirection, MovecraftLocation> DIRECTION_VECTORS = new HashMap<>();
    static  {
        DIRECTION_VECTORS.put(CruiseDirection.NORTH, new MovecraftLocation(0, 0, -1));
        DIRECTION_VECTORS.put(CruiseDirection.SOUTH, new MovecraftLocation(0, 0, 1));
        DIRECTION_VECTORS.put(CruiseDirection.EAST, new MovecraftLocation(1, 0, 0));
        DIRECTION_VECTORS.put(CruiseDirection.WEST, new MovecraftLocation(-1, 0, 0));
        DIRECTION_VECTORS.put(CruiseDirection.UP, new MovecraftLocation(0, 1, 0));
        DIRECTION_VECTORS.put(CruiseDirection.DOWN, new MovecraftLocation(0, -1, 0));
        DIRECTION_VECTORS.put(CruiseDirection.NONE, new MovecraftLocation(0,0,0));
    }
    public static int minecraftDistance(MovecraftLocation location1, MovecraftLocation location2) {
        return Math.abs(location1.getX() - location2.getX()) +
                Math.abs(location1.getY() - location2.getY()) +
                Math.abs(location1.getZ() - location2.getZ());
    }

    public static MovecraftLocation cruiseVector(CruiseDirection direction, int cruiseBlocks) {
        return DIRECTION_VECTORS.get(direction).scalarMultiply(cruiseBlocks);
    }

    public static boolean detectCollisionSafe(Craft c, MovecraftLocation displacement, MovecraftWorld world) {
        //MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, "test");
        for (MovecraftLocation location : c.getHitBox()) {
            MovecraftLocation translated = location.add(displacement);
            if (c.getHitBox().contains(translated)) continue;
            // check collision with the cached world
            Material material = world.getMaterial(translated);//translated.toBukkit(c.getWorld()).getBlock().getType();
            if (material.isAir()) continue;
            MovecraftAutopilot.getInstance().getLogger().log(Level.INFO, material.name());
            if (c.getType().getMaterialSetProperty(CraftType.PASSTHROUGH_BLOCKS).contains(material)) continue;
            if (c.getType().getMaterialSetProperty(CraftType.HARVEST_BLOCKS).contains(material)) continue;
            return true;
        }
        return false;
    }

    public static MovecraftLocation movLocFromPosition(PathPosition position) {
        return new MovecraftLocation(position.getFlooredX(), position.getFlooredY(), position.getFlooredZ());
    }

    public static PathPosition positionFromMovLoc(MovecraftLocation location) {
        return new PathPosition(location.getX(), location.getY(), location.getZ());
    }
}
