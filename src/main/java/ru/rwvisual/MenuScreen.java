package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Главное меню: вкладки, поиск, карточки и раздел меток. */
public class MenuScreen extends Screen {
    private static final int W = 372;
    private static final int H = 208;
    private static final int CARD_W = 174;
    private static final int CARD_H = 36;
    private static final String[] TABS = {"Интерфейс", "Визуалы", "Утилиты", "Метки"};
    private static final int MARKS = 3;

    private static int tab;
    private String search = "";
    private int scroll;
    private final long opened = System.currentTimeMillis();
    private long tabChanged = System.currentTimeMillis();
    private long lastFrame = System.nanoTime();
    private float scrollShown;
    private final float[] toggle = new float[Module.values().length];
    private final float[] hovered = new float[Module.values().length];

    public MenuScreen() {
        super(Text.literal("RW Visual"));
        for (Module m : Module.values()) toggle[m.ordinal()] = m.enabled ? 1f : 0f;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private List<Module> visible() {
        List<Module> list = new ArrayList<>();
        String query = search.toLowerCase(Locale.ROOT);
        for (Module m : Module.values()) {
            boolean match = query.isEmpty() ? m.category.ordinal() == tab
                    : m.title.toLowerCase(Locale.ROOT).contains(query);
            if (match) list.add(m);
        }
        return list;
    }

    private int maxScroll() {
        int total = tab == MARKS ? 28 + Waypoint.here().size() * 25 : (visible().size() + 1) / 2 * (CARD_H + 6);
        return Math.max(0, total - (H - 42));
    }

    private int cardX(int i) {
        return left() + 8 + (i % 2) * (CARD_W + 8);
    }

    private int cardY(int i) {
        return top() + 36 + (i / 2) * (CARD_H + 6) - Math.round(scrollShown);
    }

    private int rowY(int i) {
        return top() + 64 + i * 25 - Math.round(scrollShown);
    }

    private int tabX(int index) {
        int x = left() + 8;
        for (int i = 0; i < index; i++) x += Ui.width(TABS[i]) + 20;
        return x;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float t = Anim.easeOut((System.currentTimeMillis() - opened) / 250f);
        ctx.fill(0, 0, width, height, (int) (0x90 * t) << 24);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        long frame = System.nanoTime();
        float dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;
        scroll = Math.min(scroll, maxScroll());
        scrollShown = Anim.approach(scrollShown, scroll, 16f, dt);
        float slide = 1f - Anim.easeOut((System.currentTimeMillis() - opened) / 250f);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, slide * 30f, 0f);
        int x = left();
        int y = top();
        Ui.center(ctx, "✦ RW Visual", width / 2, y - 14, 0xFFFFFFFF);
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(Config.accent(), 0.35f));
        Ui.round(ctx, x, y, W, H, 12, 0xF5100F18);

        for (int i = 0; i < TABS.length; i++) {
            boolean active = search.isEmpty() ? i == tab : tab == MARKS && i == MARKS;
            int tx = tabX(i);
            int tw = Ui.width(TABS[i]);
            if (active) Ui.round(ctx, tx, y + 8, tw + 14, 18, 8, Config.alpha(Config.accent(), 0.85f));
            Ui.draw(ctx, TABS[i], tx + 7, y + 13, active ? 0xFFFFFFFF : 0xFF8C8AA0);
        }
        Ui.round(ctx, x + W - 98, y + 8, 90, 18, 8, 0xFF1D1B29);
        String hint = tab == MARKS ? "Название..." : "Поиск...";
        Ui.draw(ctx, search.isEmpty() ? hint : Ui.trim(search, 72) + "_", x + W - 91, y + 13,
                search.isEmpty() ? 0xFF66647A : 0xFFFFFFFF);

        ctx.enableScissor(x, y + 32, x + W, y + H - 6);
        if (tab == MARKS) {
            marks(ctx, mouseX, mouseY);
        } else {
            cards(ctx, mouseX, mouseY, dt);
        }
        ctx.disableScissor();

        int dx = width / 2 - Config.COLORS.length * 9;
        Ui.round(ctx, dx - 6, y + H + 6, Config.COLORS.length * 18 + 8, 20, 10, 0xF5100F18);
        for (int i = 0; i < Config.COLORS.length; i++) {
            if (i == Config.color) Ui.round(ctx, dx + i * 18 - 2, y + H + 8, 16, 16, 8, 0xFFFFFFFF);
            Ui.round(ctx, dx + i * 18, y + H + 10, 12, 12, 6, Config.COLORS[i]);
        }
        ctx.getMatrices().pop();
    }

    private void cards(DrawContext ctx, int mouseX, int mouseY, float dt) {
        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = cardX(i);
            int cy = cardY(i);
            int id = m.ordinal();
            boolean hover = inside(mouseX, mouseY, cx, cy, CARD_W, CARD_H);
            hovered[id] = Anim.approach(hovered[id], hover ? 1f : 0f, 14f, dt);
            toggle[id] = Anim.approach(toggle[id], m.enabled ? 1f : 0f, 14f, dt);
            float enter = Anim.easeOut((System.currentTimeMillis() - tabChanged - i * 20L) / 220f);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0f, (1f - enter) * 14f, 0f);
            Ui.round(ctx, cx, cy, CARD_W, CARD_H, 8, Anim.mix(0xFF1A1826, 0xFF262338, hovered[id]));
            Ui.draw(ctx, Ui.trim(m.title, CARD_W - 40), cx + 8, cy + 6, m.enabled ? 0xFFFFFFFF : 0xFF9C9AAE);

            boolean onButton = inside(mouseX, mouseY, cx + 6, cy + 19, 74, 14);
            Ui.round(ctx, cx + 6, cy + 19, 74, 14, 6, onButton ? Config.accent() : 0xFF302C47);
            Ui.center(ctx, "⚙ Настроить", cx + 43, cy + 22, 0xFFFFFFFF);
            if (m.key >= 0) Ui.draw(ctx, "[" + SettingsScreen.keyName(m.key) + "]", cx + 86, cy + 22, 0xFF77758A);

            int sx = cx + CARD_W - 31;
            Ui.round(ctx, sx, cy + 11, 24, 13, 6.5f, Anim.mix(0xFF35324A, Config.accent(), toggle[id]));
            Ui.round(ctx, sx + 2 + 11 * toggle[id], cy + 13, 9, 9, 4.5f, 0xFFFFFFFF);
            ctx.getMatrices().pop();
        }
    }

    private void marks(DrawContext ctx, int mouseX, int mouseY) {
        int x = left() + 8;
        int y = top() + 36 - Math.round(scrollShown);
        boolean hover = inside(mouseX, mouseY, x, y, W - 16, 22);
        Ui.round(ctx, x, y, W - 16, 22, 8, hover ? Config.accent() : 0xFF302C47);
        Ui.center(ctx, "+ Поставить метку здесь (в игре клавиша B)", width / 2, y + 7, 0xFFFFFFFF);
        List<Waypoint> list = Waypoint.here();
        for (int i = 0; i < list.size(); i++) {
            Waypoint point = list.get(i);
            int ry = rowY(i);
            Ui.round(ctx, x, ry, W - 16, 21, 8, 0xFF1A1826);
            Ui.round(ctx, x + 7, ry + 6, 9, 9, 4.5f,
                    Config.PALETTE[Math.floorMod(point.color, Config.PALETTE.length)]);
            Ui.draw(ctx, Ui.trim(point.name, 170), x + 23, ry + 6, 0xFFFFFFFF);
            Ui.draw(ctx, point.x + " " + point.y + " " + point.z, x + 210, ry + 6, 0xFF8C8AA0);
            Ui.round(ctx, x + W - 36, ry + 3, 16, 15, 6, 0xFF4A2432);
            Ui.center(ctx, "✕", x + W - 28, ry + 6, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left();
        int y = top();
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mouseX, mouseY, tabX(i), y + 8, Ui.width(TABS[i]) + 14, 18)) {
                tab = i;
                tabChanged = System.currentTimeMillis();
                search = "";
                scroll = 0;
                scrollShown = 0;
                return true;
            }
        }
        if (mouseY >= y + 32 && mouseY < y + H - 6) {
            if (tab == MARKS) {
                clickMarks(mouseX, mouseY);
                return true;
            }
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int cx = cardX(i);
                int cy = cardY(i);
                if (!inside(mouseX, mouseY, cx, cy, CARD_W, CARD_H)) continue;
                if (button == 1 || inside(mouseX, mouseY, cx + 6, cy + 19, 74, 14)) {
                    client.setScreen(new SettingsScreen(m, this));
                } else {
                    m.enabled = !m.enabled;
                    Hud.notify(m);
                    Config.save();
                }
                return true;
            }
        }
        int dx = width / 2 - Config.COLORS.length * 9;
        for (int i = 0; i < Config.COLORS.length; i++) {
            if (inside(mouseX, mouseY, dx + i * 18 - 2, y + H + 8, 16, 16)) {
                Config.color = i;
                Config.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void clickMarks(double mouseX, double mouseY) {
        int x = left() + 8;
        if (inside(mouseX, mouseY, x, top() + 36 - Math.round(scrollShown), W - 16, 22)) {
            Waypoint.create(search);
            search = "";
            return;
        }
        List<Waypoint> list = Waypoint.here();
        for (int i = 0; i < list.size(); i++) {
            Waypoint point = list.get(i);
            int ry = rowY(i);
            if (inside(mouseX, mouseY, x + W - 36, ry + 3, 16, 15)) {
                Waypoint.ALL.remove(point);
                Config.save();
                return;
            }
            if (inside(mouseX, mouseY, x + 4, ry + 3, 16, 15)) {
                point.color = (point.color + 1) % Config.PALETTE.length;
                Config.save();
                return;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (vertical * 20)));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (chr >= ' ' && search.length() < 24) {
            search += chr;
            scroll = 0;
        }
        return true;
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
        if (keyCode == 259 && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
