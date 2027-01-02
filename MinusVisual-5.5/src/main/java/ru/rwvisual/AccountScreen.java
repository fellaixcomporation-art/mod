package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Список ников: создать, выбрать, удалить. */
public class AccountScreen extends Screen {
    private static final int W = 260;
    private static final int H = 220;
    private static final int ROWS = 6;

    private final Screen parent;
    private String name = "";
    private int page;

    public AccountScreen(Screen parent) {
        super(Text.literal("Аккаунты"));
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
        Backdrop.render(ctx, width, height);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(Config.accent(), 0.6f));
        Ui.round(ctx, x, y, W, H, 12, 0xF8100F18);
        Ui.draw(ctx, "Аккаунты", x + 12, y + 10, 0xFFFFFFFF);

        Ui.round(ctx, x + 10, y + 26, 160, 18, 7, 0xFF1D1B29);
        Ui.draw(ctx, name.isEmpty() ? "Новый ник (латиницей)" : name + "_", x + 17, y + 31,
                name.isEmpty() ? 0xFF66647A : 0xFFFFFFFF);
        button(ctx, x + 176, y + 27, 74, "Создать", Accounts.valid(name));

        row(ctx, y + 50, "Из лаунчера: " + Accounts.launcherName(), Accounts.current.isEmpty(), false);
        for (int i = 0; i < ROWS && page * ROWS + i < Accounts.ALL.size(); i++) {
            String account = Accounts.ALL.get(page * ROWS + i);
            row(ctx, y + 70 + i * 19, account, account.equals(Accounts.current), true);
        }
        Ui.center(ctx, "Только для серверов без лицензии. Колёсико листает.", width / 2, y + 186, 0xFF77758A);
        button(ctx, x + W / 2 - 50, y + 198, 100, "Назад", true);
    }

    private void row(DrawContext ctx, int y, String text, boolean active, boolean removable) {
        int x = left();
        Ui.round(ctx, x + 10, y, W - 20, 17, 7, active ? Config.accent() : 0xFF1A1826);
        Ui.draw(ctx, text, x + 17, y + 4, 0xFFFFFFFF);
        if (removable) Ui.draw(ctx, "✕", x + W - 24, y + 4, 0xFFFFAAAA);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 16, 7, active ? Config.accent() : 0xFF302C47);
        Ui.center(ctx, text, x + w / 2, y + 4, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void create() {
        if (!Accounts.valid(name)) return;
        if (!Accounts.ALL.contains(name)) Accounts.ALL.add(name);
        Accounts.use(name);
        name = "";
        Config.save();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left();
        int y = top();
        if (inside(mx, my, x + 176, y + 27, 74, 16)) create();
        if (inside(mx, my, x + 10, y + 50, W - 20, 17)) {
            Accounts.use("");
            Config.save();
        }
        for (int i = 0; i < ROWS && page * ROWS + i < Accounts.ALL.size(); i++) {
            if (!inside(mx, my, x + 10, y + 70 + i * 19, W - 20, 17)) continue;
            String account = Accounts.ALL.get(page * ROWS + i);
            if (mx >= x + W - 30) {
                Accounts.ALL.remove(account);
                if (account.equals(Accounts.current)) Accounts.use("");
            } else {
                Accounts.use(account);
            }
            Config.save();
            break;
        }
        if (inside(mx, my, x + W / 2 - 50, y + 198, 100, 16)) close();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int pages = Math.max(1, (Accounts.ALL.size() + ROWS - 1) / ROWS);
        page = Math.max(0, Math.min(pages - 1, page - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (name.length() < 16 && (chr == '_' || chr < 128 && Character.isLetterOrDigit(chr))) name += chr;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259 && !name.isEmpty()) {
            name = name.substring(0, name.length() - 1);
            return true;
        }
        if (keyCode == 257 || keyCode == 335) {
            create();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
