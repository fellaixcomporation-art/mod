package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;

/** Свои фоны меню: 10 анимированных вариантов, всё рисуется кодом. */
public final class Backdrop {
    public static final String[] NAMES = {"Холмы", "Звёзды", "Закат", "Сияние", "Снег",
            "Матрица", "Океан", "Неон", "Пузыри", "Город"};

    private static final int SNOWY = 4;

    /** Снежный режим временно заменяет выбранный фон. */
    public static int current() {
        return Snow.on() ? SNOWY : Math.floorMod(Config.background, NAMES.length);
    }

    public static void render(DrawContext ctx, int w, int h) {
        double t = System.currentTimeMillis() / 1000.0 % 100000;
        int accent = Config.accent();
        switch (current()) {
            case 1 -> {
                ctx.fillGradient(0, 0, w, h, 0xFF02020A, Anim.mix(0xFF02020A, accent, 0.18f));
                stars(ctx, w, h, t, 220, 1.0);
                // падающая звезда раз в несколько секунд
                double p = (t % 5) / 1.2;
                if (p < 1) {
                    int sx = (int) (w * (0.2 + 0.5 * ((int) (t / 5) % 7) / 7.0) + p * 130);
                    int sy = (int) (h * 0.1 + p * 70);
                    for (int i = 0; i < 24; i++) {
                        ctx.fill(sx - i * 2, sy - i, sx - i * 2 + 2, sy - i + 1, Config.alpha(0xFFFFFF, (1 - i / 24f) * 0.9f));
                    }
                }
            }
            case 2 -> {
                ctx.fillGradient(0, 0, w, h / 2, 0xFF1B1035, 0xFF8A2F5E);
                ctx.fillGradient(0, h / 2, w, h, 0xFF8A2F5E, 0xFFF29A4A);
                float r = h * 0.14f;
                Ui.round(ctx, w * 0.7f - r, h * 0.66f - r, r * 2, r * 2, r, 0xFFFFD58A);
                hills(ctx, w, h, 0xFF3A1838, 0.22, 63, 2.4);
                hills(ctx, w, h, 0xFF170A1C, 0.12, 41, 0.7);
            }
            case 3 -> {
                ctx.fillGradient(0, 0, w, h, 0xFF020710, 0xFF08131C);
                stars(ctx, w, h, t, 70, 0.4);
                int[] colors = {0x34D399, accent & 0xFFFFFF, 0x38BDF8};
                for (int band = 0; band < 3; band++) {
                    for (int x = 0; x < w; x += 4) {
                        int y = (int) (h * (0.18 + band * 0.12) + Math.sin(x / 55.0 + t * 0.5 + band * 2) * h * 0.08
                                + Math.sin(x / 23.0 - t * 0.3) * h * 0.02);
                        int tall = (int) (h * 0.16 + Math.sin(x / 31.0 + t + band) * h * 0.05);
                        ctx.fillGradient(x, y - tall, x + 4, y, colors[band], 0x55000000 | colors[band]);
                        ctx.fillGradient(x, y, x + 4, y + 10, 0x55000000 | colors[band], colors[band]);
                    }
                }
                hills(ctx, w, h, 0xFF03080A, 0.13, 47, 1.0);
            }
            case 4 -> {
                ctx.fillGradient(0, 0, w, h, 0xFF101A33, 0xFF4A6385);
                hills(ctx, w, h, 0xFF8FA6C4, 0.2, 70, 1.3);
                hills(ctx, w, h, 0xFFDCE7F5, 0.1, 45, 3.1);
                for (int i = 0; i < 140; i++) {
                    float x = (float) Math.floorMod((long) (i * 71.3 + Math.sin(t + i) * 8), (long) w);
                    float y = (float) ((i * 43.9 + t * (14 + i % 6 * 6)) % h);
                    float s = 1f + i % 3 * 0.7f;
                    Ui.round(ctx, x, y, s, s, s / 2, Config.alpha(0xFFFFFF, 0.5f + i % 4 * 0.12f));
                }
            }
            case 5 -> {
                ctx.fill(0, 0, w, h, 0xFF010502);
                for (int col = 0; col * 9 < w; col++) {
                    double speed = 40 + (col * 37 % 70);
                    int head = (int) ((t * speed + col * 91) % (h + 140));
                    for (int i = 0; i < 14; i++) {
                        int y = head - i * 8;
                        if (y < -6 || y > h) continue;
                        int color = i == 0 ? 0xFFD8FFE0 : Config.alpha(0x2EE66B, (1 - i / 14f) * 0.75f);
                        int len = 3 + (col * 7 + i * 13) % 4;
                        ctx.fill(col * 9 + 3, y, col * 9 + 6, y + len, color);
                    }
                }
            }
            case 6 -> {
                ctx.fillGradient(0, 0, w, h, 0xFF06132B, 0xFF0E4A6E);
                Ui.round(ctx, w * 0.18f, h * 0.14f, 30, 30, 15, 0xFFEAF2FF);
                int[] colors = {0xFF12628A, 0xFF0D4C72, 0xFF093657, 0xFF05213A};
                for (int layer = 0; layer < 4; layer++) {
                    for (int x = 0; x < w; x += 3) {
                        int y = (int) (h * (0.6 + layer * 0.1) + Math.sin(x / (30.0 + layer * 9) + t * (1.4 - layer * 0.2)
                                + layer) * (5 + layer * 2));
                        ctx.fill(x, y, x + 3, h, colors[layer]);
                        ctx.fill(x, y, x + 3, y + 1, 0x66BFE9FF);
                    }
                }
            }
            case 7 -> {
                int horizon = h * 3 / 5;
                ctx.fillGradient(0, 0, w, horizon, 0xFF0A0320, Anim.mix(0xFF2A0845, accent, 0.4f));
                ctx.fill(0, horizon, w, h, 0xFF080214);
                float r = h * 0.17f;
                Ui.round(ctx, w / 2f - r, horizon - r * 1.5f, r * 2, r * 2, r, 0xFFFF5FA2);
                ctx.fill(0, horizon, w, h, 0xFF080214);
                for (int i = 0; i < 12; i++) {
                    double p = ((i + t * 0.8) % 12) / 12.0;
                    int y = horizon + (int) (p * p * (h - horizon));
                    ctx.fill(0, y, w, y + 1, Config.alpha(accent, 0.3f + (float) p * 0.6f));
                }
                for (int i = -10; i <= 10; i++) {
                    for (int y = horizon; y < h; y += 2) {
                        float p = (y - horizon) / (float) (h - horizon);
                        int x = (int) (w / 2f + i * (6 + p * w / 9f));
                        ctx.fill(x, y, x + 1, y + 2, Config.alpha(accent, 0.55f));
                    }
                }
            }
            case 8 -> {
                ctx.fillGradient(0, 0, w, h, Anim.mix(0xFF0B0A16, accent, 0.3f), 0xFF0B0A16);
                for (int i = 0; i < 28; i++) {
                    float s = 8 + i * 17 % 34;
                    float x = (float) ((i * 83.7) % w + Math.sin(t * 0.6 + i) * 10);
                    float y = (float) (h + s - (i * 59.1 + t * (8 + i % 7 * 4)) % (h + s * 2));
                    Ui.round(ctx, x, y, s, s, s / 2, Config.alpha(accent, 0.16f));
                    Ui.round(ctx, x + s * 0.22f, y + s * 0.2f, s * 0.18f, s * 0.18f, s * 0.09f, 0x55FFFFFF);
                }
            }
            case 9 -> {
                ctx.fillGradient(0, 0, w, h, 0xFF050818, 0xFF2A2350);
                stars(ctx, w, h, t, 60, 0.3);
                Ui.round(ctx, w * 0.8f, h * 0.12f, 26, 26, 13, 0xFFFFF1C2);
                int x = 0;
                for (int i = 0; x < w; i++) {
                    int bw = 26 + i * 29 % 30;
                    int bh = h / 6 + i * 53 % (h / 3);
                    ctx.fill(x, h - bh, x + bw - 2, h, 0xFF0B0A14);
                    for (int wy = h - bh + 5; wy < h - 5; wy += 9) {
                        for (int wx = x + 4; wx < x + bw - 7; wx += 7) {
                            int seed = wx * 31 + wy * 17;
                            if ((seed + (int) (t / 3 + seed % 5)) % 4 == 0) ctx.fill(wx, wy, wx + 3, wy + 4, 0xFFFFD76A);
                        }
                    }
                    x += bw;
                }
            }
            default -> {
                int bottom = Anim.mix(0xFF0C0A18, accent, 0.28f + 0.06f * (float) Math.sin(t * 0.5));
                ctx.fillGradient(0, 0, w, h, 0xFF07060E, bottom);
                stars(ctx, w, h, t, 90, 1.0);
                hills(ctx, w, h, Anim.mix(0xFF05040A, accent, 0.16f), 0.2, 63, 0);
                hills(ctx, w, h, Anim.mix(0xFF05040A, accent, 0.05f), 0.11, 41, 2.4);
            }
        }
    }

    /** Звёзды медленно плывут и мерцают. */
    private static void stars(DrawContext ctx, int w, int h, double t, int count, double drift) {
        for (int i = 0; i < count; i++) {
            float x = (float) ((i * 97.31 + t * (2 + i % 5) * drift) % w);
            float y = (float) ((i * 53.77) % (h * 0.8));
            float light = 0.25f + 0.55f * (float) Math.abs(Math.sin(t * 0.7 + i));
            float size = i % 11 == 0 ? 2f : 1f;
            Ui.round(ctx, x, y, size, size, size / 2, Config.alpha(0xFFFFFF, light));
        }
    }

    private static void hills(DrawContext ctx, int w, int h, int color, double level, double width, double shift) {
        for (int x = 0; x < w; x += 4) {
            double a = x / width + shift;
            int height = (int) (h * level + Math.sin(a) * h * 0.05 + Math.sin(a * 2.3) * h * 0.025);
            ctx.fill(x, h - height, x + 4, h, color);
        }
    }
}
