package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

/** Окно настройки одной функции. */
public class SettingsScreen extends Screen {
    private static final int W = 276;
    private static final int H = 214;
    private static final String[] SLIDERS = {"Размер", "Скорость", "Видимость", "Количество"};

    private final Module module;
    private final Screen parent;
    private int dragging = -1;
    private boolean binding;

    public SettingsScreen(Module module, Screen parent) {
        super(Text.literal(module.title));
        this.module = module;
        this.parent = parent;
    }

    public static String keyName(int code) {
        if (code >= 1000) return "Мышь " + (code - 999);
        return InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
    }

    /** У 3D-визуалов есть второй цвет и высота. */
    private boolean styled() {
        return switch (module) {
            case WINGS, ORBIT, AURA, HELIX, GYRO, STARS_RING, HALO, CHINA_HAT, TARGET_RING, JUMP_CIRCLE,
                    TRAIL, AMBIENT, HIT_PARTICLES, KILL_EFFECT -> true;
            default -> false;
        };
    }

    private int more() {
        return styled() ? 36 : 0;
    }

    private int left() {
        return (width - W) / 2;
    }

    /** Сдвиг вниз под дополнительные ряды вариантов и выбор слотов. */
    private int extra() {
        if (module == Module.CROSSHAIR) return 0;
        int rows = Math.max(1, (module.options.length + 4) / 5);
        return (rows - 1) * 19 + (module == Module.DROP_LOCK ? 24 : 0);
    }

    private int top() {
        return (height - H - extra() - more()) / 2;
    }

    private int sliders() {
        return module == Module.MOTION_BLUR ? 1 : SLIDERS.length;
    }

    private float min(int i) {
        if (module == Module.MOTION_BLUR) return 0f;
        return i == 2 ? 0.2f : 0.5f;
    }

    private float max(int i) {
        if (module == Module.MOTION_BLUR) return 100f;
        return i == 0 ? 2.5f : i == 2 ? 1f : 2f;
    }

    private float value(int i) {
        if (module == Module.MOTION_BLUR) return module.power;
        return switch (i) {
            case 0 -> module.owner().size;
            case 1 -> module.speed;
            case 2 -> module.owner().alpha;
            default -> module.amount;
        };
    }

    private void set(int i, float value) {
        if (module == Module.MOTION_BLUR) {
            module.power = Math.round(value);
            return;
        }
        switch (i) {
            case 0 -> module.owner().size = value;
            case 1 -> module.speed = value;
            case 2 -> module.owner().alpha = value;
            default -> module.amount = value;
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x70000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        Ui.round(ctx, x - 1, y - 1, W + 2, H + extra() + more() + 2, 13, Config.alpha(Config.of(module), 0.45f));
        Ui.round(ctx, x, y, W, H + extra() + more(), 12, 0xF8100F18);
        Ui.draw(ctx, module.title, x + 12, y + 11, 0xFFFFFFFF);
        button(ctx, x + W - 62, y + 7, 52, module.enabled ? "Вкл" : "Выкл", module.enabled);

        Ui.draw(ctx, "Вариант", x + 12, y + 31, 0xFF9C9AAE);
        if (module.options.length == 0) Ui.draw(ctx, "только один", x + 66, y + 31, 0xFF66647A);
        if (module == Module.CROSSHAIR) Ui.draw(ctx, "выбирается в галерее прицелов", x + 66, y + 31, 0xFF66647A);
        for (int i = 0; module != Module.CROSSHAIR && i < module.options.length; i++) {
            button(ctx, x + 10 + i % 5 * 52, y + 42 + i / 5 * 19, 49, module.options[i], i == module.option);
        }

        if (module == Module.DROP_LOCK) {
            Ui.draw(ctx, "Слоты", x + 12, y + 65, 0xFF9C9AAE);
            for (int i = 0; i < 9; i++) {
                button(ctx, x + 50 + i * 24, y + 61, 22, String.valueOf(i + 1), (module.slots & 1 << i) != 0);
            }
        }

        y += extra();
        Ui.draw(ctx, "Цвет  (T - тема, R - радуга, + - свой)", x + 12, y + 64, 0xFF9C9AAE);
        for (int i = 0; i <= Config.PALETTE.length + 2; i++) {
            int cx = x + 12 + i * 23;
            boolean plus = i == Config.PALETTE.length + 2;
            int color = plus ? -2 : i - 1;
            if (module.color == color) Ui.round(ctx, cx - 2, y + 75, 21, 21, 10.5f, 0xFFFFFFFF);
            int fill = plus ? 0xFF000000 | module.rgb : color < 0 ? Config.accent()
                    : color < Config.PALETTE.length ? Config.PALETTE[color] : 0xFF35324A;
            Ui.round(ctx, cx, y + 77, 17, 17, 8.5f, fill);
            if (color == -1) Ui.center(ctx, "T", cx + 9, y + 81, 0xFFFFFFFF);
            if (plus) Ui.center(ctx, "+", cx + 9, y + 81, 0xFFFFFFFF);
            if (color == Config.PALETTE.length) Ui.center(ctx, "R", cx + 9, y + 81, 0xFFFFFFFF);
        }

        for (int i = 0; i < sliders(); i++) {
            int sy = y + 101 + i * 17;
            Ui.draw(ctx, module == Module.MOTION_BLUR ? "Сила" : SLIDERS[i], x + 12, sy + 4, 0xFF9C9AAE);
            float part = (value(i) - min(i)) / (max(i) - min(i));
            Ui.round(ctx, x + 80, sy + 6, 150, 4, 2, 0xFF35324A);
            Ui.round(ctx, x + 80, sy + 6, 150 * part, 4, 2, Config.of(module));
            Ui.round(ctx, x + 80 + 150 * part - 4.5f, sy + 3.5f, 9, 9, 4.5f, 0xFFFFFFFF);
            Ui.draw(ctx, String.format(module == Module.MOTION_BLUR ? "%.0f" : "%.1f", value(i)), x + 240, sy + 4, 0xFFFFFFFF);
        }

        if (styled()) {
            Ui.draw(ctx, "Высота", x + 12, y + 173, 0xFF9C9AAE);
            float part = module.lift + 0.5f;
            Ui.round(ctx, x + 80, y + 175, 150, 4, 2, 0xFF35324A);
            Ui.round(ctx, x + 80 + 150 * part - 4.5f, y + 172.5f, 9, 9, 4.5f, 0xFFFFFFFF);
            Ui.draw(ctx, String.format("%+.1f", module.lift), x + 240, y + 173, 0xFFFFFFFF);
            boolean two = module.color2 >= 0;
            button(ctx, x + 10, y + 188, 176, two ? "Перелив в два цвета: вкл" : "Второй цвет (перелив)", false);
            if (two) Ui.round(ctx, x + 192, y + 188, 16, 16, 8, 0xFF000000 | module.color2);
            button(ctx, x + W - 62, y + 188, 52, "Убрать", false);
            y += 36;
        }

        String bind = binding ? "Нажмите клавишу... (Delete - убрать)"
                : "Клавиша включения: " + (module.key < 0 ? "нет" : keyName(module.key));
        button(ctx, x + 10, y + 172, W - 20, bind, binding);
        button(ctx, x + 10, y + 192, 110, "Сбросить", false);
        button(ctx, x + W - 120, y + 192, 110, "Назад", true);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 16, 7, active ? Config.of(module) : 0xFF2A263B);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + 4, 0xFFFFFFFF);
    }

    private void slide(double mouseX) {
        if (dragging < 0) return;
        float part = (float) Math.max(0, Math.min(1, (mouseX - left() - 80) / 150));
        if (styled() && dragging == sliders()) {
            module.lift = Math.round((part - 0.5f) * 20f) / 20f;
            return;
        }
        set(dragging, min(dragging) + part * (max(dragging) - min(dragging)));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (binding && button >= 2) {
            module.key = 1000 + button;
            module.keyDown = true;
            binding = false;
            Config.save();
            return true;
        }
        int x = left();
        int y = top();
        if (inside(mouseX, mouseY, x + W - 62, y + 7, 52, 16)) {
            module.enabled = !module.enabled;
            Hud.notify(module);
        }
        for (int i = 0; module != Module.CROSSHAIR && i < module.options.length; i++) {
            if (inside(mouseX, mouseY, x + 10 + i % 5 * 52, y + 42 + i / 5 * 19, 49, 16)) {
                module.option = i;
            }
        }
        for (int i = 0; module == Module.DROP_LOCK && i < 9; i++) {
            if (inside(mouseX, mouseY, x + 50 + i * 24, y + 61, 22, 16)) {
                module.slots ^= 1 << i;
                if (module.slots != 0) module.enabled = true;
            }
        }
        y += extra();
        for (int i = 0; i <= Config.PALETTE.length + 1; i++) {
            if (inside(mouseX, mouseY, x + 12 + i * 23, y + 77, 17, 17)) module.color = i - 1;
        }
        if (inside(mouseX, mouseY, x + 12 + (Config.PALETTE.length + 2) * 23, y + 77, 17, 17)) {
            module.color = -2;
            client.setScreen(new ColorScreen(this, module.rgb, rgb -> module.rgb = rgb));
            return true;
        }
        for (int i = 0; i < sliders(); i++) {
            if (inside(mouseX, mouseY, x + 74, y + 101 + i * 17, 162, 16)) dragging = i;
        }
        slide(mouseX);
        if (styled()) {
            if (inside(mouseX, mouseY, x + 74, y + 170, 162, 16)) dragging = sliders();
            slide(mouseX);
            if (inside(mouseX, mouseY, x + W - 62, y + 188, 52, 16)) {
                module.color2 = -1;
            } else if (inside(mouseX, mouseY, x + 10, y + 188, 198, 16)) {
                client.setScreen(new ColorScreen(this, module.color2 < 0 ? 0x22D3EE : module.color2,
                        rgb -> module.color2 = rgb & 0xFFFFFF));
                return true;
            }
            y += 36;
        }
        if (inside(mouseX, mouseY, x + 10, y + 172, W - 20, 16)) binding = true;
        if (inside(mouseX, mouseY, x + 10, y + 192, 110, 16)) {
            module.reset();
            module.owner().size = 1f;
            module.owner().x = module.owner().y = -1f;
        }
        if (inside(mouseX, mouseY, x + W - 120, y + 192, 110, 16)) close();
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
        dragging = -1;
        Config.save();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding) {
            module.key = keyCode == 256 || keyCode == 261 ? -1 : keyCode;
            module.keyDown = true;
            binding = false;
            Config.save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
