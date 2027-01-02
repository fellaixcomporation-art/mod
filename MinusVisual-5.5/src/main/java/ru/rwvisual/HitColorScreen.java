package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Цвет противника при ударе и крите. */
public class HitColorScreen extends Screen {
    private static final int W = 214;
    private static final int H = 158;
    private static final int X = 6;

    private final Screen parent;
    private int dragging = -1;

    public HitColorScreen(Screen parent) {
        super(Text.literal("Хит колор"));
        this.parent = parent;
    }

    private int top() {
        return Math.max(2, (height - H) / 2);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Module m = Module.HIT_COLOR;
        int y = top();
        Ui.round(ctx, X, y, W, H, 12, 0xE8100F18);
        Ui.draw(ctx, "Хит колор", X + 10, y + 9, 0xFFFFFFFF);
        button(ctx, X + W - 50, y + 5, 42, m.enabled ? "Вкл" : "Выкл", m.enabled);
        Ui.draw(ctx, "Что красить у противника", X + 10, y + 25, 0xFF9C9AAE);
        for (int i = 0; i < m.options.length; i++) {
            button(ctx, X + 8 + i * 67, y + 37, 64, m.options[i], i == m.option);
        }
        swatches(ctx, y + 56, "Удар", Glow.hitRgb);
        swatches(ctx, y + 74, "Крит", Glow.critRgb);
        slider(ctx, y + 94, "Яркость", Glow.hitPower, 0.2f, 1f);
        slider(ctx, y + 110, "Время, сек", Glow.hitTime, 0.1f, 2f);
        button(ctx, X + 8, y + 136, 198, "Назад", true);
    }

    private void slide(double mx) {
        if (dragging == 0) Glow.hitPower = 0.2f + part(mx) * 0.8f;
        if (dragging == 1) Glow.hitTime = 0.1f + part(mx) * 1.9f;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouse) {
        Module m = Module.HIT_COLOR;
        int y = top();
        if (inside(mx, my, X + W - 50, y + 5, 42)) m.enabled = !m.enabled;
        for (int i = 0; i < m.options.length; i++) {
            if (inside(mx, my, X + 8 + i * 67, y + 37, 64)) {
                m.option = i;
                m.enabled = true;
            }
        }
        int hit = swatch(mx, my, y + 56);
        if (hit >= 0) Glow.hitRgb = hit;
        int crit = swatch(mx, my, y + 74);
        if (crit >= 0) Glow.critRgb = crit;
        if (mx >= X + 76 && mx < X + 178) {
            if (my >= y + 94 && my < y + 106) dragging = 0;
            if (my >= y + 110 && my < y + 122) dragging = 1;
        }
        slide(mx);
        Config.save();
        if (inside(mx, my, X + 8, y + 136, 198)) close();
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 13, 6, active ? Config.accent() : 0xFF2A263B);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + 3, 0xFFFFFFFF);
    }

    private void swatches(DrawContext ctx, int y, String name, int selected) {
        Ui.draw(ctx, Ui.trim(name, 44), X + 10, y + 3, 0xFF9C9AAE);
        for (int i = 0; i < Glow.SWATCHES.length; i++) {
            int x = X + 58 + i * 15;
            if (Glow.SWATCHES[i] == selected) Ui.round(ctx, x - 1, y, 14, 14, 5, 0xFFFFFFFF);
            Ui.round(ctx, x, y + 1, 12, 12, 4, 0xFF000000 | Glow.SWATCHES[i]);
        }
    }

    private static int swatch(double mx, double my, int y) {
        if (my < y || my >= y + 14 || mx < X + 58) return -1;
        int i = (int) (mx - X - 58) / 15;
        return i < Glow.SWATCHES.length ? Glow.SWATCHES[i] : -1;
    }

    private void slider(DrawContext ctx, int y, String name, float value, float min, float max) {
        Ui.draw(ctx, Ui.trim(name, 66), X + 10, y + 3, 0xFF9C9AAE);
        float part = (value - min) / (max - min);
        Ui.round(ctx, X + 80, y + 5, 94, 4, 2, 0xFF35324A);
        Ui.round(ctx, X + 80 + 94 * part - 4, y + 3, 8, 8, 4, 0xFFFFFFFF);
        Ui.draw(ctx, String.format("%.1f", value), X + 182, y + 3, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w) {
        return mx >= x && mx < x + w && my >= y && my < y + 13;
    }

    private static float part(double mx) {
        return (float) Math.max(0, Math.min(1, (mx - X - 80) / 94));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
    }

    @Override
    public boolean mouseDragged(double mx, double my, int mouse, double dx, double dy) {
        slide(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int mouse) {
        dragging = -1;
        Config.save();
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
