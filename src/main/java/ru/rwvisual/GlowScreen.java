package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.Perspective;
import net.minecraft.text.Text;

/** Свечение: отдельно броня и инструменты, отдельно свои и противника. */
public class GlowScreen extends Screen {
    private static final int W = 214;
    private static final int H = 250;
    private static final int X = 6;

    private final Screen parent;
    private int tools;
    private int enemy;
    private int dragging = -1;
    private Perspective before;

    public GlowScreen(Screen parent) {
        super(Text.literal("Свечение"));
        this.parent = parent;
    }

    private int top() {
        return Math.max(2, (height - H) / 2);
    }

    private Glow.Set set() {
        return Glow.SETS[tools * 2 + enemy];
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Module m = Module.GLOW;
        Glow.Set s = set();
        int y = top();
        Ui.round(ctx, X, y, W, H, 12, 0xE8100F18);
        Ui.draw(ctx, "Свечение", X + 10, y + 9, 0xFFFFFFFF);
        button(ctx, X + W - 50, y + 5, 42, m.enabled ? "Вкл" : "Выкл", m.enabled);
        button(ctx, X + 8, y + 22, 97, "Броня", tools == 0);
        button(ctx, X + 109, y + 22, 97, "Меч и инструменты", tools == 1);
        button(ctx, X + 8, y + 37, 97, "Моё", enemy == 0);
        button(ctx, X + 109, y + 37, 97, "Противника", enemy == 1);
        button(ctx, X + 8, y + 54, 198, s.on ? "Здесь включено" : "Здесь выключено", s.on);
        for (int i = 0; i < Glow.STYLES.length; i++) {
            button(ctx, X + 8 + i % 3 * 67, y + 71 + i / 3 * 14, 64, Glow.STYLES[i], i == s.style);
        }
        swatches(ctx, y + 143, "Цвет 1", s.color);
        swatches(ctx, y + 159, "Цвет 2", s.color2);
        slider(ctx, y + 175, "Яркость", s.power, 0.1f, 1f);
        slider(ctx, y + 187, "Скорость", s.speed, 0.2f, 3f);
        button(ctx, X + 8, y + 202, 198, "Посмотреть на себя", before != null);
        button(ctx, X + 8, y + 218, 198, "Назад", true);
        Ui.center(ctx, Glow.check(), X + W / 2, y + 236, 0xFF9C9AAE);
    }

    private void slide(double mx) {
        if (dragging == 0) set().power = 0.1f + part(mx) * 0.9f;
        if (dragging == 1) set().speed = 0.2f + part(mx) * 2.8f;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouse) {
        Module m = Module.GLOW;
        int y = top();
        if (inside(mx, my, X + W - 50, y + 5, 42)) m.enabled = !m.enabled;
        if (inside(mx, my, X + 8, y + 22, 97)) tools = 0;
        if (inside(mx, my, X + 109, y + 22, 97)) tools = 1;
        if (inside(mx, my, X + 8, y + 37, 97)) enemy = 0;
        if (inside(mx, my, X + 109, y + 37, 97)) enemy = 1;
        Glow.Set s = set();
        if (inside(mx, my, X + 8, y + 54, 198)) s.on = !s.on;
        for (int i = 0; i < Glow.STYLES.length; i++) {
            if (inside(mx, my, X + 8 + i % 3 * 67, y + 71 + i / 3 * 14, 64)) {
                s.style = i;
                s.on = true;
                m.enabled = true;
            }
        }
        int first = swatch(mx, my, y + 143);
        if (first >= 0) s.color = first;
        int second = swatch(mx, my, y + 159);
        if (second >= 0) s.color2 = second;
        if (mx >= X + 76 && mx < X + 178) {
            if (my >= y + 175 && my < y + 187) dragging = 0;
            if (my >= y + 187 && my < y + 199) dragging = 1;
        }
        slide(mx);
        if (inside(mx, my, X + 8, y + 202, 198)) {
            if (before == null) {
                before = client.options.getPerspective();
                client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
            } else {
                client.options.setPerspective(before);
                before = null;
            }
        }
        Config.save();
        if (inside(mx, my, X + 8, y + 218, 198)) close();
        return true;
    }

    @Override
    public void removed() {
        if (before != null) client.options.setPerspective(before);
        before = null;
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
