package dev.nova.module;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;

public class Esp extends Feature {
    private static Esp self;
    private final Setting mobs = add(Setting.flag("Mobs", true));
    private final Setting players = add(Setting.flag("Players", true));

    public Esp() { super("ESP", "Visuals"); self = this; }

    public static boolean matches(Entity e) {
        if (self == null || !self.enabled || e == mc.player) return false;
        return (self.mobs.on() && e instanceof Monster) || (self.players.on() && e instanceof PlayerEntity);
    }
}
