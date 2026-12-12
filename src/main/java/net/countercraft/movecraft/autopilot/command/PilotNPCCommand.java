package net.countercraft.movecraft.autopilot.command;

import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.autopilot.brain.BasicBrain;
import net.countercraft.movecraft.autopilot.brain.BasicPathFinder;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import net.countercraft.movecraft.autopilot.craft.NPCManager;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.CraftManager;
import net.countercraft.movecraft.craft.PlayerCraftImpl;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.events.CraftReleaseEvent;
import net.countercraft.movecraft.localisation.I18nSupport;
import net.countercraft.movecraft.processing.functions.Result;
import net.countercraft.movecraft.util.MathUtils;
import net.countercraft.movecraft.util.Pair;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PilotNPCCommand implements CommandExecutor {
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("pilotnpc")) {
            if ((sender instanceof Player player)) {
                // get craft type
                CraftType craftType = CraftManager.getInstance().getCraftTypeFromString(args[0]);
                if (craftType == null) {
                    player.sendMessage(args[0] + " is not a valid craft type.");
                    return true;
                }

                // detect craft
                final World world = player.getWorld();
                MovecraftLocation startPoint = MathUtils.bukkit2MovecraftLoc(player.getLocation());

                CraftManager.getInstance().detect(
                        startPoint,
                        craftType, (type, w, p, parents) -> new Pair<>(Result.succeed(),
                                new AutoCraft(type, world)),
                        world, player, player,
                        craft -> () -> {
                            ((AutoCraft)craft).setBrain(new BasicBrain((AutoCraft) craft, new BasicPathFinder((AutoCraft) craft)));
                            NPCManager.getInstance().addNPC((AutoCraft) craft);
                            player.sendMessage("AutoCraft has been detected.");
                        }
                );
            } else {
                sender.sendMessage("You must be a player to use this command");
            }
            return true;
        }
        return false;
    }
}
