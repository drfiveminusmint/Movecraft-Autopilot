package net.countercraft.movecraft.autopilot.brain.action;

public interface OngoingAction extends Action {
    public void stop();
    public boolean isActive();
}
