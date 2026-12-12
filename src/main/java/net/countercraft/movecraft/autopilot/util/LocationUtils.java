package net.countercraft.movecraft.autopilot.util;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.util.hitboxes.HitBox;
import org.bukkit.Material;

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

    public static boolean detectCollision(Craft c, MovecraftLocation displacement) {
        for (MovecraftLocation location : c.getHitBox()) {
            MovecraftLocation translated = location.add(displacement);
            if (c.getHitBox().contains(translated)) continue;
            Material material = translated.toBukkit(c.getWorld()).getBlock().getType();
            if (material.isAir()) continue;
            if (c.getType().getMaterialSetProperty(CraftType.PASSTHROUGH_BLOCKS).contains(material)) continue;
            if (c.getType().getMaterialSetProperty(CraftType.HARVEST_BLOCKS).contains(material)) continue;
            return true;
        }
        return false;
    }
}
