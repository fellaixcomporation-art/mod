package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Настройка неба и тумана. Фон прозрачный, изменения видно сразу. */
public class SkyScreen extends Screen {
    private record Preset(String name, int sky, int fog, float near, float far) {}

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static final Preset[] PRESETS = {
            new Preset("Закат", 0x6A3D8F, 0xF2915A, 0.3f, 1f),
            new Preset("Розовое", 0xF49AC1, 0xFFD6E8, 0.35f, 1f),
            new Preset("Неон", 0x160B3A, 0x7B2FF7, 0.2f, 0.9f),
            new Preset("Кровавое", 0x3A0508, 0x9E1B1B, 0.15f, 0.8f),
            new Preset("Мятное", 0x3FBFA8, 0xCFF7E8, 0.4f, 1.1f),
            new Preset("Космос", 0x020208, 0x0D1030, 0.5f, 1.1f),
            new Preset("Туман", 0x9AA6B2, 0xC9D1D9, 0.02f, 0.45f),
            new Preset("Ясное", 0x78A7FF, 0xC0D8FF, 0.8f, 1.2f)};
    private static final int W = 250;
    private static final int H = 196;

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private int dragging = -1;

    public SkyScreen(Screen parent) {
        super(Text.literal("MinusVisual"));
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return Math.max(4, height - H - 24);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // без затемнения, чтобы видеть небо
    }

    private void chip(DrawContext ctx, int x, int y, int w, String text, int color, int mx, int my, Runnable action) {
        Hit hit = new Hit(x, y, w, 16, action);
        Ui.round(ctx, x, y, w, 16, 7, hit.has(mx, my) ? Anim.mix(color, 0xFFFFFFFF, 0.2f) : color);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + 4, 0xFFFFFFFF);
        hits.add(hit);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        hits.clear();
        int x = left();
        int y = top();
        int accent = Config.accent();
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(accent, 0.5f));
        Ui.round(ctx, x, y, W, H, 12, 0xE8100F18);
        Ui.draw(ctx, "Своё небо", x + 10, y + 10, 0xFFFFFFFF);
        boolean on = Module.CUSTOM_SKY.enabled;
        chip(ctx, x + W - 62, y + 6, 52, on ? "Вкл" : "Выкл", on ? accent : 0xFF2A263B, mouseX, mouseY,
                () -> Module.CUSTOM_SKY.enabled = !Module.CUSTOM_SKY.enabled);

        for (int i = 0; i < PRESETS.length; i++) {
            Preset preset = PRESETS[i];
            chip(ctx, x + 8 + i % 4 * 59, y + 28 + i / 4 * 19, 56, preset.name, 0xFF2A263B, mouseX, mouseY, () -> {
                Config.skyRgb = preset.sky;
                Config.fogRgb = preset.fog;
                Config.fogNear = preset.near;
                Config.fogFar = preset.far;
                Config.skyPaint = Config.fogPaint = true;
                Module.CUSTOM_SKY.enabled = true;
            });
        }

        row(ctx, x, y + 72, "Цвет неба", Config.skyPaint, Config.skyRgb, mouseX, mouseY,
                () -> Config.skyPaint = !Config.skyPaint,
                () -> client.setScreen(new ColorScreen(this, Config.skyRgb, rgb -> {
                    Config.skyRgb = rgb;
                    Config.skyPaint = true;
                })));
        row(ctx, x, y + 92, "Туман", Config.fogPaint, Config.fogRgb, mouseX, mouseY,
                () -> Config.fogPaint = !Config.fogPaint,
                () -> client.setScreen(new ColorScreen(this, Config.fogRgb, rgb -> {
                    Config.fogRgb = rgb;
                    Config.fogPaint = true;
                })));

        slider(ctx, x, y + 118, "Туман от", Config.fogNear);
        slider(ctx, x, y + 138, "Туман до", (Config.fogFar - 0.2f));
        Ui.center(ctx, "Чем левее ползунки, тем ближе туман", x + W / 2, y + 156, 0xFF77758A);
        chip(ctx, x + W / 2 - 45, y + H - 22, 90, "Готово", accent, mouseX, mouseY, this::close);
    }

    private void row(DrawContext ctx, int x, int y, String name, boolean on, int rgb, int mx, int my,
                     Runnable toggle, Runnable pick) {
        Ui.draw(ctx, name, x + 10, y + 4, 0xFFBBB9CC);
        chip(ctx, x + 86, y, 60, on ? "Свой" : "Игровой", on ? Config.accent() : 0xFF2A263B, mx, my, toggle);
        Ui.round(ctx, x + 154, y, 16, 16, 8, 0xFF000000 | rgb);
        chip(ctx, x + 176, y, 64, "Палитра", 0xFF2A263B, mx, my, pick);
    }

    private void slider(DrawContext ctx, int x, int y, String name, float part) {
        Ui.draw(ctx, name, x + 10, y + 2, 0xFFBBB9CC);
        float p = Math.max(0f, Math.min(1f, part));
        Ui.round(ctx, x + 80, y + 4, 150, 4, 2, 0xFF35324A);
        Ui.round(ctx, x + 80, y + 4, 150 * p, 4, 2, Config.accent());
        Ui.round(ctx, x + 80 + 150 * p - 4.5f, y + 1.5f, 9, 9, 4.5f, 0xFFFFFFFF);
    }

    private void slide(double mouseX) {
        float part = (float) Math.max(0, Math.min(1, (mouseX - left() - 80) / 150));
        if (dragging == 0) Config.fogNear = part;
        if (dragging == 1) Config.fogFar = 0.2f + part;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < 2; i++) {
            if (mx >= left() + 74 && mx < left() + 236 && my >= top() + 116 + i * 20 && my < top() + 130 + i * 20) {
                dragging = i;
                slide(mx);
                return true;
            }
        }
        for (Hit hit : hits) {
            if (hit.has(mx, my)) {
                hit.action.run();
                Config.save();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging >= 0) slide(mx);
        return dragging >= 0;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        Config.save();
        return true;
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
