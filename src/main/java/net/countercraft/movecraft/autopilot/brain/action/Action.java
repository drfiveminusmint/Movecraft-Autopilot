package net.countercraft.movecraft.autopilot.brain.action;

public interface Action {
    public int getRepeatCount();
    public void setRepeatCount(int repeatCount);
    public int start();
}
