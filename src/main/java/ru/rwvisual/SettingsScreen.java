package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Отдельное окно настройки одной функции: вариант, цвет, размер, скорость. */
public class SettingsScreen extends Screen {
    private static final int W = 260;
    private static final int H = 190;

    private final Module module;
    private final Screen parent;
    private int dragging;

    public SettingsScreen(Module module, Screen parent) {
        super(Text.literal(module.title));
        this.module = module;
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        ctx.fill(x, y, x + W, y + H, 0xF0111019);
        ctx.fill(x, y, x + W, y + 2, Config.of(module));
        ctx.drawTextWithShadow(textRenderer, module.title, x + 10, y + 11, 0xFFFFFFFF);
        button(ctx, x + W - 60, y + 6, 50, module.enabled ? "Вкл" : "Выкл", module.enabled);

        ctx.drawTextWithShadow(textRenderer, "Вариант", x + 10, y + 36, 0xFF9C9AAE);
        if (module.options.length == 0) {
            ctx.drawTextWithShadow(textRenderer, "один", x + 70, y + 36, 0xFF66647A);
        }
        for (int i = 0; i < module.options.length; i++) {
            button(ctx, x + 10 + i * 49, y + 48, 47, module.options[i], i == module.option);
        }

        ctx.drawTextWithShadow(textRenderer, "Цвет (первый - тема, R - радуга)", x + 10, y + 72, 0xFF9C9AAE);
        for (int i = 0; i <= Config.PALETTE.length + 1; i++) {
            int cx = x + 10 + i * 24;
            int color = i - 1;
            if (module.color == color) ctx.fill(cx - 2, y + 82, cx + 20, y + 104, 0xFFFFFFFF);
            int fill = color < 0 ? Config.accent() : color < Config.PALETTE.length ? Config.PALETTE[color] : 0xFF2A263B;
            ctx.fill(cx, y + 84, cx + 18, y + 102, fill);
            if (color < 0) ctx.drawCenteredTextWithShadow(textRenderer, "T", cx + 9, y + 89, 0xFFFFFFFF);
            if (color == Config.PALETTE.length) ctx.drawCenteredTextWithShadow(textRenderer, "R", cx + 9, y + 89, 0xFFFFFFFF);
        }

        slider(ctx, y + 112, "Размер", module.size);
        slider(ctx, y + 134, "Скорость", module.speed);
        button(ctx, x + W / 2 - 40, y + H - 24, 80, "Назад", true);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        ctx.fill(x, y, x + w, y + 16, active ? Config.of(module) : 0xFF2A263B);
        ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(text, w - 2), x + w / 2, y + 4, 0xFFFFFFFF);
    }

    /** Значения от 0.5 до 2.0. */
    private void slider(DrawContext ctx, int y, String name, float value) {
        int x = left();
        ctx.drawTextWithShadow(textRenderer, name, x + 10, y + 4, 0xFF9C9AAE);
        ctx.fill(x + 70, y + 7, x + 210, y + 9, 0xFF35324A);
        int knob = x + 70 + (int) ((value - 0.5f) / 1.5f * 140);
        ctx.fill(x + 70, y + 7, knob, y + 9, Config.of(module));
        ctx.fill(knob - 3, y + 3, knob + 3, y + 13, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, String.format("%.1f", value), x + 220, y + 4, 0xFFFFFFFF);
    }

    private void slide(double mouseX) {
        float value = 0.5f + (float) Math.max(0, Math.min(1, (mouseX - left() - 70) / 140)) * 1.5f;
        if (dragging == 1) module.size = value;
        if (dragging == 2) module.speed = value;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left();
        int y = top();
        if (inside(mouseX, mouseY, x + W - 60, y + 6, 50, 16)) {
            module.enabled = !module.enabled;
            Hud.notify(module);
        }
        for (int i = 0; i < module.options.length; i++) {
            if (inside(mouseX, mouseY, x + 10 + i * 49, y + 48, 47, 16)) {
                module.option = i;
                if (module == Module.HIT_SOUND && client.player != null) Effects.playHitSound(client.player);
            }
        }
        for (int i = 0; i <= Config.PALETTE.length + 1; i++) {
            if (inside(mouseX, mouseY, x + 10 + i * 24, y + 84, 18, 18)) module.color = i - 1;
        }
        if (inside(mouseX, mouseY, x + 66, y + 112, 148, 16)) dragging = 1;
        if (inside(mouseX, mouseY, x + 66, y + 134, 148, 16)) dragging = 2;
        slide(mouseX);
        if (inside(mouseX, mouseY, x + W / 2 - 40, y + H - 24, 80, 16)) close();
        Config.save();
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        slide(mouseX);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = 0;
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
