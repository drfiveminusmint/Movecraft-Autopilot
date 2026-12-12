package net.countercraft.movecraft.autopilot.util;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.craft.Craft;
import org.bukkit.ChatColor;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.jetbrains.annotations.NotNull;

public class DirectionUtils {
    public static final CruiseDirection[] MOVING_DIRECTIONS = {CruiseDirection.NORTH, CruiseDirection.SOUTH, CruiseDirection.EAST, CruiseDirection.WEST, CruiseDirection.UP, CruiseDirection.DOWN};
    public static CruiseDirection getCraftFacing(@NotNull Craft craft) {
        for (MovecraftLocation location : craft.getHitBox()) {
            Block block = location.toBukkit(craft.getWorld()).getBlock();
            if (!Tag.WALL_SIGNS.isTagged(block.getType()))
                continue;

            BlockState state = block.getState();
            if (!(state instanceof Sign))
                continue;

            Sign sign = (Sign) state;
            String line = ChatColor.stripColor(sign.getLine(0));
            if (!line.equalsIgnoreCase("Cruise: OFF") && !line.equalsIgnoreCase("Cruise: ON"))
                continue;

            BlockData data = sign.getBlockData();
            if (!(data instanceof Directional))
                continue;

            return CruiseDirection.fromBlockFace(((Directional) data).getFacing());
        }
        return CruiseDirection.NONE;
    }
}