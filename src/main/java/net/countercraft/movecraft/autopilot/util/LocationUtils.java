package net.countercraft.movecraft.autopilot.util;

import de.bsommerfeld.pathetic.api.wrapper.PathPosition;
import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.autopilot.MovecraftAutopilot;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.processing.CachedMovecraftWorld;
import net.countercraft.movecraft.processing.MovecraftWorld;
import org.bukkit.Material;

import java.util.logging.Level;

public class LocationUtils {
    public static int minecraftDistance(MovecraftLocation location1, MovecraftLocation location2) {
        return Math.abs(location1.getX() - location2.getX()) +
                Math.abs(location1.getY() - location2.getY()) +
                Math.abs(location1.getZ() - location2.getZ());
    }

    public static MovecraftLocation cruiseVector(CruiseDirection direction, int cruiseBlocks) {
        return switch (direction) {
            case NORTH -> new MovecraftLocation(0, 0, -cruiseBlocks);
            case SOUTH -> new MovecraftLocation(0, 0, cruiseBlocks);
            case WEST -> new MovecraftLocation(-cruiseBlocks, 0, 0);
            case EAST -> new MovecraftLocation(cruiseBlocks, 0, 0);
            case UP -> new MovecraftLocation(0, cruiseBlocks, 0);
            case DOWN -> new MovecraftLocation(0, -cruiseBlocks, 0);
            case null, default -> new MovecraftLocation(0, 0, 0);
        };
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
