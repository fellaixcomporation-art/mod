package ru.rwvisual;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.realms.gui.screen.RealmsMainScreen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Главное меню клиента: кнопки слева, персонаж по центру, аккаунты и скины справа. */
public class MainMenuScreen extends Screen {
    private record Item(String title, Runnable action) {}

    private final float[] hover = new float[12];
    private long lastFrame = System.nanoTime();
    private String problem = "";
    private boolean picking;

    public MainMenuScreen() {
        super(Text.literal("MinusVisual"));
    }

    private List<Item> items() {
        List<Item> list = new ArrayList<>();
        list.add(new Item("Одиночная игра", () -> client.setScreen(new SelectWorldScreen(this))));
        list.add(new Item("Сетевая игра", () -> client.setScreen(new ServerScreen(this))));
        list.add(new Item("Realms", () -> client.setScreen(new RealmsMainScreen(this))));
        if (FabricLoader.getInstance().isModLoaded("modmenu")) list.add(new Item("Моды", this::openMods));
        list.add(new Item("Мастерская", () -> client.setScreen(new WorkshopScreen(this))));
        list.add(new Item("Настройки игры", () -> client.setScreen(new OptionsScreen(this, client.options))));
        list.add(new Item("Выйти из игры", () -> client.scheduleStop()));
        return list;
    }

    /** Mod Menu вызываем через его API, чтобы мод собирался и без него. */
    private void openMods() {
        try {
            Object screen = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi")
                    .getMethod("createModsScreen", Screen.class)
                    .invoke(null, this);
            client.setScreen((Screen) screen);
        } catch (Exception e) {
            problem = "Не удалось открыть список модов";
        }
    }

    private int buttonWidth() {
        return Math.max(100, Math.min(150, width / 4));
    }

    private int buttonY(int index, int count) {
        return height / 2 - count * 13 + index * 26;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Backdrop.render(ctx, width, height);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        long frame = System.nanoTime();
        float dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, 22f, 0f);
        ctx.getMatrices().scale(2.2f, 2.2f, 1f);
        Ui.center(ctx, "✦ MinusVisual", 0, 0, 0xFFFFFFFF);
        ctx.getMatrices().pop();

        SkinModel.draw(ctx, Skins.current(), width / 2f, height, height / 44f, mouseX, mouseY);

        List<Item> list = items();
        int bw = buttonWidth();
        for (int i = 0; i < list.size(); i++) {
            button(ctx, i, 14, buttonY(i, list.size()), bw, list.get(i).title(), mouseX, mouseY, dt);
        }
        int rx = width - bw - 14;
        button(ctx, 8, rx, height / 2 - 26, bw, "Аккаунты", mouseX, mouseY, dt);
        button(ctx, 9, rx, height / 2, bw, "Скины", mouseX, mouseY, dt);
        String name = Accounts.current.isEmpty() ? Accounts.launcherName() : Accounts.current;
        Ui.center(ctx, "Вы играете как " + name, rx + bw / 2, height / 2 + 28, 0xFFBBB9CC);

        Ui.draw(ctx, "Minecraft 1.21.4", 8, height - 14, 0xFF8C8AA0);
        Ui.draw(ctx, "Классическое меню", 100, height - 14, 0xFF8C8AA0);
        // переключатель снежного режима справа вверху
        boolean onSnow = inside(mouseX, mouseY, width - 34, 8, 24, 24);
        Ui.round(ctx, width - 35, 7, 26, 26, 13, Config.accent());
        Ui.round(ctx, width - 34, 8, 24, 24, 12, Snow.on() || onSnow ? Anim.mix(0xF0151320, Config.accent(), 0.8f) : 0xF0151320);
        Snow.icon(ctx, width - 22, 20, 0xFFFFFFFF);
        Snow.cap(ctx, width - 34, 9, 24);
        if (onSnow) {
            String tip = Snow.on() ? "Выключить снег" : "Снежный режим";
            Ui.draw(ctx, tip, width - 40 - Ui.width(tip), 16, 0xFFFFFFFF);
        }
        // тележка магазина рядом со снежинкой
        boolean onShop = inside(mouseX, mouseY, width - 64, 8, 24, 24);
        Ui.round(ctx, width - 65, 7, 26, 26, 13, Config.accent());
        Ui.round(ctx, width - 64, 8, 24, 24, 12, onShop ? Anim.mix(0xF0151320, Config.accent(), 0.8f) : 0xF0151320);
        Snow.cart(ctx, width - 52, 20, 0xFFFFFFFF);
        Snow.cap(ctx, width - 64, 9, 24);
        if (onShop) Ui.draw(ctx, "Магазин", width - 70 - Ui.width("Магазин"), 16, 0xFFFFFFFF);
        // джойстик с мини-играми
        boolean onGames = inside(mouseX, mouseY, width - 94, 8, 24, 24);
        Ui.round(ctx, width - 95, 7, 26, 26, 13, Config.accent());
        Ui.round(ctx, width - 94, 8, 24, 24, 12, onGames ? Anim.mix(0xF0151320, Config.accent(), 0.8f) : 0xF0151320);
        int jx = width - 82;
        Ui.round(ctx, jx - 9, 15, 18, 10, 5, 0xFFFFFFFF);
        Ui.round(ctx, jx - 10, 20, 7, 8, 3, 0xFFFFFFFF);
        Ui.round(ctx, jx + 3, 20, 7, 8, 3, 0xFFFFFFFF);
        ctx.fill(jx - 6, 19, jx - 1, 21, 0xFF151320);
        ctx.fill(jx - 5, 18, jx - 2, 22, 0xFF151320);
        Ui.round(ctx, jx + 2, 20, 2.5f, 2.5f, 1.2f, 0xFF151320);
        Ui.round(ctx, jx + 5, 17, 2.5f, 2.5f, 1.2f, 0xFF151320);
        Snow.cap(ctx, width - 94, 9, 24);
        if (onGames) Ui.draw(ctx, "Мини-игры", width - 100 - Ui.width("Мини-игры"), 16, 0xFFFFFFFF);
        // выбор фона справа внизу
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 300f);
        button(ctx, 10, width - 118, height - 30, 104, "Фон: " + Backdrop.NAMES[Backdrop.current()], mouseX, mouseY, dt);
        if (picking) {
            Ui.round(ctx, width - 178, height - 142, 170, 106, 10, 0xF0121119);
            for (int i = 0; i < Backdrop.NAMES.length; i++) {
                int px = width - 172 + i % 2 * 81;
                int py = height - 137 + i / 2 * 20;
                boolean over = inside(mouseX, mouseY, px, py, 77, 17);
                Ui.round(ctx, px, py, 77, 17, 6, i == Backdrop.current() ? Config.accent()
                        : over ? 0xFF3A3650 : 0xFF232033);
                Ui.center(ctx, Backdrop.NAMES[i], px + 38, py + 4, 0xFFFFFFFF);
            }
        }
        ctx.getMatrices().pop();
        Ui.center(ctx, problem, width / 2, 46, 0xFFFF8888);
    }

    private void button(DrawContext ctx, int id, int x, int y, int w, String text, int mx, int my, float dt) {
        boolean over = inside(mx, my, x, y, w, 22);
        hover[id] = Anim.approach(hover[id], over ? 1f : 0f, 14f, dt);
        int color = Config.accent();
        float grow = hover[id] * 4f;
        Ui.round(ctx, x - 1, y - 1, w + 2 + grow, 24, 11, Config.alpha(color, 0.9f));
        Ui.round(ctx, x, y, w + grow, 22, 10, Anim.mix(0xF0151320, color, 0.18f + 0.75f * hover[id]));
        Snow.cap(ctx, x, y, (int) (w + grow));
        Ui.center(ctx, text, (int) (x + (w + grow) / 2), y + 7, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (picking) {
            for (int i = 0; i < Backdrop.NAMES.length; i++) {
                if (inside(mx, my, width - 172 + i % 2 * 81, height - 137 + i / 2 * 20, 77, 17)) {
                    Config.background = i;
                    Module.SNOW.enabled = false;
                    Config.save();
                    return true;
                }
            }
            picking = false;
            return true;
        }
        if (inside(mx, my, width - 94, 8, 24, 24)) {
            client.setScreen(new Games(this));
            return true;
        }
        if (inside(mx, my, width - 64, 8, 24, 24)) {
            client.setScreen(new ShopScreen(this));
            return true;
        }
        if (inside(mx, my, width - 34, 8, 24, 24)) {
            Snow.toggle();
            return true;
        }
        if (inside(mx, my, width - 118, height - 30, 104, 22)) {
            picking = true;
            return true;
        }
        List<Item> list = items();
        int bw = buttonWidth();
        for (int i = 0; i < list.size(); i++) {
            if (inside(mx, my, 14, buttonY(i, list.size()), bw, 22)) {
                list.get(i).action().run();
                return true;
            }
        }
        int rx = width - bw - 14;
        if (inside(mx, my, rx, height / 2 - 26, bw, 22)) client.setScreen(new AccountScreen(this));
        if (inside(mx, my, rx, height / 2, bw, 22)) client.setScreen(new SkinScreen(this));
        int classic = Ui.width("Классическое меню");
        if (inside(mx, my, 100, height - 16, classic, 14)) {
            Module.MAIN_MENU.enabled = false;
            Config.save();
            client.setScreen(new TitleScreen());
        }
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** Три мини-игры: тренировка аима, змейка и 2048. Лежат здесь, чтобы не плодить файлы. */
    public static class Games extends Screen {
        public static int aimBest;
        public static int snakeBest;
        public static int mergeBest;

        private static final int W = 300;
        private static final int H = 210;
        private static final int COLS = 20;
        private static final int ROWS = 12;
        private static final int CELL = 13;
        private static final float[] SIZES = {14f, 10f, 7f};
        private static final String[] LEVELS = {"Легко", "Средне", "Сложно"};

        private final Screen parent;
        private final java.util.Random random = new java.util.Random();
        /** 0 - выбор игры, 1 - аим, 2 - змейка, 3 - 2048. */
        private int game;

        private int level = 1;
        private long aimStart;
        private long shown;
        private long reaction;
        private int hits;
        private int misses;
        private float targetX;
        private float targetY;

        private final java.util.ArrayDeque<Integer> snake = new java.util.ArrayDeque<>();
        private int direction;
        private int nextDirection;
        private int food;
        private long moved;
        private boolean dead;

        private final int[] board = new int[16];
        private int score;

        public Games(Screen parent) {
            super(Text.literal("Мини-игры"));
            this.parent = parent;
        }

        private int left() {
            return (width - W) / 2;
        }

        private int top() {
            return Math.max(2, (height - H) / 2);
        }

        @Override
        public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
            Backdrop.render(ctx, width, height);
        }

        private void chip(DrawContext ctx, int x, int y, int w, int h, String text, boolean active, int mx, int my) {
            Ui.round(ctx, x, y, w, h, 7, active ? Config.accent() : inside(mx, my, x, y, w, h) ? 0xFF3A3650 : 0xFF232033);
            Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            super.render(ctx, mouseX, mouseY, delta);
            int x = left();
            int y = top();
            Ui.round(ctx, x, y, W, H, 12, 0xF0100F18);
            String[] titles = {"Мини-игры", "Тренировка аима", "Змейка", "2048"};
            Ui.draw(ctx, titles[game], x + 10, y + 9, Config.accent());
            chip(ctx, x + W - 60, y + 5, 52, 16, "Назад", false, mouseX, mouseY);
            switch (game) {
                case 1 -> aim(ctx, x, y, mouseX, mouseY);
                case 2 -> snake(ctx, x, y);
                case 3 -> merge(ctx, x, y);
                default -> {
                    String[] about = {"Кликай по мишеням 30 секунд", "Стрелки или WASD", "Складывай одинаковые плитки"};
                    int[] best = {aimBest, snakeBest, mergeBest};
                    for (int i = 0; i < 3; i++) {
                        int cy = y + 30 + i * 58;
                        Ui.round(ctx, x + 10, cy, W - 20, 52, 10,
                                inside(mouseX, mouseY, x + 10, cy, W - 20, 52) ? 0xFF3A3650 : 0xFF1A1826);
                        Ui.draw(ctx, titles[i + 1], x + 22, cy + 10, 0xFFFFFFFF);
                        Ui.draw(ctx, about[i], x + 22, cy + 23, 0xFF9C9AAE);
                        Ui.draw(ctx, "Рекорд: " + best[i], x + 22, cy + 36, Config.accent());
                    }
                }
            }
        }

        // ---------- аим ----------

        private boolean aiming() {
            return aimStart > 0 && System.currentTimeMillis() - aimStart < 30_000;
        }

        private void target() {
            float r = SIZES[level];
            targetX = left() + 10 + r + random.nextFloat() * (W - 20 - 2 * r);
            targetY = top() + 46 + r + random.nextFloat() * (H - 56 - 2 * r);
            shown = System.currentTimeMillis();
        }

        private void aim(DrawContext ctx, int x, int y, int mx, int my) {
            Ui.round(ctx, x + 10, y + 46, W - 20, H - 56, 8, 0xFF1A1826);
            if (aiming()) {
                int seconds = 30 - (int) ((System.currentTimeMillis() - aimStart) / 1000);
                Ui.draw(ctx, "Время: " + seconds + "   Попаданий: " + hits + "   Мимо: " + misses, x + 10, y + 30,
                        0xFFFFFFFF);
                float r = SIZES[level];
                Ui.round(ctx, targetX - r, targetY - r, r * 2, r * 2, r, Config.accent());
                Ui.round(ctx, targetX - r * 0.6f, targetY - r * 0.6f, r * 1.2f, r * 1.2f, r * 0.6f, 0xFFFFFFFF);
                Ui.round(ctx, targetX - r * 0.3f, targetY - r * 0.3f, r * 0.6f, r * 0.6f, r * 0.3f, 0xFFFF4455);
                return;
            }
            for (int i = 0; i < 3; i++) chip(ctx, x + 10 + i * 62, y + 26, 58, 15, LEVELS[i], i == level, mx, my);
            chip(ctx, x + W / 2 - 50, y + 150, 100, 20, "Старт", true, mx, my);
            if (aimStart > 0) {
                int total = hits + misses;
                Ui.center(ctx, "Попаданий: " + hits, x + W / 2, y + 74, 0xFFFFFFFF);
                Ui.center(ctx, "Точность: " + (total == 0 ? 0 : hits * 100 / total) + "%", x + W / 2, y + 90, 0xFFFFFFFF);
                Ui.center(ctx, "Реакция: " + (hits == 0 ? 0 : reaction / hits) + " мс", x + W / 2, y + 106, 0xFFFFFFFF);
                Ui.center(ctx, "Рекорд: " + aimBest, x + W / 2, y + 122, Config.accent());
            }
        }

        private void shoot(double mx, double my) {
            float r = SIZES[level];
            if ((mx - targetX) * (mx - targetX) + (my - targetY) * (my - targetY) <= r * r) {
                hits++;
                reaction += System.currentTimeMillis() - shown;
                if (hits > aimBest) {
                    aimBest = hits;
                    Config.save();
                }
                target();
            } else {
                misses++;
            }
        }

        // ---------- змейка ----------

        private void newSnake() {
            snake.clear();
            for (int i = 0; i < 3; i++) snake.add(ROWS / 2 * COLS + 5 - i);
            direction = nextDirection = 0;
            dead = false;
            moved = System.currentTimeMillis();
            apple();
        }

        private void apple() {
            do {
                food = random.nextInt(COLS * ROWS);
            } while (snake.contains(food));
        }

        private void step() {
            direction = nextDirection;
            int head = snake.getFirst();
            int cx = head % COLS + (direction == 0 ? 1 : direction == 2 ? -1 : 0);
            int cy = head / COLS + (direction == 1 ? 1 : direction == 3 ? -1 : 0);
            int next = cy * COLS + cx;
            boolean eat = next == food;
            if (!eat) snake.removeLast();
            if (cx < 0 || cy < 0 || cx >= COLS || cy >= ROWS || snake.contains(next)) {
                dead = true;
                return;
            }
            snake.addFirst(next);
            if (eat) {
                if (snake.size() - 3 > snakeBest) {
                    snakeBest = snake.size() - 3;
                    Config.save();
                }
                apple();
            }
        }

        private void snake(DrawContext ctx, int x, int y) {
            long now = System.currentTimeMillis();
            if (!dead && now - moved >= Math.max(70, 150 - (snake.size() - 3) * 3)) {
                moved = now;
                step();
            }
            int gx = x + (W - COLS * CELL) / 2;
            int gy = y + 42;
            Ui.draw(ctx, "Счёт: " + (snake.size() - 3) + "   Рекорд: " + snakeBest, x + 10, y + 27, 0xFFFFFFFF);
            Ui.round(ctx, gx - 3, gy - 3, COLS * CELL + 6, ROWS * CELL + 6, 5, 0xFF1A1826);
            boolean first = true;
            for (int part : snake) {
                Ui.round(ctx, gx + part % COLS * CELL + 1, gy + part / COLS * CELL + 1, CELL - 2, CELL - 2, 3,
                        first ? 0xFFFFFFFF : Config.accent());
                first = false;
            }
            Ui.round(ctx, gx + food % COLS * CELL + 2, gy + food / COLS * CELL + 2, CELL - 4, CELL - 4, 5, 0xFFFF4455);
            if (dead) Ui.center(ctx, "Игра окончена. Пробел - заново", x + W / 2, gy + ROWS * CELL / 2 - 4, 0xFFFFFFFF);
        }

        // ---------- 2048 ----------

        private void newBoard() {
            java.util.Arrays.fill(board, 0);
            score = 0;
            spawn();
            spawn();
        }

        private void spawn() {
            java.util.List<Integer> free = new java.util.ArrayList<>();
            for (int i = 0; i < 16; i++) if (board[i] == 0) free.add(i);
            if (!free.isEmpty()) board[free.get(random.nextInt(free.size()))] = random.nextInt(10) == 0 ? 4 : 2;
        }

        /** Номер клетки: line - ряд или столбец, i - от края, к которому двигаем. */
        private static int index(int direction, int line, int i) {
            return switch (direction) {
                case 0 -> line * 4 + 3 - i;
                case 1 -> (3 - i) * 4 + line;
                case 2 -> line * 4 + i;
                default -> i * 4 + line;
            };
        }

        private void slide(int way) {
            boolean changed = false;
            for (int line = 0; line < 4; line++) {
                int[] result = new int[4];
                int size = 0;
                boolean merged = false;
                for (int i = 0; i < 4; i++) {
                    int value = board[index(way, line, i)];
                    if (value == 0) continue;
                    if (size > 0 && !merged && result[size - 1] == value) {
                        result[size - 1] *= 2;
                        score += result[size - 1];
                        merged = true;
                    } else {
                        result[size++] = value;
                        merged = false;
                    }
                }
                for (int i = 0; i < 4; i++) {
                    if (board[index(way, line, i)] != result[i]) changed = true;
                    board[index(way, line, i)] = result[i];
                }
            }
            if (!changed) return;
            spawn();
            if (score > mergeBest) {
                mergeBest = score;
                Config.save();
            }
        }

        private boolean stuck() {
            for (int i = 0; i < 16; i++) {
                if (board[i] == 0) return false;
                if (i % 4 < 3 && board[i] == board[i + 1]) return false;
                if (i < 12 && board[i] == board[i + 4]) return false;
            }
            return true;
        }

        private void merge(DrawContext ctx, int x, int y) {
            int gx = x + (W - 164) / 2;
            int gy = y + 40;
            Ui.draw(ctx, "Счёт: " + score + "   Рекорд: " + mergeBest, x + 10, y + 27, 0xFFFFFFFF);
            Ui.round(ctx, gx - 2, gy - 2, 168, 168, 8, 0xFF1A1826);
            for (int i = 0; i < 16; i++) {
                int cx = gx + i % 4 * 41 + 1;
                int cy = gy + i / 4 * 41 + 1;
                int value = board[i];
                int power = value == 0 ? 0 : Integer.numberOfTrailingZeros(value);
                int color = value == 0 ? 0xFF2A263B : Anim.mix(0xFF3A3650, Config.accent(), Math.min(1f, power / 8f));
                if (value >= 512) color = 0xFFE0A21A;
                Ui.round(ctx, cx, cy, 39, 39, 6, color);
                if (value > 0) Ui.center(ctx, String.valueOf(value), cx + 19, cy + 15, 0xFFFFFFFF);
            }
            if (stuck()) Ui.center(ctx, "Ходов нет. Пробел - заново", x + W / 2, gy + 78, 0xFFFF8888);
        }

        // ---------- управление ----------

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            int x = left();
            int y = top();
            if (inside(mx, my, x + W - 60, y + 5, 52, 16)) {
                close();
                return true;
            }
            if (game == 0) {
                for (int i = 0; i < 3; i++) {
                    if (!inside(mx, my, x + 10, y + 30 + i * 58, W - 20, 52)) continue;
                    game = i + 1;
                    aimStart = 0;
                    if (game == 2) newSnake();
                    if (game == 3) newBoard();
                }
            } else if (game == 1) {
                if (aiming()) {
                    if (inside(mx, my, x + 10, y + 46, W - 20, H - 56)) shoot(mx, my);
                    return true;
                }
                for (int i = 0; i < 3; i++) if (inside(mx, my, x + 10 + i * 62, y + 26, 58, 15)) level = i;
                if (inside(mx, my, x + W / 2 - 50, y + 150, 100, 20)) {
                    aimStart = System.currentTimeMillis();
                    hits = misses = 0;
                    reaction = 0;
                    target();
                }
            }
            return true;
        }

        @Override
        public boolean keyPressed(int code, int scan, int modifiers) {
            // 0 вправо, 1 вниз, 2 влево, 3 вверх
            int way = switch (code) {
                case 262, 68 -> 0;
                case 264, 83 -> 1;
                case 263, 65 -> 2;
                case 265, 87 -> 3;
                default -> -1;
            };
            if (game == 2) {
                if (way >= 0 && (way + 2) % 4 != direction) nextDirection = way;
                if (dead && code == 32) newSnake();
                if (way >= 0 || code == 32) return true;
            }
            if (game == 3) {
                if (way >= 0) slide(way);
                if (code == 32 && stuck()) newBoard();
                if (way >= 0 || code == 32) return true;
            }
            return super.keyPressed(code, scan, modifiers);
        }

        @Override
        public void close() {
            if (game == 0) {
                client.setScreen(parent);
            } else {
                game = 0;
                aimStart = 0;
            }
        }
    }
}
