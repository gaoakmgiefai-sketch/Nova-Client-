package dev.nova.module;

import dev.nova.gui.Draw;
import net.minecraft.client.gui.DrawContext;

public class TargetHud extends Feature {
    public TargetHud() { super("TargetHUD", "Visuals"); enabled = true; }

    @Override
    public void onHud(DrawContext c) {
        var t = KillAura.target;
        if (t == null || !t.isAlive()) return;
        int x = c.getScaledWindowWidth() / 2 + 20, y = c.getScaledWindowHeight() / 2 + 20;
        Draw.round(c, x, y, 130, 36, Draw.BG);
        c.drawTextWithShadow(mc.textRenderer, t.getName(), x + 8, y + 7, Draw.TEXT);
        c.drawTextWithShadow(mc.textRenderer, String.format("%.1f HP", t.getHealth()), x + 8, y + 18, Draw.MUTED);
        float hp = Math.min(1f, t.getHealth() / t.getMaxHealth());
        Draw.bar(c, x + 8, y + 30, (int) (114 * hp), 3);
    }
}
