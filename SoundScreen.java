package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Выбор звука: нажатие выбирает и сразу проигрывает. */
public class SoundScreen extends Screen {
    private static final int W = 320;
    private static final int H = 236;

    private final Module module;
    private final Screen parent;
    private int dragging = -1;
    /** false - ванильные звуки, true - наши и свои файлы. */
    private boolean custom;
    private int page;
    private java.util.List<String> files = java.util.List.of();
    private long scanned;

    public SoundScreen(Module module, Screen parent) {
        super(Text.literal(module.title));
        this.module = module;
        this.parent = parent;
        this.custom = !module.file.isEmpty();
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

        button(ctx, x + 10, y + 28, 148, "Ванильные", !custom);
        button(ctx, x + 162, y + 28, 148, "Кастомные", custom);

        // папку перечитываем раз в секунду, чтобы новый файл появлялся сам
        if (System.currentTimeMillis() - scanned > 1000) {
            files = CustomSounds.list();
            scanned = System.currentTimeMillis();
        }
        page = Math.max(0, Math.min(page, (count() - 1) / 15));
        for (int i = 0; i < 15 && page * 15 + i < count(); i++) {
            int index = page * 15 + i;
            int bx = x + 10 + i % 3 * 101;
            int by = y + 50 + i / 3 * 21;
            boolean hover = inside(mouseX, mouseY, bx, by, 98, 18);
            boolean chosen = custom ? id(index).equals(module.file) : module.file.isEmpty() && index == module.option;
            Ui.round(ctx, bx, by, 98, 18, 7, chosen ? color : hover ? 0xFF3A3652 : 0xFF2A263B);
            Ui.center(ctx, Ui.trim("♪ " + label(index), 92), bx + 49, by + 5, 0xFFFFFFFF);
        }
        if (custom) {
            Ui.draw(ctx, "Свои файлы: колёсико - дальше", x + 12, y + 161, 0xFF9C9AAE);
            button(ctx, x + W - 102, y + 156, 92, "Открыть папку", false);
        }
        slider(ctx, y + 176, "Громкость", module.amount);
        slider(ctx, y + 193, "Высота", module.speed);
        button(ctx, x + W / 2 - 50, y + 214, 100, "Назад", true);
    }

    private int count() {
        return custom ? CustomSounds.PACK.length + files.size() : module.options.length;
    }

    /** Имя, под которым звук сохраняется в настройках. */
    private String id(int index) {
        return index < CustomSounds.PACK.length ? "pack:" + CustomSounds.PACK[index]
                : files.get(index - CustomSounds.PACK.length);
    }

    private String label(int index) {
        if (!custom) return module.options[index];
        return index < CustomSounds.PACK.length ? CustomSounds.PACK_TITLES[index]
                : files.get(index - CustomSounds.PACK.length);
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
        if (inside(mouseX, mouseY, x + 10, y + 28, 148, 16)) {
            custom = false;
            page = 0;
        }
        if (inside(mouseX, mouseY, x + 162, y + 28, 148, 16)) {
            custom = true;
            page = 0;
        }
        for (int i = 0; i < 15 && page * 15 + i < count(); i++) {
            if (inside(mouseX, mouseY, x + 10 + i % 3 * 101, y + 50 + i / 3 * 21, 98, 18)) {
                int index = page * 15 + i;
                if (custom) {
                    module.file = id(index);
                    CustomSounds.reload();
                } else {
                    module.option = index;
                    module.file = "";
                }
                module.enabled = true;
                preview();
            }
        }
        if (custom && inside(mouseX, mouseY, x + W - 102, y + 156, 92, 16)) {
            CustomSounds.list();
            net.minecraft.util.Util.getOperatingSystem().open(CustomSounds.FOLDER.toFile());
        }
        if (inside(mouseX, mouseY, x + 78, y + 176, 202, 16)) dragging = 0;
        if (inside(mouseX, mouseY, x + 78, y + 193, 202, 16)) dragging = 1;
        slide(mouseX);
        if (inside(mouseX, mouseY, x + W / 2 - 50, y + 214, 100, 16)) close();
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
