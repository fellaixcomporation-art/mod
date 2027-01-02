package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Размеры предметов ФТ или ХВ хелпера: можно поправить вручную. */
public class HelperScreen extends Screen {
    private static final int W = 270;

    private final Module module;
    private final Screen parent;

    public HelperScreen(Module module, Screen parent) {
        super(Text.literal(module.title));
        this.module = module;
        this.parent = parent;
    }

    private int panelHeight() {
        return 78 + Helpers.of(module).size() * 20;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - panelHeight()) / 2;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        Ui.round(ctx, x, y, W, panelHeight(), 12, 0xF8100F18);
        Ui.draw(ctx, module.title, x + 12, y + 11, 0xFFFFFFFF);
        button(ctx, x + W - 62, y + 7, 52, module.enabled ? "Вкл" : "Выкл", module.enabled);
        Ui.draw(ctx, "Возьмите предмет в руку, и появится зона", x + 12, y + 28, 0xFF9C9AAE);
        List<Helpers.Kind> kinds = Helpers.of(module);
        for (int i = 0; i < kinds.size(); i++) {
            Helpers.Kind kind = kinds.get(i);
            int row = y + 44 + i * 20;
            Integer own = Helpers.OWN.get(kind.id());
            Ui.draw(ctx, kind.title(), x + 12, row + 4, 0xFFFFFFFF);
            String value = Helpers.describe(kind.shape(), own == null ? kind.size() : own)
                    + (own == null && !kind.known() ? " ?" : "");
            Ui.draw(ctx, value, x + 112, row + 4, own != null ? Config.accent() : 0xFFBBB9CC);
            button(ctx, x + 190, row, 18, "-", false);
            button(ctx, x + 211, row, 18, "+", false);
            button(ctx, x + 232, row, 28, "Авто", own == null);
        }
        int bottom = y + panelHeight() - 26;
        button(ctx, x + 10, bottom, 120, "Цвет и вид", false);
        button(ctx, x + W - 130, bottom, 120, "Назад", true);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 16, 7, active ? Config.of(module) : 0xFF2A263B);
        Ui.center(ctx, text, x + w / 2, y + 4, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w) {
        return mx >= x && mx < x + w && my >= y && my < y + 16;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouse) {
        int x = left();
        int y = top();
        if (inside(mx, my, x + W - 62, y + 7, 52)) module.enabled = !module.enabled;
        List<Helpers.Kind> kinds = Helpers.of(module);
        for (int i = 0; i < kinds.size(); i++) {
            Helpers.Kind kind = kinds.get(i);
            int row = y + 44 + i * 20;
            int size = Helpers.OWN.getOrDefault(kind.id(), kind.size());
            if (inside(mx, my, x + 190, row, 18)) Helpers.OWN.put(kind.id(), Math.max(1, size - 1));
            if (inside(mx, my, x + 211, row, 18)) Helpers.OWN.put(kind.id(), Math.min(64, size + 1));
            if (inside(mx, my, x + 232, row, 28)) Helpers.OWN.remove(kind.id());
        }
        int bottom = y + panelHeight() - 26;
        Config.save();
        if (inside(mx, my, x + 10, bottom, 120)) client.setScreen(new SettingsScreen(module, this));
        if (inside(mx, my, x + W - 130, bottom, 120)) close();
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
