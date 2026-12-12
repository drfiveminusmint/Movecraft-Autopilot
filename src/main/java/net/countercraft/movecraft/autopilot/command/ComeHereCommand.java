package net.countercraft.movecraft.autopilot.command;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.autopilot.brain.Pose;
import net.countercraft.movecraft.autopilot.craft.AutoCraft;
import net.countercraft.movecraft.autopilot.craft.NPCManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ComeHereCommand implements CommandExecutor {
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("comehere")) {
            if (sender instanceof Player player) {
                for (AutoCraft craft : NPCManager.getInstance().getNPCs()) {
                    craft.getBrain().overrideGoal(new Pose(
                            new MovecraftLocation(player.getLocation().getBlockX(), player.getLocation().getBlockY(), player.getLocation().getBlockZ()),
                            CruiseDirection.NORTH
                    ));
                }
            } else {
                sender.sendMessage(ChatColor.RED + "You must be a player to use this command.");
            }
        }
        return false;
    }
}
