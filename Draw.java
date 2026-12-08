package dev.nova.gui;

import net.minecraft.client.gui.DrawContext;

public final class Draw {
    // палитра: меняй здесь
    public static final int BG = 0xE6121019, ROW = 0xFF1D1A2A, ACCENT = 0xFF8B6CFF,
        ACCENT2 = 0xFF4FD1E8, TEXT = 0xFFF1EFFA, MUTED = 0xFF8D89A6;

    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        c.fill(x, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    // горизонтальный градиент
    public static void bar(DrawContext c, int x, int y, int w, int h) {
        for (int i = 0; i < w; i++) {
            float t = (float) i / Math.max(1, w - 1);
            int r = (int) (0x8B + (0x4F - 0x8B) * t);
            int g = (int) (0x6C + (0xD1 - 0x6C) * t);
            int b = (int) (0xFF + (0xE8 - 0xFF) * t);
            c.fill(x + i, y, x + i + 1, y + h, 0xFF000000 | r << 16 | g << 8 | b);
        }
    }
}
