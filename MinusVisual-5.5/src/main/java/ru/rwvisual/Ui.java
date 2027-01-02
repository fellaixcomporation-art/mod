package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Свой стиль интерфейса: сглаженные скругления и не ванильный шрифт. */
public final class Ui {
    private static final Style FONT = Style.EMPTY.withFont(Identifier.of("rwvisual", "ui"));

    public static Text text(String s) {
        return Text.literal(Lang.t(s)).setStyle(FONT);
    }

    public static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(text(s));
    }

    public static String trim(String s, int max) {
        s = Lang.t(s);
        while (!s.isEmpty() && width(s) > max) s = s.substring(0, s.length() - 1);
        return s;
    }

    public static void draw(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(MinecraftClient.getInstance().textRenderer, text(s), x, y, color, false);
    }

    public static void center(DrawContext ctx, String s, int x, int y, int color) {
        draw(ctx, s, x - width(s) / 2, y, color);
    }

    /** Рисуем в настоящих пикселях экрана, чтобы углы были гладкими. */
    public static void round(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        float k = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        int x1 = Math.round(x * k);
        int y1 = Math.round(y * k);
        int x2 = Math.round((x + w) * k);
        int y2 = Math.round((y + h) * k);
        if (x2 <= x1 || y2 <= y1) return;
        int rad = Math.max(0, Math.min(Math.round(r * k), Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
        int alpha = color >>> 24;
        ctx.getMatrices().push();
        ctx.getMatrices().scale(1f / k, 1f / k, 1f);
        ctx.fill(x1, y1 + rad, x2, y2 - rad, color);
        for (int i = 0; i < rad; i++) {
            double dy = rad - i - 0.5;
            double inset = rad - Math.sqrt(rad * (double) rad - dy * dy);
            int full = (int) Math.ceil(inset);
            int edge = ((int) (alpha * (full - inset)) << 24) | (color & 0xFFFFFF);
            for (int row : new int[]{y1 + i, y2 - i - 1}) {
                ctx.fill(x1 + full, row, x2 - full, row + 1, color);
                if ((edge >>> 24) > 4) {
                    ctx.fill(x1 + full - 1, row, x1 + full, row + 1, edge);
                    ctx.fill(x2 - full, row, x2 - full + 1, row + 1, edge);
                }
            }
        }
        ctx.getMatrices().pop();
    }
}
