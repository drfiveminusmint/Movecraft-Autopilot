package net.countercraft.movecraft.autopilot.brain;

import net.countercraft.movecraft.CruiseDirection;
import net.countercraft.movecraft.MovecraftLocation;

public record Pose(MovecraftLocation location, CruiseDirection direction) {

}
