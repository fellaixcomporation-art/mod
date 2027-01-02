package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;

/** Палитра: квадрат насыщенности и яркости, полоса оттенка и поле для кода цвета. */
public class ColorScreen extends Screen {
    private static final int W = 230;
    private static final int H = 196;
    private static final int AREA_W = 206;
    private static final int AREA_H = 100;

    private final Screen parent;
    private final IntConsumer result;
    private float hue;
    private float saturation;
    private float value;
    private String hex;
    private int dragging;

    public ColorScreen(Screen parent, int start, IntConsumer result) {
        super(Text.literal("Палитра"));
        this.parent = parent;
        this.result = result;
        float[] hsb = java.awt.Color.RGBtoHSB((start >> 16) & 255, (start >> 8) & 255, start & 255, null);
        hue = hsb[0];
        saturation = hsb[1];
        value = hsb[2];
        hex = String.format("%06X", start & 0xFFFFFF);
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private static int hsb(float h, float s, float v) {
        return 0xFF000000 | java.awt.Color.HSBtoRGB(h, s, v);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        int color = hsb(hue, saturation, value);
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(color, 0.5f));
        Ui.round(ctx, x, y, W, H, 12, 0xF8100F18);
        Ui.draw(ctx, "Палитра", x + 12, y + 8, 0xFFFFFFFF);

        int ax = x + 12;
        int ay = y + 24;
        for (int i = 0; i < AREA_W; i++) {
            ctx.fillGradient(ax + i, ay, ax + i + 1, ay + AREA_H, hsb(hue, i / (AREA_W - 1f), 1f), 0xFF000000);
        }
        for (int i = 0; i < AREA_W; i++) {
            ctx.fill(ax + i, ay + AREA_H + 8, ax + i + 1, ay + AREA_H + 18, hsb(i / (float) AREA_W, 1f, 1f));
        }
        Ui.round(ctx, ax + saturation * AREA_W - 4, ay + (1f - value) * AREA_H - 4, 8, 8, 4, 0xFFFFFFFF);
        Ui.round(ctx, ax + saturation * AREA_W - 2.5f, ay + (1f - value) * AREA_H - 2.5f, 5, 5, 2.5f, color);
        Ui.round(ctx, ax + hue * AREA_W - 2, ay + AREA_H + 6, 4, 14, 2, 0xFFFFFFFF);

        Ui.round(ctx, ax, y + 150, 40, 18, 7, color);
        Ui.round(ctx, ax + 46, y + 150, 90, 18, 7, 0xFF1D1B29);
        Ui.draw(ctx, "# " + hex, ax + 54, y + 155, 0xFFFFFFFF);
        Ui.round(ctx, ax + 142, y + 150, 64, 18, 7, color);
        Ui.center(ctx, "Готово", ax + 174, y + 155, value > 0.7f && saturation < 0.5f ? 0xFF000000 : 0xFFFFFFFF);
        Ui.center(ctx, "Код цвета можно напечатать", width / 2, y + 178, 0xFF77758A);
    }

    private void drag(double mouseX, double mouseY) {
        float px = (float) Math.max(0, Math.min(1, (mouseX - left() - 12) / AREA_W));
        if (dragging == 1) {
            saturation = px;
            value = 1f - (float) Math.max(0, Math.min(1, (mouseY - top() - 24) / AREA_H));
        } else if (dragging == 2) {
            hue = Math.min(0.999f, px);
        }
        if (dragging != 0) hex = String.format("%06X", hsb(hue, saturation, value) & 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double rx = mouseX - left();
        double ry = mouseY - top();
        if (rx >= 12 && rx <= 12 + AREA_W && ry >= 24 && ry <= 24 + AREA_H) dragging = 1;
        if (rx >= 12 && rx <= 12 + AREA_W && ry >= 130 && ry <= 146) dragging = 2;
        drag(mouseX, mouseY);
        if (rx >= 154 && rx <= 218 && ry >= 150 && ry <= 168) close();
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        drag(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = 0;
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (Character.digit(chr, 16) >= 0) {
            hex = hex.length() >= 6 ? "" + Character.toUpperCase(chr) : hex + Character.toUpperCase(chr);
            if (hex.length() == 6) {
                int rgb = Integer.parseInt(hex, 16);
                float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
                hue = hsb[0];
                saturation = hsb[1];
                value = hsb[2];
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259 && !hex.isEmpty()) {
            hex = hex.substring(0, hex.length() - 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        result.accept(hsb(hue, saturation, value) & 0xFFFFFF);
        Config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
