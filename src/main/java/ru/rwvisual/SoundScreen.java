package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Выбор звука: нажатие выбирает и сразу проигрывает. */
public class SoundScreen extends Screen {
    private static final int W = 320;
    private static final int H = 254;

    private final Module module;
    private final Screen parent;
    private int dragging = -1;
    private int page;
    private java.util.List<String> files = java.util.List.of();
    private long scanned;

    public SoundScreen(Module module, Screen parent) {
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
        ctx.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        int color = Config.of(module);
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(color, 0.4f));
        Ui.round(ctx, x, y, W, H, 12, 0xF8100F18);
        Ui.draw(ctx, module.title, x + 12, y + 11, 0xFFFFFFFF);
        button(ctx, x + W - 62, y + 7, 52, module.enabled ? "Вкл" : "Выкл", module.enabled);

        for (int i = 0; i < module.options.length; i++) {
            int bx = x + 10 + i % 3 * 101;
            int by = y + 32 + i / 3 * 21;
            boolean hover = inside(mouseX, mouseY, bx, by, 98, 18);
            Ui.round(ctx, bx, by, 98, 18, 7, i == module.option && module.file.isEmpty() ? color : hover ? 0xFF3A3652 : 0xFF2A263B);
            Ui.center(ctx, "♪ " + module.options[i], bx + 49, by + 5, 0xFFFFFFFF);
        }
        // папку перечитываем раз в секунду, чтобы новый файл появлялся сам
        if (System.currentTimeMillis() - scanned > 1000) {
            files = CustomSounds.list();
            scanned = System.currentTimeMillis();
        }
        page = Math.max(0, Math.min(page, (files.size() - 1) / 6));
        Ui.draw(ctx, files.isEmpty() ? "Свои: положите .wav или .ogg в папку" : "Свои звуки (колёсико - дальше)",
                x + 12, y + 141, 0xFF9C9AAE);
        button(ctx, x + W - 102, y + 136, 92, "Открыть папку", false);
        for (int i = 0; i < 6 && page * 6 + i < files.size(); i++) {
            String name = files.get(page * 6 + i);
            button(ctx, x + 10 + i % 3 * 101, y + 156 + i / 3 * 19, 98, Ui.trim(name, 92), name.equals(module.file));
        }
        slider(ctx, y + 196, "Громкость", module.amount);
        slider(ctx, y + 213, "Высота", module.speed);
        button(ctx, x + W / 2 - 50, y + 232, 100, "Назад", true);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 16, 7, active ? Config.of(module) : 0xFF2A263B);
        Ui.center(ctx, text, x + w / 2, y + 4, 0xFFFFFFFF);
    }

    private void slider(DrawContext ctx, int y, String name, float value) {
        int x = left();
        Ui.draw(ctx, name, x + 12, y + 4, 0xFF9C9AAE);
        float part = (value - 0.5f) / 1.5f;
        Ui.round(ctx, x + 84, y + 6, 190, 4, 2, 0xFF35324A);
        Ui.round(ctx, x + 84, y + 6, 190 * part, 4, 2, Config.of(module));
        Ui.round(ctx, x + 84 + 190 * part - 4.5f, y + 3.5f, 9, 9, 4.5f, 0xFFFFFFFF);
        Ui.draw(ctx, String.format("%.1f", value), x + 284, y + 4, 0xFFFFFFFF);
    }

    private void slide(double mouseX) {
        float value = 0.5f + (float) Math.max(0, Math.min(1, (mouseX - left() - 84) / 190)) * 1.5f;
        if (dragging == 0) module.amount = value;
        if (dragging == 1) module.speed = value;
    }

    private void preview() {
        if (client.player != null) Sounds.play(client.player, module);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left();
        int y = top();
        if (inside(mouseX, mouseY, x + W - 62, y + 7, 52, 16)) {
            module.enabled = !module.enabled;
            Hud.notify(module);
        }
        for (int i = 0; i < module.options.length; i++) {
            if (inside(mouseX, mouseY, x + 10 + i % 3 * 101, y + 32 + i / 3 * 21, 98, 18)) {
                module.option = i;
                module.file = "";
                module.enabled = true;
                preview();
            }
        }
        if (inside(mouseX, mouseY, x + W - 102, y + 136, 92, 16)) {
            CustomSounds.list();
            net.minecraft.util.Util.getOperatingSystem().open(CustomSounds.FOLDER.toFile());
        }
        for (int i = 0; i < 6 && page * 6 + i < files.size(); i++) {
            if (inside(mouseX, mouseY, x + 10 + i % 3 * 101, y + 156 + i / 3 * 19, 98, 16)) {
                module.file = files.get(page * 6 + i);
                module.enabled = true;
                CustomSounds.reload();
                preview();
            }
        }
        if (inside(mouseX, mouseY, x + 78, y + 196, 202, 16)) dragging = 0;
        if (inside(mouseX, mouseY, x + 78, y + 213, 202, 16)) dragging = 1;
        slide(mouseX);
        if (inside(mouseX, mouseY, x + W / 2 - 50, y + 232, 100, 16)) close();
        Config.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        page = Math.max(0, page - (int) Math.signum(vertical));
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        slide(mouseX);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging >= 0) preview();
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
