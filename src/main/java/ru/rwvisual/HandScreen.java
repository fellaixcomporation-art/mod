package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

/** Настройка кастомных рук. Панель слева, чтобы руки было видно сразу. */
public class HandScreen extends Screen {
    private static final int W = 214;
    private static final int H = 240;
    private static final int X = 6;

    private final Screen parent;
    private int hand;
    /** 0..4 - ползунки руки, 5 - сила, -1 - ничего. */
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
        button(ctx, X + 8, y + 24, 97, "Правая рука", hand == 0);
        button(ctx, X + 109, y + 24, 97, "Левая рука", hand == 1);
        for (int i = 0; i < Hands.NAMES.length; i++) {
            slider(ctx, y + 44 + i * 15, Hands.NAMES[i], Hands.VALUES[hand][i], Hands.MIN[i], Hands.MAX[i],
                    i == Hands.TURN ? "%.0f" : "%.2f");
        }
        Ui.draw(ctx, "Анимация удара (обе руки)", X + 10, y + 121, 0xFF9C9AAE);
        for (int i = 0; i < m.options.length; i++) {
            button(ctx, X + 8 + i % 2 * 101, y + 132 + i / 2 * 15, 97, m.options[i], i == m.option);
        }
        slider(ctx, y + 193, "Размах", Hands.power, 0.2f, 2f, "%.1f");
        button(ctx, X + 8, y + 209, 97, "Показать удар", false);
        button(ctx, X + 109, y + 209, 97, "Сбросить руку", false);
        button(ctx, X + 8, y + 224, 198, "Назад", true);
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
        float value = Hands.MIN[dragging] + part * (Hands.MAX[dragging] - Hands.MIN[dragging]);
        Hands.VALUES[hand][dragging] = Math.round(value * 100f) / 100f;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouse) {
        Module m = Module.CUSTOM_HAND;
        int y = top();
        if (inside(mx, my, X + W - 50, y + 5, 42)) m.enabled = !m.enabled;
        if (inside(mx, my, X + 8, y + 24, 97)) hand = 0;
        if (inside(mx, my, X + 109, y + 24, 97)) hand = 1;
        for (int i = 0; i < Hands.NAMES.length; i++) {
            if (inside(mx, my, X + 80, y + 44 + i * 15, 98)) dragging = i;
        }
        if (inside(mx, my, X + 80, y + 193, 98)) dragging = 5;
        // потянули ползунок - значит, хотят увидеть результат
        if (dragging >= 0) m.enabled = true;
        slide(mx);
        for (int i = 0; i < m.options.length; i++) {
            if (inside(mx, my, X + 8 + i % 2 * 101, y + 132 + i / 2 * 15, 97)) {
                m.option = i;
                m.enabled = true;
                showSwing();
            }
        }
        if (inside(mx, my, X + 8, y + 209, 97)) showSwing();
        if (inside(mx, my, X + 109, y + 209, 97)) Hands.reset(hand);
        Config.save();
        if (inside(mx, my, X + 8, y + 224, 198)) close();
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
