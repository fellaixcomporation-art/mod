package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;

/** Свой фон меню: переливающийся градиент, звёзды и мягкие холмы. */
public final class Backdrop {
    public static void render(DrawContext ctx, int w, int h) {
        double time = System.currentTimeMillis() / 1000.0;
        int accent = Config.accent();
        int top = 0xFF07060E;
        int bottom = Anim.mix(0xFF0C0A18, accent, 0.28f + 0.06f * (float) Math.sin(time * 0.5));
        ctx.fillGradient(0, 0, w, h, top, bottom);
        // звёзды медленно плывут и мерцают
        for (int i = 0; i < 90; i++) {
            float x = (float) ((i * 97.31 + time * (2 + i % 5)) % w);
            float y = (float) ((i * 53.77) % (h * 0.8));
            float light = 0.25f + 0.55f * (float) Math.abs(Math.sin(time * 0.7 + i));
            float size = i % 11 == 0 ? 2f : 1f;
            Ui.round(ctx, x, y, size, size, size / 2, Config.alpha(0xFFFFFF, light));
        }
        // два слоя холмов из столбиков
        for (int layer = 0; layer < 2; layer++) {
            int color = Anim.mix(0xFF05040A, accent, layer == 0 ? 0.16f : 0.05f);
            for (int x = 0; x < w; x += 4) {
                double shift = x / (layer == 0 ? 63.0 : 41.0) + layer * 2.4;
                int height = (int) (h * (layer == 0 ? 0.2 : 0.11) + Math.sin(shift) * h * 0.05
                        + Math.sin(shift * 2.3) * h * 0.025);
                ctx.fill(x, h - height, x + 4, h, color);
            }
        }
    }
}
