package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;

/** Снежный режим: сугробы на кнопках и блоках, падающие снежинки. */
public final class Snow {
    private static long since;

    public static boolean on() {
        return Module.SNOW.enabled;
    }

    /** Насколько уже намело, от 0 до 1. */
    private static float grown() {
        if (since == 0) since = System.currentTimeMillis();
        return Math.min(1f, (System.currentTimeMillis() - since) / 12000f);
    }

    public static void toggle() {
        Module.SNOW.enabled = !Module.SNOW.enabled;
        since = 0;
        Config.save();
    }

    /** Снежная шапка на верхнем краю кнопки или блока. */
    public static void cap(DrawContext ctx, int x, int y, int w) {
        if (!on()) {
            since = 0;
            return;
        }
        float grow = grown();
        for (int i = 3; i < w - 4; i += 2) {
            int noise = (i * 37 + 11) % 17;
            int up = 1 + (int) ((1.2 + Math.sin(i * 0.21) + (noise % 3) * 0.5) * grow);
            int down = noise == 4 ? 1 + (int) (3 * grow) : noise % 5 == 0 ? 2 : 1;
            ctx.fill(x + i, y - up, x + i + 2, y + down, 0xFFF2F8FF);
            ctx.fill(x + i, y + down, x + i + 2, y + down + 1, 0x99B9D4F2);
        }
    }

    public static void fall(DrawContext ctx, int w, int h, int count) {
        if (!on() || w <= 0) return;
        double t = System.currentTimeMillis() / 1000.0 % 100000;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 350f);
        for (int i = 0; i < count; i++) {
            float x = (float) Math.floorMod((long) (i * 71.3 + Math.sin(t * 0.8 + i) * 10), (long) w);
            float y = (float) ((i * 43.9 + t * (18 + i % 6 * 7)) % h);
            float s = 1.2f + i % 3 * 0.8f;
            Ui.round(ctx, x, y, s, s, s / 2, Config.alpha(0xFFFFFF, 0.55f + i % 4 * 0.1f));
        }
        ctx.getMatrices().pop();
    }

    /** Значок тележки для кнопки магазина. */
    public static void cart(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 7, cy - 5, cx - 4, cy - 4, color);
        ctx.fill(cx - 5, cy - 4, cx - 4, cy + 3, color);
        ctx.fill(cx - 4, cy - 3, cx + 7, cy - 2, color);
        ctx.fill(cx + 6, cy - 2, cx + 7, cy, color);
        ctx.fill(cx + 5, cy, cx + 6, cy + 2, color);
        ctx.fill(cx - 4, cy + 2, cx + 5, cy + 3, color);
        ctx.fill(cx - 4, cy + 4, cx - 2, cy + 6, color);
        ctx.fill(cx + 2, cy + 4, cx + 4, cy + 6, color);
    }

    /** Значок-снежинка для кнопки. */
    public static void icon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 6, cy, cx + 7, cy + 1, color);
        ctx.fill(cx, cy - 6, cx + 1, cy + 7, color);
        for (int i = -4; i <= 4; i++) {
            ctx.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
            ctx.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int k = -2; k <= 2; k += 4) {
                ctx.fill(cx + s * 4, cy + k / 2, cx + s * 4 + 1, cy + k / 2 + 1, color);
                ctx.fill(cx + k / 2, cy + s * 4, cx + k / 2 + 1, cy + s * 4 + 1, color);
            }
        }
    }
}
