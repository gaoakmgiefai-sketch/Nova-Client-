package dev.nova.gui;

import dev.nova.Nova;
import dev.nova.module.Feature;
import dev.nova.module.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

// ЛКМ: вкл/выкл, ПКМ: настройки, шапку можно перетаскивать
public class ClickGui extends Screen {
    private static final String[] CATS = {"Combat", "Visuals"};
    private static final int[][] POS = {{60, 50}, {190, 50}};
    private static final int W = 116, H = 18;
    private int dragPanel = -1, offX, offY, slideX;
    private Setting sliding;

    public ClickGui() { super(Text.literal("Nova")); }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        for (int i = 0; i < CATS.length; i++) {
            int x = POS[i][0], y = POS[i][1], total = H + 6;
            for (Feature f : Nova.FEATURES)
                if (f.category.equals(CATS[i])) total += H * (1 + (f.expanded ? f.settings.size() : 0));
            Draw.round(c, x, y, W, total, Draw.BG);
            c.drawCenteredTextWithShadow(textRenderer, CATS[i], x + W / 2, y + 6, Draw.TEXT);
            Draw.bar(c, x + 8, y + H, W - 16, 1);
            int ry = y + H + 3;
            for (Feature f : Nova.FEATURES) {
                if (!f.category.equals(CATS[i])) continue;
                if (f.enabled) Draw.round(c, x + 4, ry + 1, W - 8, H - 2, Draw.ROW);
                c.drawTextWithShadow(textRenderer, f.name, x + 10, ry + 5, f.enabled ? Draw.ACCENT : Draw.MUTED);
                ry += H;
                if (!f.expanded) continue;
                for (Setting s : f.settings) {
                    String val = s.bool ? (s.on() ? "вкл" : "выкл") : String.format("%.1f", s.value);
                    c.drawTextWithShadow(textRenderer, s.name, x + 14, ry + 4, Draw.MUTED);
                    c.drawTextWithShadow(textRenderer, val, x + W - 8 - textRenderer.getWidth(val), ry + 4, Draw.TEXT);
                    if (!s.bool) Draw.bar(c, x + 14, ry + 14, (int) ((W - 22) * (s.value - s.min) / (s.max - s.min)), 2);
                    ry += H;
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        for (int i = 0; i < CATS.length; i++) {
            int x = POS[i][0], y = POS[i][1];
            if (mx < x || mx > x + W) continue;
            if (my >= y && my < y + H) {
                dragPanel = i; offX = (int) mx - x; offY = (int) my - y;
                return true;
            }
            int ry = y + H + 3;
            for (Feature f : Nova.FEATURES) {
                if (!f.category.equals(CATS[i])) continue;
                if (my >= ry && my < ry + H) {
                    if (button == 0) f.toggle(); else f.expanded = !f.expanded;
                    return true;
                }
                ry += H;
                if (!f.expanded) continue;
                for (Setting s : f.settings) {
                    if (my >= ry && my < ry + H) {
                        if (s.bool) s.value = s.on() ? 0 : 1;
                        else { sliding = s; slideX = x + 14; slide(mx); }
                        return true;
                    }
                    ry += H;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private void slide(double mx) {
        double t = Math.max(0, Math.min(1, (mx - slideX) / (W - 22)));
        sliding.value = sliding.min + t * (sliding.max - sliding.min);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        double mx = click.x(), my = click.y();
        if (dragPanel >= 0) { POS[dragPanel][0] = (int) mx - offX; POS[dragPanel][1] = (int) my - offY; }
        if (sliding != null) slide(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragPanel = -1; sliding = null;
        return super.mouseReleased(click);
    }
}
