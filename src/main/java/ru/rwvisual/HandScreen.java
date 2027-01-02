package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

/** Настройка кастомных рук. Панель слева, чтобы руки было видно сразу. */
public class HandScreen extends Screen {
    private static final int W = 214;
    private static final int H = 238;
    private static final int X = 6;

    private final Screen parent;
    private int hand;
    /** 0..4 - ползунки руки, 5 - размах, 6 - скорость, -1 - ничего. */
    private int dragging = -1;

    public HandScreen(Screen parent) {
        super(Text.literal("Кастомные руки"));
        this.parent = parent;
    }

    private int top() {
        return Math.max(2, (height - H) / 2);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Module m = Module.CUSTOM_HAND;
        int y = top();
        Ui.round(ctx, X, y, W, H, 12, 0xE8100F18);
        Ui.draw(ctx, m.title, X + 10, y + 9, 0xFFFFFFFF);
        button(ctx, X + W - 50, y + 5, 42, m.enabled ? "Вкл" : "Выкл", m.enabled);
        button(ctx, X + 8, y + 22, 97, "Правая рука", hand == 0);
        button(ctx, X + 109, y + 22, 97, "Левая рука", hand == 1);
        for (int i = 0; i < Hands.NAMES.length; i++) {
            slider(ctx, y + 37 + i * 12, Hands.NAMES[i], Hands.VALUES[hand][i], Hands.MIN[i], Hands.MAX[i],
                    i == Hands.TURN ? "%.0f" : "%.2f");
        }
        Ui.draw(ctx, "Анимация удара (обе руки)", X + 10, y + 99, 0xFF9C9AAE);
        for (int i = 0; i < m.options.length; i++) {
            button(ctx, X + 8 + i % 3 * 67, y + 109 + i / 3 * 14, 64, m.options[i], i == m.option);
        }
        slider(ctx, y + 166, "Размах", Hands.power, 0.2f, 2f, "%.1f");
        slider(ctx, y + 178, "Скорость", Hands.speed, 0.4f, 2.5f, "%.1f");
        String[] idle = {"В покое: нет", "Парение", "Кружение"};
        button(ctx, X + 8, y + 191, 97, idle[Hands.idle], Hands.idle > 0);
        button(ctx, X + 109, y + 191, 97, "Не опускать", Hands.noDrop);
        button(ctx, X + 8, y + 206, 97, "Показать удар", false);
        button(ctx, X + 109, y + 206, 97, "Сбросить руку", false);
        button(ctx, X + 8, y + 221, 198, "Назад", true);
    }

    private void slider(DrawContext ctx, int y, String name, float value, float min, float max, String format) {
        Ui.draw(ctx, Ui.trim(name, 70), X + 10, y + 3, 0xFF9C9AAE);
        float part = (value - min) / (max - min);
        Ui.round(ctx, X + 84, y + 5, 90, 4, 2, 0xFF35324A);
        Ui.round(ctx, X + 84 + 90 * part - 4, y + 3, 8, 8, 4, 0xFFFFFFFF);
        Ui.draw(ctx, String.format(format, value), X + 182, y + 3, 0xFFFFFFFF);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 13, 6, active ? Config.accent() : 0xFF2A263B);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + 3, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w) {
        return mx >= x && mx < x + w && my >= y && my < y + 13;
    }

    private void slide(double mx) {
        if (dragging < 0) return;
        float part = (float) Math.max(0, Math.min(1, (mx - X - 84) / 90));
        if (dragging == 5) {
            Hands.power = 0.2f + part * 1.8f;
            return;
        }
        if (dragging == 6) {
            Hands.speed = 0.4f + part * 2.1f;
            return;
        }
        float value = Hands.MIN[dragging] + part * (Hands.MAX[dragging] - Hands.MIN[dragging]);
        Hands.VALUES[hand][dragging] = Math.round(value * 100f) / 100f;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouse) {
        Module m = Module.CUSTOM_HAND;
        int y = top();
        if (inside(mx, my, X + W - 50, y + 5, 42)) m.enabled = !m.enabled;
        if (inside(mx, my, X + 8, y + 22, 97)) hand = 0;
        if (inside(mx, my, X + 109, y + 22, 97)) hand = 1;
        for (int i = 0; i < Hands.NAMES.length; i++) {
            if (my >= y + 37 + i * 12 && my < y + 49 + i * 12 && mx >= X + 80 && mx < X + 178) dragging = i;
        }
        if (mx >= X + 80 && mx < X + 178) {
            if (my >= y + 166 && my < y + 178) dragging = 5;
            if (my >= y + 178 && my < y + 190) dragging = 6;
        }
        // потянули ползунок - значит, хотят увидеть результат
        if (dragging >= 0) m.enabled = true;
        slide(mx);
        for (int i = 0; i < m.options.length; i++) {
            if (inside(mx, my, X + 8 + i % 3 * 67, y + 109 + i / 3 * 14, 64)) {
                m.option = i;
                m.enabled = true;
                showSwing();
            }
        }
        if (inside(mx, my, X + 8, y + 191, 97)) Hands.idle = (Hands.idle + 1) % 3;
        if (inside(mx, my, X + 109, y + 191, 97)) Hands.noDrop = !Hands.noDrop;
        if (inside(mx, my, X + 8, y + 206, 97)) showSwing();
        if (inside(mx, my, X + 109, y + 206, 97)) Hands.reset(hand);
        Config.save();
        if (inside(mx, my, X + 8, y + 221, 198)) close();
        return true;
    }

    /** Обычный взмах, как при клике мышью. Левая вкладка показывает ту руку, что слева. */
    private void showSwing() {
        if (client.player == null) return;
        boolean rightMain = client.player.getMainArm() == net.minecraft.util.Arm.RIGHT;
        client.player.swingHand(rightMain == (hand == 0) ? Hand.MAIN_HAND : Hand.OFF_HAND);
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
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
