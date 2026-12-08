package dev.nova.module;

import dev.nova.Nova;
import dev.nova.gui.Draw;
import net.minecraft.client.gui.DrawContext;
import java.util.Comparator;

public class Hud extends Feature {
    public Hud() { super("HUD", "Visuals"); enabled = true; }

    @Override
    public void onHud(DrawContext c) {
        var font = mc.textRenderer;
        String mark = "Nova  |  " + mc.getCurrentFps() + " fps";
        Draw.round(c, 6, 6, font.getWidth(mark) + 14, 18, Draw.BG);
        Draw.bar(c, 8, 6, font.getWidth(mark) + 10, 2);
        c.drawTextWithShadow(font, mark, 13, 12, Draw.TEXT);

        var list = Nova.FEATURES.stream().filter(f -> f.enabled && f != this)
            .sorted(Comparator.comparingInt((Feature f) -> -font.getWidth(f.name))).toList();
        int y = 6, right = c.getScaledWindowWidth() - 6;
        for (Feature f : list) {
            int w = font.getWidth(f.name);
            c.fill(right - w - 8, y, right, y + 12, Draw.BG);
            c.fill(right, y, right + 2, y + 12, Draw.ACCENT);
            c.drawTextWithShadow(font, f.name, right - w - 4, y + 2, Draw.TEXT);
            y += 12;
        }
    }
}
