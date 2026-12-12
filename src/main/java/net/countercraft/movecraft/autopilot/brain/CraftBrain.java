package net.countercraft.movecraft.autopilot.brain;

import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.MovecraftRotation;
import net.countercraft.movecraft.autopilot.brain.action.Action;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.events.CraftReleaseEvent;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface CraftBrain {
    @Nullable
    public Action getAction();
    public Pose getGoal();
    public void overrideGoal(Pose goal);
    public void onUpdate();
    public void onRotate(MovecraftRotation rotation);
    public void onTranslate();
    public void onCollide();
    public void onAttacked(@NotNull Craft other);
    public void onSink();
    public void onSunkBy(@NotNull OfflinePlayer player);
    public void onRelease(CraftReleaseEvent.Reason reason);
}
