package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Меню в три колонки. ЛКМ включает и выключает функцию. */
public class MenuScreen extends Screen {
    private static final int COL = 150;
    private static final int ROW = 16;
    private static final int GAP = 6;

    public MenuScreen() {
        super(Text.literal("RW Visual"));
    }

    private int left() {
        return (width - (COL * 3 + GAP * 2)) / 2;
    }

    private int top() {
        return Math.max(20, (height - 13 * ROW) / 2);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xA0000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        for (Module.Category category : Module.Category.values()) {
            int y = top();
            ctx.fill(x, y, x + COL, y + ROW, Config.accent());
            ctx.drawCenteredTextWithShadow(textRenderer, category.title, x + COL / 2, y + 4, 0xFFFFFFFF);
            y += ROW;
            for (Module m : Module.values()) {
                if (m.category != category) continue;
                boolean hover = inside(mouseX, mouseY, x, y, COL, ROW);
                ctx.fill(x, y, x + COL, y + ROW, hover ? 0xF02A2A3A : 0xE0151520);
                if (m.enabled) ctx.fill(x, y, x + 2, y + ROW, Config.accent());
                ctx.drawTextWithShadow(textRenderer, m.title, x + 7, y + 4, m.enabled ? 0xFFFFFFFF : 0xFF808090);
                y += ROW;
            }
            x += COL + GAP;
        }
        int by = top() + 11 * ROW + 8;
        ctx.fill(width / 2 - 60, by, width / 2 + 60, by + ROW, Config.accent());
        ctx.drawCenteredTextWithShadow(textRenderer, "Сменить цвет", width / 2, by + 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = left();
        for (Module.Category category : Module.Category.values()) {
            int y = top() + ROW;
            for (Module m : Module.values()) {
                if (m.category != category) continue;
                if (inside(mouseX, mouseY, x, y, COL, ROW)) {
                    m.enabled = !m.enabled;
                    Config.save();
                    return true;
                }
                y += ROW;
            }
            x += COL + GAP;
        }
        if (inside(mouseX, mouseY, width / 2 - 60, top() + 11 * ROW + 8, 120, ROW)) {
            Config.color = (Config.color + 1) % Config.COLORS.length;
            Config.save();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (RwVisual.menuKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
