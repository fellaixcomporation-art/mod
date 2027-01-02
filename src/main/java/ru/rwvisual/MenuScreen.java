package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Главное меню: вкладки, поиск, карточки и раздел меток. */
public class MenuScreen extends Screen {
    private static final int W = 420;
    private static final int H = 208;
    private static final int CARD_W = 198;
    private static final int CARD_H = 36;
    private static final String[] TABS = {"Интерфейс", "Визуалы", "Утилиты", "Метки", "Бинды", "⚙", "Схемы"};
    private static final int MARKS = 3;
    private static final int BINDS = 4;
    private static final int SETTINGS = 5;
    private static final int SCHEMES = 6;

    private static int tab;
    private String search = "";
    private int scroll;
    /** Поля новой метки: название, X, Y, Z. */
    private final String[] fields = {"", "", "", ""};
    private static final String[] LABELS = {"Название", "X", "Y", "Z"};
    private static final int[] FIELD_X = {0, 124, 180, 236};
    private static final int[] FIELD_W = {120, 52, 52, 52};
    private int focus = 1;
    private boolean badCoords;
    private final long opened = System.currentTimeMillis();
    private long tabChanged = System.currentTimeMillis();
    private long lastFrame = System.nanoTime();
    private float scrollShown;
    private final float[] toggle = new float[Module.values().length];
    private final float[] hovered = new float[Module.values().length];

    public MenuScreen() {
        super(Text.literal("MinusVisual"));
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
                    : m.title.toLowerCase(Locale.ROOT).contains(query)
                    || Lang.en(m.title).toLowerCase(Locale.ROOT).contains(query);
            if (match) list.add(m);
        }
        return list;
    }

    private int maxScroll() {
        if (tab == SETTINGS) return 0;
        int total = tab == MARKS ? 52 + Waypoint.here().size() * 25 : (visible().size() + 1) / 2 * (CARD_H + 6);
        return Math.max(0, total - (H - 42));
    }

    private int cardX(int i) {
        return left() + 8 + (i % 2) * (CARD_W + 8);
    }

    private int cardY(int i) {
        return top() + 36 + (i / 2) * (CARD_H + 6) - Math.round(scrollShown);
    }

    private int rowY(int i) {
        return top() + 88 + i * 25 - Math.round(scrollShown);
    }

    private int tabX(int index) {
        int x = left() + 8;
        for (int i = 0; i < index; i++) x += Ui.width(TABS[i]) + 11;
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
        Ui.center(ctx, "✦ MinusVisual 5.6", width / 2, y - 14, 0xFFFFFFFF);
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(Config.accent(), 0.35f));
        Ui.round(ctx, x, y, W, H, 12, 0xF5100F18);
        Snow.cap(ctx, x, y, W);

        for (int i = 0; i < TABS.length; i++) {
            boolean active = search.isEmpty() ? i == tab : tab == MARKS && i == MARKS;
            int tx = tabX(i);
            int tw = Ui.width(TABS[i]);
            if (active) Ui.round(ctx, tx, y + 8, tw + 10, 18, 8, Config.alpha(Config.accent(), 0.85f));
            Ui.draw(ctx, TABS[i], tx + 5, y + 13, active ? 0xFFFFFFFF : 0xFF8C8AA0);
        }
        if (tab != MARKS && tab != SETTINGS) {
            Ui.round(ctx, x + W - 80, y + 8, 72, 18, 8, 0xFF1D1B29);
            Ui.draw(ctx, search.isEmpty() ? "Поиск..." : Ui.trim(search, 54) + "_", x + W - 74, y + 13,
                    search.isEmpty() ? 0xFF66647A : 0xFFFFFFFF);
        }

        ctx.enableScissor(x, y + 32, x + W, y + H - 6);
        if (tab == MARKS) {
            marks(ctx, mouseX, mouseY);
        } else if (tab == SETTINGS) {
            options(ctx, mouseX, mouseY);
        } else {
            cards(ctx, mouseX, mouseY, dt);
        }
        ctx.disableScissor();
        // полоса прокрутки: видно, что ниже есть ещё функции
        int max = maxScroll();
        if (max > 0) {
            float view = H - 42;
            float bar = view * view / (view + max);
            Ui.round(ctx, x + W - 5, y + 34 + (view - bar) * Math.min(1f, scrollShown / max), 3, bar, 1.5f,
                    Config.alpha(Config.accent(), 0.8f));
        }

        int dx = width / 2 - (Config.COLORS.length + 1) * 9;
        Ui.round(ctx, dx - 6, y + H + 6, (Config.COLORS.length + 1) * 18 + 8, 20, 10, 0xF5100F18);
        int plus = dx + Config.COLORS.length * 18;
        if (Config.color < 0) Ui.round(ctx, plus - 2, y + H + 8, 16, 16, 8, 0xFFFFFFFF);
        Ui.round(ctx, plus, y + H + 10, 12, 12, 6, 0xFF000000 | Config.themeRgb);
        Ui.center(ctx, "+", plus + 6, y + H + 12, 0xFFFFFFFF);
        for (int i = 0; i < Config.COLORS.length; i++) {
            if (i == Config.color) Ui.round(ctx, dx + i * 18 - 2, y + H + 8, 16, 16, 8, 0xFFFFFFFF);
            Ui.round(ctx, dx + i * 18, y + H + 10, 12, 12, 6, Config.COLORS[i]);
        }
        ctx.getMatrices().pop();
        Snow.fall(ctx, width, height, 130);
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
            Snow.cap(ctx, cx, cy, CARD_W);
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

    private void options(DrawContext ctx, int mouseX, int mouseY) {
        int x = left() + 8;
        int y = top() + 36;
        Ui.draw(ctx, "Язык меню", x + 4, y + 8, 0xFF9C9AAE);
        choice(ctx, x + 110, y + 2, 100, "Русский", !Config.english);
        choice(ctx, x + 216, y + 2, 100, "English", Config.english);
        choice(ctx, x, y + 32, W - 16, "Сбросить положение блоков на экране",
                inside(mouseX, mouseY, x, y + 32, W - 16, 20));
        Ui.center(ctx, "Меню открывается правым Shift", width / 2, y + 66, 0xFF66647A);
    }

    private void choice(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 20, 8, active ? Config.accent() : 0xFF302C47);
        Ui.center(ctx, text, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    private void clickOptions(double mouseX, double mouseY) {
        int x = left() + 8;
        int y = top() + 36;
        if (inside(mouseX, mouseY, x + 110, y + 2, 100, 20)) Config.english = false;
        if (inside(mouseX, mouseY, x + 216, y + 2, 100, 20)) Config.english = true;
        if (inside(mouseX, mouseY, x, y + 32, W - 16, 20)) {
            for (Module m : Module.values()) {
                m.x = m.y = -1f;
                m.size = 1f;
            }
        }
        Config.save();
    }

    private void marks(DrawContext ctx, int mouseX, int mouseY) {
        int x = left() + 8;
        int y = top() + 36 - Math.round(scrollShown);
        for (int i = 0; i < 4; i++) {
            int fx = x + FIELD_X[i];
            boolean bad = badCoords && (i == 1 || i == 3);
            if (focus == i || bad) {
                Ui.round(ctx, fx - 1, y - 1, FIELD_W[i] + 2, 20, 8, bad ? 0xFFF87171 : Config.accent());
            }
            Ui.round(ctx, fx, y, FIELD_W[i], 18, 7, 0xFF1D1B29);
            String text = fields[i].isEmpty() && focus != i ? LABELS[i] : fields[i] + (focus == i ? "_" : "");
            Ui.draw(ctx, Ui.trim(text, FIELD_W[i] - 10), fx + 6, y + 5,
                    fields[i].isEmpty() && focus != i ? 0xFF66647A : 0xFFFFFFFF);
        }
        Ui.round(ctx, x + 292, y, 64, 18, 7, Config.accent());
        Ui.center(ctx, "Добавить", x + 324, y + 5, 0xFFFFFFFF);
        boolean hover = inside(mouseX, mouseY, x, y + 24, W - 16, 20);
        Ui.round(ctx, x, y + 24, W - 16, 20, 8, hover ? Config.accent() : 0xFF302C47);
        Ui.center(ctx, "+ Метка там, где я стою (в игре клавиша B)", width / 2, y + 30, 0xFFFFFFFF);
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
            if (inside(mouseX, mouseY, tabX(i), y + 8, Ui.width(TABS[i]) + 10, 18)) {
                // клавиатуре нужно всё окно, поэтому у вкладки свой экран
                if (i == SCHEMES) {
                    client.setScreen(new SchematicScreen(this));
                    return true;
                }
                if (i == BINDS) {
                    client.setScreen(new BindScreen(this));
                    return true;
                }
                tab = i;
                tabChanged = System.currentTimeMillis();
                search = "";
                scroll = 0;
                scrollShown = 0;
                return true;
            }
        }
        if (mouseY >= y + 32 && mouseY < y + H - 6) {
            if (tab == SETTINGS && search.isEmpty()) {
                clickOptions(mouseX, mouseY);
                return true;
            }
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
                    client.setScreen(m == Module.CUSTOM_SKY ? new SkyScreen(this)
                            : m == Module.FT_HELPER || m == Module.HW_HELPER ? new HelperScreen(m, this)
                            : m == Module.CROSSHAIR ? new CrosshairScreen(this)
                            : m == Module.CUSTOM_HAND ? new HandScreen(this)
                            : m == Module.HIT_COLOR ? new HitColorScreen(this)
                            : m == Module.GLOW ? new GlowScreen(this)
                            : m == Module.HIT_SOUND || m == Module.CRIT_SOUND ? new SoundScreen(m, this)
                            : new SettingsScreen(m, this));
                } else {
                    m.enabled = !m.enabled;
                    Hud.notify(m);
                    Config.save();
                }
                return true;
            }
        }
        int dx = width / 2 - (Config.COLORS.length + 1) * 9;
        if (inside(mouseX, mouseY, dx + Config.COLORS.length * 18 - 2, y + H + 8, 16, 16)) {
            Config.color = -1;
            client.setScreen(new ColorScreen(this, Config.themeRgb, rgb -> Config.themeRgb = rgb));
            return true;
        }
        for (int i = 0; i < Config.COLORS.length; i++) {
            if (inside(mouseX, mouseY, dx + i * 18 - 2, y + H + 8, 16, 16)) {
                Config.color = i;
                Config.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** X и Z обязательны, без Y берётся высота игрока. */
    private void addByCoords() {
        try {
            int px = Integer.parseInt(fields[1]);
            int pz = Integer.parseInt(fields[3]);
            int py = !fields[2].isEmpty() ? Integer.parseInt(fields[2])
                    : client.player == null ? 64 : client.player.getBlockY();
            Waypoint.create(fields[0], px, py, pz);
            for (int i = 0; i < 4; i++) fields[i] = "";
            focus = 1;
            badCoords = false;
        } catch (NumberFormatException e) {
            badCoords = true;
        }
    }

    private void clickMarks(double mouseX, double mouseY) {
        int x = left() + 8;
        int y = top() + 36 - Math.round(scrollShown);
        for (int i = 0; i < 4; i++) {
            if (inside(mouseX, mouseY, x + FIELD_X[i], y, FIELD_W[i], 18)) {
                focus = i;
                return;
            }
        }
        if (inside(mouseX, mouseY, x + 292, y, 64, 18)) {
            addByCoords();
            return;
        }
        if (inside(mouseX, mouseY, x, y + 24, W - 16, 20)) {
            Waypoint.create(fields[0]);
            fields[0] = "";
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
        if (tab == MARKS) {
            boolean allowed = focus == 0 ? chr >= ' ' : (chr >= '0' && chr <= '9') || (chr == '-' && fields[focus].isEmpty());
            if (allowed && fields[focus].length() < (focus == 0 ? 24 : 9)) {
                fields[focus] += chr;
                badCoords = false;
            }
            return true;
        }
        if (tab != SETTINGS && chr >= ' ' && search.length() < 24) {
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
        if (tab == MARKS) {
            if (keyCode == 259 && !fields[focus].isEmpty()) {
                fields[focus] = fields[focus].substring(0, fields[focus].length() - 1);
                return true;
            }
            if (keyCode == 258) {
                focus = (focus + 1) % 4;
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                addByCoords();
                return true;
            }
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
