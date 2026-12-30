package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Бинды: полная клавиатура и мышка с боковыми кнопками. */
public class BindScreen extends Screen {
    /** Коды 1000+ означают кнопки мыши. */
    private record Key(String name, int code, float x, float y, float w, float h) {}

    private static final List<Key> KEYS = new ArrayList<>();
    private static final float COLS = 27.4f;

    static {
        row(0, 0, "Esc:256");
        row(2, 0, "F1:290 F2:291 F3:292 F4:293");
        row(6.5f, 0, "F5:294 F6:295 F7:296 F8:297");
        row(11, 0, "F9:298 F10:299 F11:300 F12:301");
        row(15.25f, 0, "Prt:283 Scr:281 Pse:284");

        row(0, 1.25f, "`:96 1:49 2:50 3:51 4:52 5:53 6:54 7:55 8:56 9:57 0:48 -:45 =:61");
        add("Back", 259, 13, 1.25f, 2, 1);
        add("Tab", 258, 0, 2.25f, 1.5f, 1);
        row(1.5f, 2.25f, "Q:81 W:87 E:69 R:82 T:84 Y:89 U:85 I:73 O:79 P:80 [:91 ]:93");
        add("\\", 92, 13.5f, 2.25f, 1.5f, 1);
        add("Caps", 280, 0, 3.25f, 1.75f, 1);
        row(1.75f, 3.25f, "A:65 S:83 D:68 F:70 G:71 H:72 J:74 K:75 L:76 ;:59 ':39");
        add("Enter", 257, 12.75f, 3.25f, 2.25f, 1);
        add("Shift", 340, 0, 4.25f, 2.25f, 1);
        row(2.25f, 4.25f, "Z:90 X:88 C:67 V:86 B:66 N:78 M:77 ,:44 .:46 /:47");
        add("Shift", 344, 12.25f, 4.25f, 2.75f, 1);
        add("Ctrl", 341, 0, 5.25f, 1.25f, 1);
        add("Win", 343, 1.25f, 5.25f, 1.25f, 1);
        add("Alt", 342, 2.5f, 5.25f, 1.25f, 1);
        add("Space", 32, 3.75f, 5.25f, 6.25f, 1);
        add("Alt", 346, 10, 5.25f, 1.25f, 1);
        add("Win", 347, 11.25f, 5.25f, 1.25f, 1);
        add("Menu", 348, 12.5f, 5.25f, 1.25f, 1);
        add("Ctrl", 345, 13.75f, 5.25f, 1.25f, 1);

        row(15.25f, 1.25f, "Ins:260 Hm:268 PU:266");
        row(15.25f, 2.25f, "Del:261 End:269 PD:267");
        row(16.25f, 4.25f, "↑:265");
        row(15.25f, 5.25f, "←:263 ↓:264 →:262");

        row(18.5f, 1.25f, "Num:282 /:331 *:332 -:333");
        row(18.5f, 2.25f, "7:327 8:328 9:329");
        add("+", 334, 21.5f, 2.25f, 1, 2);
        row(18.5f, 3.25f, "4:324 5:325 6:326");
        row(18.5f, 4.25f, "1:321 2:322 3:323");
        add("Ent", 335, 21.5f, 4.25f, 1, 2);
        add("0", 320, 18.5f, 5.25f, 2, 1);
        add(".", 330, 20.5f, 5.25f, 1, 1);

        // мышка: левая и правая только для вида
        add("ЛКМ", 1000, 24.1f, 1.25f, 1.2f, 2);
        add("СКМ", 1002, 25.35f, 1.4f, 0.7f, 1.6f);
        add("ПКМ", 1001, 26.1f, 1.25f, 1.2f, 2);
        add("M5", 1004, 23.25f, 3.35f, 0.8f, 1);
        add("M4", 1003, 23.25f, 4.45f, 0.8f, 1);
    }

    private static void add(String name, int code, float x, float y, float w, float h) {
        KEYS.add(new Key(name, code, x, y, w, h));
    }

    private static void row(float x, float y, String keys) {
        for (String key : keys.split(" ")) {
            int split = key.lastIndexOf(':');
            add(key.substring(0, split), Integer.parseInt(key.substring(split + 1)), x, y, 1, 1);
            x += 1;
        }
    }

    private static final int PER_PAGE = 16;
    private static final String[] TABS = {"Интерфейс", "Визуалы", "Утилиты", "Свои команды"};
    private static final int COMMANDS = 3;
    private final Screen parent;
    private int selected = -1;
    private int tab = 1;
    private int page;
    /** Текст команды в поле ввода и активно ли поле. */
    private String command = "";
    private boolean typing;

    public BindScreen(Screen parent) {
        super(Text.literal("Бинды"));
        this.parent = parent;
    }

    private float unit() {
        return Math.min(17f, (width - 24) / COLS);
    }

    private float left() {
        return (width - COLS * unit()) / 2f;
    }

    private float top() {
        return Math.max(20f, (height - (6.25f * unit() + 126)) / 2f);
    }

    private int listY() {
        return (int) (top() + 6.25f * unit() + 38);
    }

    private List<Module> modules() {
        List<Module> list = new ArrayList<>();
        for (Module m : Module.values()) {
            if (m.category.ordinal() == tab) list.add(m);
        }
        return list;
    }

    private int pages() {
        int size = tab == COMMANDS ? Config.COMMANDS.size() : modules().size();
        int per = tab == COMMANDS ? 3 : PER_PAGE;
        return Math.max(1, (size + per - 1) / per);
    }

    private void select(int code) {
        selected = code;
        command = Config.COMMANDS.getOrDefault(code, "");
    }

    private void saveCommand() {
        if (selected < 0) return;
        String text = command.trim();
        if (text.isEmpty() || text.equals("/")) Config.COMMANDS.remove(selected);
        else Config.COMMANDS.put(selected, text.startsWith("/") ? text : "/" + text);
        command = Config.COMMANDS.getOrDefault(selected, "");
        typing = false;
        Config.save();
    }

    private static boolean bindable(int code) {
        return code != 1000 && code != 1001 && code != 256;
    }

    private static boolean used(int code) {
        for (Module m : Module.values()) {
            if (m.key == code) return true;
        }
        return Config.COMMANDS.containsKey(code);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xA0000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        float u = unit();
        float x = left();
        float y = top();
        Ui.round(ctx, x - 8, y - 18, COLS * u + 16, 6.25f * u + 142, 12, 0xF8100F18);
        Ui.draw(ctx, "Бинды: нажмите клавишу, затем выберите функцию или команду", (int) x, (int) y - 12, 0xFFFFFFFF);
        // корпус мышки
        Ui.round(ctx, x + 23.9f * u, y + 1.05f * u, 3.6f * u, 5.4f * u, 1.7f * u, 0xFF1D1B29);

        for (Key key : KEYS) {
            float kx = x + key.x() * u;
            float ky = y + key.y() * u;
            float kw = key.w() * u - 1.5f;
            float kh = key.h() * u - 1.5f;
            boolean hover = mouseX >= kx && mouseX < kx + kw && mouseY >= ky && mouseY < ky + kh;
            int color = key.code() == selected ? Config.accent()
                    : used(key.code()) ? Config.alpha(Config.accent(), 0.55f)
                    : hover && bindable(key.code()) ? 0xFF46415F : 0xFF2A263B;
            Ui.round(ctx, kx, ky, kw, kh, 3, color);
            float shrink = Math.min(0.8f, (kw - 2) / Math.max(1, Ui.width(key.name())));
            ctx.getMatrices().push();
            ctx.getMatrices().translate(kx + kw / 2, ky + kh / 2, 0f);
            ctx.getMatrices().scale(shrink, shrink, 1f);
            Ui.center(ctx, key.name(), 0, -4, bindable(key.code()) ? 0xFFFFFFFF : 0xFF66647A);
            ctx.getMatrices().pop();
        }

        button(ctx, (int) (x + COLS * u - 62), (int) y - 16, 62, "← Меню", false);
        int cell = (int) (COLS * u / 4);
        int ly = listY();
        for (int i = 0; i < TABS.length; i++) {
            button(ctx, (int) x + i * cell, ly - 30, cell - 3, TABS[i], i == tab);
        }
        String title = selected < 0 ? "Клавиша не выбрана" : "Выбрано: " + SettingsScreen.keyName(selected);
        Ui.draw(ctx, title + "   •   страница " + (page + 1) + " из " + pages() + " (колёсико)",
                (int) x, ly - 11, 0xFF9C9AAE);

        if (tab == COMMANDS) {
            int fw = cell * 3 - 3;
            if (typing) Ui.round(ctx, x - 1, ly - 1, fw + 2, 18, 7, Config.accent());
            Ui.round(ctx, (int) x, ly, fw, 16, 6, 0xFF1D1B29);
            String text = command.isEmpty() && !typing
                    ? (selected < 0 ? "Сначала выберите клавишу" : "Нажмите сюда и напишите, например /spawn")
                    : command + (typing ? "_" : "");
            // длинную команду показываем с конца
            while (text.length() > 1 && Ui.width(text) > fw - 10) text = text.substring(1);
            Ui.draw(ctx, text, (int) x + 5, ly + 4, command.isEmpty() && !typing ? 0xFF66647A : 0xFFFFFFFF);
            button(ctx, (int) x + cell * 3, ly, cell - 3, "Сохранить", selected >= 0);

            List<Integer> keys = new ArrayList<>(Config.COMMANDS.keySet());
            for (int i = 0; i < 3 && page * 3 + i < keys.size(); i++) {
                int code = keys.get(page * 3 + i);
                int cy = ly + 20 + i * 17;
                Ui.round(ctx, (int) x, cy, cell * 4 - 3, 15, 6, code == selected ? 0xFF302C47 : 0xFF1A1826);
                Ui.draw(ctx, Ui.trim("[" + SettingsScreen.keyName(code) + "]  " + Config.COMMANDS.get(code),
                        cell * 4 - 30), (int) x + 5, cy + 3, 0xFFFFFFFF);
                button(ctx, (int) x + cell * 4 - 19, cy, 16, "✕", false);
            }
            return;
        }

        List<Module> list = modules();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < list.size(); i++) {
            Module m = list.get(page * PER_PAGE + i);
            int cx = (int) x + i % 4 * cell;
            int cy = ly + i / 4 * 17;
            boolean mine = selected >= 0 && m.key == selected;
            Ui.round(ctx, cx, cy, cell - 3, 15, 6, mine ? Config.accent() : 0xFF1A1826);
            String bound = m.key < 0 ? "" : " [" + SettingsScreen.keyName(m.key) + "]";
            Ui.draw(ctx, Ui.trim(m.title + bound, cell - 12), cx + 5, cy + 3, 0xFFFFFFFF);
        }
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 15, 6, active ? Config.accent() : 0xFF302C47);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + 3, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float u = unit();
        // боковую или среднюю кнопку можно просто нажать
        if (button >= 2) {
            select(1000 + button);
            typing = false;
            return true;
        }
        for (Key key : KEYS) {
            float kx = left() + key.x() * u;
            float ky = top() + key.y() * u;
            if (mouseX >= kx && mouseX < kx + key.w() * u && mouseY >= ky && mouseY < ky + key.h() * u) {
                if (bindable(key.code())) select(key.code());
                typing = false;
                return true;
            }
        }
        if (inside(mouseX, mouseY, (int) (left() + COLS * u - 62), (int) top() - 16, 62, 15)) {
            close();
            return true;
        }
        int x = (int) left();
        int cell = (int) (COLS * u / 4);
        int ly = listY();
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mouseX, mouseY, x + i * cell, ly - 30, cell - 3, 15)) {
                tab = i;
                page = 0;
                typing = false;
                return true;
            }
        }
        if (tab == COMMANDS) {
            typing = selected >= 0 && inside(mouseX, mouseY, x, ly, cell * 3 - 3, 16);
            if (inside(mouseX, mouseY, x + cell * 3, ly, cell - 3, 15)) saveCommand();
            List<Integer> keys = new ArrayList<>(Config.COMMANDS.keySet());
            for (int i = 0; i < 3 && page * 3 + i < keys.size(); i++) {
                int code = keys.get(page * 3 + i);
                int cy = ly + 20 + i * 17;
                if (inside(mouseX, mouseY, x + cell * 4 - 19, cy, 16, 15)) {
                    Config.COMMANDS.remove(code);
                    if (code == selected) command = "";
                    page = Math.min(page, pages() - 1);
                    Config.save();
                    return true;
                }
                if (inside(mouseX, mouseY, x, cy, cell * 4 - 3, 15)) select(code);
            }
            return true;
        }
        List<Module> list = modules();
        for (int i = 0; selected >= 0 && i < PER_PAGE && page * PER_PAGE + i < list.size(); i++) {
            if (inside(mouseX, mouseY, x + i % 4 * cell, ly + i / 4 * 17, cell - 3, 15)) {
                Module m = list.get(page * PER_PAGE + i);
                m.key = m.key == selected ? -1 : selected;
                m.keyDown = true;
                Config.save();
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        page = Math.max(0, Math.min(pages() - 1, page - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (typing && chr >= ' ' && command.length() < 100) command += chr;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // пока печатаем команду, клавиши не выбираются
        if (typing) {
            if (keyCode == 256) typing = false;
            else if (keyCode == 257 || keyCode == 335) saveCommand();
            else if (keyCode == 259 && !command.isEmpty()) command = command.substring(0, command.length() - 1);
            else if (keyCode == 86 && hasControlDown()) command += client.keyboard.getClipboard().replace("\n", " ");
            return true;
        }
        if (keyCode != 256 && keyCode >= 0) {
            select(keyCode);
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
