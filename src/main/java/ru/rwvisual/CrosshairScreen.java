package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Галерея прицелов и редактор своего. */
public class CrosshairScreen extends Screen {
    private static final int W = 372;
    private static final int H = 244;
    private static final int CELL = 8;

    private final Screen parent;
    private boolean mirror = true;
    /** 1 - рисуем, 0 - стираем, -1 - ничего. */
    private int painting = -1;

    public CrosshairScreen(Screen parent) {
        super(Text.literal("Прицелы"));
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private int editorX() {
        return left() + 14;
    }

    private int editorY() {
        return top() + 116;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Module m = Module.CROSSHAIR;
        int x = left();
        int y = top();
        int color = Config.of(m);
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(color, 0.4f));
        Ui.round(ctx, x, y, W, H, 12, 0xF8100F18);
        Ui.draw(ctx, "Прицелы: " + m.options[m.option], x + 12, y + 8, 0xFFFFFFFF);

        for (int i = 0; i < m.options.length; i++) {
            int cx = x + 10 + i % 8 * 44;
            int cy = y + 22 + i / 8 * 44;
            boolean hover = inside(mouseX, mouseY, cx, cy, 40, 40);
            if (i == m.option) Ui.round(ctx, cx - 1, cy - 1, 42, 42, 9, color);
            Ui.round(ctx, cx, cy, 40, 40, 8, hover ? 0xFF2D2942 : 0xFF1A1826);
            Crosshairs.draw(ctx, i, cx + 5, cy + 5, 2, color);
        }

        Ui.draw(ctx, "Свой: ЛКМ рисует, ПКМ стирает", x + 14, y + 112 - 2, 0xFF9C9AAE);
        int ex = editorX();
        int ey = editorY() + 5;
        Ui.round(ctx, ex - 4, ey - 4, 15 * CELL + 8, 15 * CELL + 8, 6, 0xFF07060C);
        for (int row = 0; row < 15; row++) {
            for (int col = 0; col < 15; col++) {
                int fill = Crosshairs.custom[row * 15 + col] ? color
                        : col == 7 || row == 7 ? 0xFF2A263B : 0xFF1A1826;
                ctx.fill(ex + col * CELL, ey + row * CELL, ex + col * CELL + CELL - 1, ey + row * CELL + CELL - 1, fill);
            }
        }

        button(ctx, x + 150, y + 122, "Зеркало: " + (mirror ? "вкл" : "выкл"), mirror, color);
        button(ctx, x + 150, y + 142, "Скопировать выбранный", false, color);
        button(ctx, x + 150, y + 162, "Очистить", false, color);
        button(ctx, x + 150, y + 182, "Цвет и размер", false, color);
        button(ctx, x + 150, y + 202, "Прицел: " + (m.enabled ? "включён" : "выключен"), m.enabled, color);
        button(ctx, x + 150, y + 222, "Назад", true, color);

        Ui.round(ctx, x + 292, y + 134, 66, 66, 8, 0xFF3A4A3A);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + 325f, y + 167f, 0f);
        ctx.getMatrices().scale(m.size, m.size, 1f);
        Crosshairs.draw(ctx, m.option, -7, -7, 1, color);
        ctx.getMatrices().pop();
        Ui.center(ctx, "Как в игре", x + 325, y + 204, 0xFF9C9AAE);
    }

    private void button(DrawContext ctx, int x, int y, String text, boolean active, int color) {
        Ui.round(ctx, x, y, 132, 17, 7, active ? Config.alpha(color, 0.8f) : 0xFF2A263B);
        Ui.center(ctx, text, x + 66, y + 5, 0xFFFFFFFF);
    }

    private boolean paint(double mouseX, double mouseY) {
        int col = (int) Math.floor((mouseX - editorX()) / CELL);
        int row = (int) Math.floor((mouseY - editorY() - 5) / CELL);
        if (painting < 0 || col < 0 || col >= 15 || row < 0 || row >= 15) return false;
        boolean value = painting == 1;
        set(col, row, value);
        if (mirror) {
            set(14 - col, row, value);
            set(col, 14 - row, value);
            set(14 - col, 14 - row, value);
        }
        Module.CROSSHAIR.option = Crosshairs.customIndex();
        Module.CROSSHAIR.enabled = true;
        return true;
    }

    private void set(int col, int row, boolean value) {
        Crosshairs.custom[row * 15 + col] = value;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Module m = Module.CROSSHAIR;
        int x = left();
        int y = top();
        painting = button == 1 ? 0 : 1;
        if (paint(mouseX, mouseY)) return true;
        painting = -1;
        for (int i = 0; i < m.options.length; i++) {
            if (inside(mouseX, mouseY, x + 10 + i % 8 * 44, y + 22 + i / 8 * 44, 40, 40)) {
                m.option = i;
                m.enabled = true;
            }
        }
        if (inside(mouseX, mouseY, x + 150, y + 122, 132, 17)) mirror = !mirror;
        if (inside(mouseX, mouseY, x + 150, y + 142, 132, 17) && m.option != Crosshairs.customIndex()) {
            for (int row = 0; row < 15; row++) {
                for (int col = 0; col < 15; col++) set(col, row, Crosshairs.pixel(m.option, col, row));
            }
            m.option = Crosshairs.customIndex();
        }
        if (inside(mouseX, mouseY, x + 150, y + 162, 132, 17)) {
            java.util.Arrays.fill(Crosshairs.custom, false);
            m.option = Crosshairs.customIndex();
        }
        if (inside(mouseX, mouseY, x + 150, y + 182, 132, 17)) client.setScreen(new SettingsScreen(m, this));
        if (inside(mouseX, mouseY, x + 150, y + 202, 132, 17)) m.enabled = !m.enabled;
        if (inside(mouseX, mouseY, x + 150, y + 222, 132, 17)) close();
        Config.save();
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        paint(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        painting = -1;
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
