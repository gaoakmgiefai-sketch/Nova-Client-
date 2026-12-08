package dev.nova.module;

public class Setting {
    public final String name;
    public final double min, max;
    public final boolean bool;
    public double value;

    private Setting(String n, double v, double min, double max, boolean bool) {
        name = n; value = v; this.min = min; this.max = max; this.bool = bool;
    }
    public static Setting flag(String n, boolean v) { return new Setting(n, v ? 1 : 0, 0, 1, true); }
    public static Setting num(String n, double v, double min, double max) { return new Setting(n, v, min, max, false); }
    public boolean on() { return value > 0.5; }
}
