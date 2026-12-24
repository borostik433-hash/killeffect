package com.killeffect;

/** State of one dying entity. */
public final class Fx {
    public enum Type { FREEZE, BURN, BUBBLE }

    public static final int FINALE = 18; // vanilla removes the body at 20 ticks

    public final Type type;
    public int age;
    public boolean done;
    public double x, y, z;
    public float width, height;

    Fx(Type type) { this.type = type; }
}
