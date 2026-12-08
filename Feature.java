package dev.nova.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.List;

public abstract class Feature {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();
    public final String name, category;
    public final List<Setting> settings = new ArrayList<>();
    public boolean enabled, expanded;

    protected Feature(String name, String category) { this.name = name; this.category = category; }
    protected Setting add(Setting s) { settings.add(s); return s; }
    public void toggle() { enabled = !enabled; if (!enabled) onDisable(); }
    public void onTick() {}
    public void onHud(DrawContext ctx) {}
    public void onDisable() {}
}
