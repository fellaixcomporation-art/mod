package ru.rwvisual;

import net.minecraft.item.ArrowItem;
import net.minecraft.world.LightType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class Hud {
    private static final long START = System.currentTimeMillis();
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown;
    private static boolean rightDown;

    private static final int COUNT = Module.values().length;
    private static final float[] LIST = new float[COUNT];
    /** Где сейчас нарисован каждый блок: x, y, ширина, высота. */
    private static final float[][] BOUNDS = new float[COUNT][];
    private static final float[][] LAST = new float[COUNT][];
    private static final java.util.Map<String, Float> KEYS = new java.util.HashMap<>();
    private static final List<Note> NOTES = new ArrayList<>();
    private static long lastFrame = System.nanoTime();
    private static float dt;
    private static LivingEntity shownTarget;
    private static float targetShow;
    private static float healthShow;
    private static float lowShow;
    private static long targetSince;
    private static boolean editing;
    private static long stopwatch;

    private static Module dragged;
    private static float dragX;
    private static float dragY;

    private record Note(String text, boolean on, long time) {}

    public static void notify(Module module) {
        if (!Module.NOTIFY.enabled) return;
        NOTES.add(new Note(module.title, module.enabled, System.currentTimeMillis()));
        if (NOTES.size() > 4) NOTES.remove(0);
    }

    // ---------- перетаскивание при открытом чате ----------

    private static Module at(double mx, double my) {
        for (Module m : Module.values()) {
            float[] b = BOUNDS[m.ordinal()];
            if (b != null && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) return m;
        }
        return null;
    }

    public static boolean press(double mx, double my) {
        Module m = at(mx, my);
        if (m == null) return false;
        dragged = m;
        dragX = (float) mx - BOUNDS[m.ordinal()][0];
        dragY = (float) my - BOUNDS[m.ordinal()][1];
        return true;
    }

    public static void release() {
        if (dragged != null) Config.save();
        dragged = null;
    }

    public static boolean wheel(double mx, double my, double amount) {
        Module m = at(mx, my);
        if (m == null) return false;
        m.size = Math.max(0.5f, Math.min(2.5f, m.size + (float) Math.signum(amount) * 0.1f));
        Config.save();
        return true;
    }

    public static void editorFrame(DrawContext ctx, int mouseX, int mouseY) {
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        if (dragged != null) {
            dragged.x = Math.max(0f, Math.min(0.98f, (mouseX - dragX) / w));
            dragged.y = Math.max(0f, Math.min(0.96f, (mouseY - dragY) / h));
        }
        String hint = "Тяните блоки мышкой. Колёсико над блоком меняет размер.";
        int tw = Ui.width(hint);
        Ui.round(ctx, w / 2f - tw / 2f - 8, h - 62, tw + 16, 16, 8, 0xD0101018);
        Ui.center(ctx, hint, w / 2, h - 58, 0xFFFFFFFF);
    }

    // ---------- отрисовка ----------

    private static int back(Module m) {
        return Config.alpha(0x12111B, 0.72f * m.alpha);
    }

    private static void element(DrawContext ctx, Module m, float defaultX, float defaultY, Supplier<int[]> painter) {
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        int id = m.ordinal();
        float scale = m.size;
        float[] last = LAST[id] == null ? new float[]{0, 0} : LAST[id];
        float x = m.x < 0 ? defaultX : m.x * w;
        float y = m.y < 0 ? defaultY : m.y * h;
        x = Math.max(0, Math.min(x, w - last[0] * scale));
        y = Math.max(0, Math.min(y, h - last[1] * scale));
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0f);
        ctx.getMatrices().scale(scale, scale, 1f);
        int[] size = painter.get();
        if (size != null) {
            LAST[id] = new float[]{size[0], size[1]};
            BOUNDS[id] = new float[]{x, y, size[0] * scale, size[1] * scale};
            // панель цели уменьшается при исчезновении и рисует свой снег сама
            if (m != Module.TARGET_HUD && m != Module.KEYSTROKES) Snow.cap(ctx, 0, 0, size[0]);
            if (editing) outline(ctx, -2, -2, size[0] + 2, size[1] + 2, Config.accent());
        }
        ctx.getMatrices().pop();
    }

    private static float lastWidth(Module m) {
        return LAST[m.ordinal()] == null ? 0 : LAST[m.ordinal()][0] * m.size;
    }

    private static float lastHeight(Module m) {
        return LAST[m.ordinal()] == null ? 0 : LAST[m.ordinal()][1] * m.size;
    }

    /** Карточка со строками текста и цветной полоской. */
    private static int[] card(DrawContext ctx, Module m, List<String> lines) {
        if (lines.isEmpty()) {
            if (!editing) return null;
            lines = List.of(m.title);
        }
        int width = 0;
        for (String line : lines) width = Math.max(width, Ui.width(line));
        width += 16;
        int height = lines.size() * 11 + 6;
        Ui.round(ctx, 0, 0, width, height, 5, back(m));
        Ui.round(ctx, 3, 4, 2, height - 8, 1, Config.of(m));
        for (int i = 0; i < lines.size(); i++) Ui.draw(ctx, lines.get(i), 9, 4 + i * 11, 0xFFFFFFFF);
        return new int[]{width, height};
    }

    public static void render(DrawContext ctx, float tickDelta) {
        long frame = System.nanoTime();
        dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;
        for (int i = 0; i < COUNT; i++) BOUNDS[i] = null;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;
        // сдвиг вперёд, иначе таблица сервера справа и боссбар перекрывают наши блоки
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 1000f);
        layout(ctx, client, player, tickDelta);
        ctx.getMatrices().pop();
    }

    private static void layout(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player, float tickDelta) {
        editing = client.currentScreen instanceof ChatScreen;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        if (Module.CINEMA.enabled) {
            Module m = Module.CINEMA;
            int bar = (int) (h * 0.08f * m.size);
            int black = Config.alpha(0, m.alpha);
            ctx.fill(0, 0, w, bar, black);
            ctx.fill(0, h - bar, w, h, black);
        }
        if (Module.HOTBAR_GLOW.enabled) {
            Module m = Module.HOTBAR_GLOW;
            float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 400.0 * m.speed);
            for (int i = 0; i < 4; i++) {
                outline(ctx, w / 2 - 92 - i, h - 23 - i, w / 2 + 92 + i, h + i,
                        Config.alpha(Config.of(m), m.alpha * pulse * (1f - i * 0.24f)));
            }
        }
        if (Module.TOP_LINE.enabled) {
            Module m = Module.TOP_LINE;
            double shift = System.currentTimeMillis() / 4000.0 * m.speed;
            int thick = Math.max(1, Math.round(2 * m.size));
            for (int x = 0; x < w; x += 4) {
                double hue = x / (double) w - shift;
                int rgb = java.awt.Color.HSBtoRGB((float) (hue - Math.floor(hue)), 0.7f, 1f);
                ctx.fill(x, 0, x + 4, thick, Config.alpha(rgb, m.alpha));
            }
        }
        List<String> mark = markLines(client, player);
        if (!mark.isEmpty()) element(ctx, Module.WATERMARK, 4, 4, () -> card(ctx, Module.WATERMARK, mark));

        List<String> info = infoLines(client, player);
        if (!info.isEmpty()) element(ctx, Module.SPEED, 4, 44, () -> card(ctx, Module.SPEED, info));
        if (Module.COORDS.enabled) element(ctx, Module.COORDS, 4, 23, () -> coords(ctx, client, player));

        if (Module.ITEM_COOLDOWN.enabled) {
            List<Cooldowns.Row> rows = Cooldowns.rows(player, tickDelta);
            element(ctx, Module.ITEM_COOLDOWN, w / 2f - lastWidth(Module.ITEM_COOLDOWN) / 2f, h * 0.64f,
                    () -> cooldowns(ctx, rows));
        }
        if (Module.TIMER.enabled && !Extras.timeLeft().isEmpty()) {
            List<String> timer = List.of("Таймер " + Extras.timeLeft());
            element(ctx, Module.TIMER, w / 2f + 90, 4, () -> card(ctx, Module.TIMER, timer));
        }
        Helpers.Active held = Helpers.current(player);
        if (held != null) {
            List<String> zone = List.of(held.kind().title(),
                    Helpers.describe(held.kind().shape(), held.size()), held.source());
            element(ctx, held.module(), w / 2f - 24 - lastWidth(held.module()), h * 0.52f,
                    () -> card(ctx, held.module(), zone));
        }
        if (Module.FPS_GRAPH.enabled) {
            element(ctx, Module.FPS_GRAPH, 4, h * 0.6f, () -> fpsGraph(ctx, client));
        }
        if (Module.PICKUP_LOG.enabled) {
            List<Extras.Pickup> picked = Extras.recent();
            if (!picked.isEmpty() || editing) {
                element(ctx, Module.PICKUP_LOG, w / 2f + 100, h * 0.62f,
                        () -> pickups(ctx, picked));
            }
        }
        if (Module.POTIONS.enabled) {
            element(ctx, Module.POTIONS, 4, h * 0.4f, () -> potions(ctx, client, player));
        }
        if (Module.NEAR.enabled) {
            List<String> near = Near.lines();
            element(ctx, Module.NEAR, w - lastWidth(Module.NEAR) - 4, h * 0.3f, () -> card(ctx, Module.NEAR, near));
        }
        if (Module.BUILD_HELPER.enabled && !Schematics.placed.isEmpty()) {
            List<String> build = Schematics.progress(client);
            element(ctx, Module.BUILD_HELPER, w - lastWidth(Module.BUILD_HELPER) - 4, h * 0.55f,
                    () -> card(ctx, Module.BUILD_HELPER, build));
        }
        if (Module.ARRAY_LIST.enabled) {
            element(ctx, Module.ARRAY_LIST, w - lastWidth(Module.ARRAY_LIST) - 2, 4, () -> arrayList(ctx));
        }
        if (Module.INVENTORY.enabled) {
            element(ctx, Module.INVENTORY, w - lastWidth(Module.INVENTORY) - 4,
                    h - lastHeight(Module.INVENTORY) - 30, () -> inventory(ctx, client, player));
        }
        if (Module.ARMOR.enabled) element(ctx, Module.ARMOR, w / 2f + 95, h - 34, () -> armor(ctx, client, player));
        if (Module.COUNTERS.enabled) {
            element(ctx, Module.COUNTERS, w / 2f - 95 - lastWidth(Module.COUNTERS), h - 34, () -> counters(ctx, player));
        }
        if (Module.KEYSTROKES.enabled) element(ctx, Module.KEYSTROKES, 4, h - 92, () -> keystrokes(ctx, client));
        if (Module.COMPASS.enabled) element(ctx, Module.COMPASS, w / 2f - 80, 4, () -> compass(ctx, player));

        targetPanel(ctx, client, w, h);
        if (Module.WAYPOINTS.enabled) waypoints(ctx, player, w, h);
        LivingEntity seen = Seen.target(client);
        if (Module.TARGET_SQUARE.enabled && seen != null) {
            square(ctx, client, seen, tickDelta, w, h);
        }
        center(ctx, client, player, w, h);
        screenEdges(ctx, player, w, h);
        notes(ctx, w, h);
    }

    private static List<String> markLines(MinecraftClient client, ClientPlayerEntity player) {
        StringBuilder mark = new StringBuilder(Module.WATERMARK.enabled ? "MinusVisual" : "");
        if (Module.FPS.enabled) add(mark, client.getCurrentFps() + " FPS");
        if (Module.PING.enabled) {
            PlayerListEntry entry = client.getNetworkHandler() == null ? null
                    : client.getNetworkHandler().getPlayerListEntry(player.getUuid());
            add(mark, (entry == null ? 0 : entry.getLatency()) + " ms");
        }
        if (Module.CLOCK.enabled) {
            LocalTime time = LocalTime.now();
            add(mark, String.format("%02d:%02d", time.getHour(), time.getMinute()));
        }
        return mark.length() == 0 ? List.of() : List.of(mark.toString());
    }

    private static List<String> infoLines(MinecraftClient client, ClientPlayerEntity player) {
        List<String> lines = new ArrayList<>();
        if (Module.SPEED.enabled) {
            double dx = player.getX() - player.prevX;
            double dz = player.getZ() - player.prevZ;
            lines.add(String.format("%.1f бл/с", Math.sqrt(dx * dx + dz * dz) * 20));
        }
        if (Module.BIOME.enabled) {
            lines.add("Биом: " + client.world.getBiome(player.getBlockPos()).getKey()
                    .map(k -> Text.translatable(k.getValue().toTranslationKey("biome")).getString()).orElse("?"));
        }
        if (Module.MEMORY.enabled) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576;
            lines.add("ОЗУ " + used + " / " + rt.maxMemory() / 1048576 + " МБ");
        }
        if (Module.HAND_ITEM.enabled && !player.getMainHandStack().isEmpty()) {
            ItemStack held = player.getMainHandStack();
            lines.add(held.getName().getString() + " x" + held.getCount());
        }
        if (Module.LIGHT_INFO.enabled) {
            lines.add("Свет: " + client.world.getLightLevel(LightType.BLOCK, player.getBlockPos()));
            lines.add("День: " + (client.world.getTimeOfDay() / 24000 + 1));
        }
        if (Module.SUPPLIES.enabled) {
            int arrows = 0;
            int free = 0;
            for (int i = 0; i < 36; i++) {
                ItemStack stack = player.getInventory().getStack(i);
                if (stack.isEmpty()) free++;
                else if (stack.getItem() instanceof ArrowItem) arrows += stack.getCount();
            }
            lines.add("Стрелы: " + arrows);
            lines.add("Свободно слотов: " + free);
        }
        if (Module.STOPWATCH.enabled) {
            if (stopwatch == 0) stopwatch = System.currentTimeMillis();
            long t = System.currentTimeMillis() - stopwatch;
            lines.add(String.format("Секундомер %02d:%02d.%d", t / 60000, t / 1000 % 60, t / 100 % 10));
        } else {
            stopwatch = 0;
        }
        if (Module.SESSION.enabled) {
            long s = (System.currentTimeMillis() - START) / 1000;
            lines.add(String.format("Сессия %02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        }
        if (Module.ONLINE.enabled && client.getNetworkHandler() != null) {
            lines.add("Онлайн: " + client.getNetworkHandler().getPlayerList().size());
        }
        // миры на серверах называются по-разному, поэтому исключаем только ад и энд
        String world = client.world.getRegistryKey().getValue().getPath();
        if (Module.DAY_TIMER.enabled && !world.equals("the_nether") && !world.equals("the_end")) {
            long day = client.world.getTimeOfDay() % 24000;
            boolean night = day >= 13000 && day < 23000;
            long left = (night ? 23000 - day : day < 13000 ? 13000 - day : 37000 - day) / 20;
            lines.add(String.format(night ? "До утра %d:%02d" : "До ночи %d:%02d", left / 60, left % 60));
        }
        if (Module.DISTANCE.enabled) lines.add("Пройдено: " + Extras.walked() + " м");
        return lines;
    }

    private static final int[] FRAMES = new int[60];
    private static long sampled;

    private static int[] fpsGraph(DrawContext ctx, MinecraftClient client) {
        Module m = Module.FPS_GRAPH;
        long now = System.currentTimeMillis();
        if (now - sampled > 250) {
            sampled = now;
            System.arraycopy(FRAMES, 1, FRAMES, 0, FRAMES.length - 1);
            FRAMES[FRAMES.length - 1] = client.getCurrentFps();
        }
        int top = 1;
        for (int value : FRAMES) top = Math.max(top, value);
        Ui.round(ctx, 0, 0, 128, 46, 6, back(m));
        Ui.draw(ctx, "FPS " + FRAMES[FRAMES.length - 1], 6, 4, 0xFFFFFFFF);
        for (int i = 0; i < FRAMES.length; i++) {
            int bar = FRAMES[i] * 26 / top;
            ctx.fill(4 + i * 2, 42 - bar, 5 + i * 2, 42, Config.of(m));
        }
        return new int[]{128, 46};
    }

    private static int[] pickups(DrawContext ctx, List<Extras.Pickup> picked) {
        Module m = Module.PICKUP_LOG;
        if (picked.isEmpty()) return card(ctx, m, List.of(m.title));
        int width = 0;
        for (Extras.Pickup pickup : picked) width = Math.max(width, Ui.width("+" + pickup.count + " " + pickup.name));
        width += 32;
        int y = 0;
        for (Extras.Pickup pickup : picked) {
            Ui.round(ctx, 0, y, width, 18, 6, back(m));
            ctx.drawItem(pickup.stack, 3, y + 1);
            Ui.draw(ctx, "+" + pickup.count, 23, y + 5, Config.of(m));
            Ui.draw(ctx, pickup.name, 23 + Ui.width("+" + pickup.count + " "), y + 5, 0xFFFFFFFF);
            y += 20;
        }
        return new int[]{width, y - 2};
    }

    /** Для каждого эффекта: самая большая длительность, прошлая и когда появился. */
    private static final java.util.Map<Object, long[]> EFFECTS = new java.util.HashMap<>();
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    /** Карточки эффектов: название, время, полоска и справа значок эффекта. */
    private static int[] potions(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player) {
        Module m = Module.POTIONS;
        List<StatusEffectInstance> list = new ArrayList<>(player.getStatusEffects());
        list.sort(java.util.Comparator.comparingInt(
                (StatusEffectInstance e) -> e.isInfinite() ? Integer.MAX_VALUE : e.getDuration()));
        java.util.Set<Object> now = new java.util.HashSet<>();
        for (StatusEffectInstance effect : list) now.add(effect.getEffectType());
        EFFECTS.keySet().retainAll(now);
        if (list.isEmpty()) return editing ? card(ctx, m, List.of(m.title)) : null;

        List<String> names = new ArrayList<>();
        int width = 96;
        for (StatusEffectInstance effect : list) {
            int level = effect.getAmplifier();
            String name = effect.getEffectType().value().getName().getString();
            if (level > 0) name += " " + (level < ROMAN.length ? ROMAN[level] : String.valueOf(level + 1));
            names.add(name);
            width = Math.max(width, Ui.width(name) + 40);
        }
        int y = 0;
        long millis = System.currentTimeMillis();
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance effect = list.get(i);
            int ticks = effect.getDuration();
            long[] state = EFFECTS.computeIfAbsent(effect.getEffectType(), key -> new long[]{ticks, ticks, millis});
            if (ticks > state[1] + 20) state[0] = ticks;
            state[0] = Math.max(state[0], ticks);
            state[1] = ticks;

            boolean bad = effect.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL;
            boolean ending = !effect.isInfinite() && ticks <= 200;
            int own = 0xFF000000 | effect.getEffectType().value().getColor();
            int sec = ticks / 20;
            String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
            int timeColor = ending && millis / 300 % 2 == 0 ? 0xFFFF5555 : 0xFFB8B8C8;
            float left = effect.isInfinite() ? 1f : Math.min(1f, ticks / (float) Math.max(1, state[0]));
            float slide = (1f - Anim.easeOut((millis - state[2]) / 250f)) * -20f;

            ctx.getMatrices().push();
            ctx.getMatrices().translate(slide, 0f, 0f);
            Ui.round(ctx, 0, y, width, 26, 7, back(m));
            Ui.draw(ctx, names.get(i), 7, y + 4, bad ? 0xFFFF8080 : 0xFFFFFFFF);
            Ui.draw(ctx, time, 7, y + 14, timeColor);
            Ui.round(ctx, width - 25, y + 2, 22, 22, 6, Config.alpha(own, 0.35f * m.alpha));
            ctx.drawSpriteStretched(RenderLayer::getGuiTextured,
                    client.getStatusEffectSpriteManager().getSprite(effect.getEffectType()),
                    width - 23, y + 4, 18, 18);
            Ui.round(ctx, 6, y + 23.5f, Math.max(2f, (width - 36) * left), 1.5f, 0.7f, own);
            ctx.getMatrices().pop();
            y += 29;
        }
        return new int[]{width, y - 3};
    }

    /** Название, таймер и справа значок предмета. */
    private static int[] cooldowns(DrawContext ctx, List<Cooldowns.Row> rows) {
        Module m = Module.ITEM_COOLDOWN;
        if (rows.isEmpty()) return card(ctx, m, List.of("Перезарядка: нет"));
        int names = 0;
        for (Cooldowns.Row row : rows) names = Math.max(names, Ui.width(row.stack().getName().getString()));
        int width = names + 74;
        int y = 0;
        for (Cooldowns.Row row : rows) {
            Ui.round(ctx, 0, y, width, 20, 6, back(m));
            Ui.draw(ctx, row.stack().getName().getString(), 7, y + 6, 0xFFFFFFFF);
            Ui.draw(ctx, row.time(), width - 24 - Ui.width(row.time()), y + 6, Config.of(m));
            ctx.drawItem(row.stack(), width - 20, y + 2);
            Ui.round(ctx, 6, y + 17, Math.max(2f, (width - 32) * row.left()), 1.5f, 0.7f, Config.of(m));
            y += 23;
        }
        return new int[]{width, y - 3};
    }

    /** Компактная строка координат с пересчётом ад/мир. */
    private static int[] coords(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player) {
        Module m = Module.COORDS;
        int color = Config.of(m);
        int px = player.getBlockX();
        int pz = player.getBlockZ();
        boolean nether = client.world.getRegistryKey().getValue().getPath().equals("the_nether");
        String other = (nether ? "Мир " : "Ад ") + (nether ? px * 8 : Math.floorDiv(px, 8))
                + " " + (nether ? pz * 8 : Math.floorDiv(pz, 8));
        String[] letters = {"X", "Y", "Z"};
        String[] values = {String.valueOf(px), String.valueOf(player.getBlockY()), String.valueOf(pz)};
        int width = 12 + Ui.width(other) + 8;
        for (int i = 0; i < 3; i++) width += Ui.width(letters[i]) + Ui.width(values[i]) + 9;
        Ui.round(ctx, 0, 0, width, 17, 8, back(m));
        int x = 8;
        for (int i = 0; i < 3; i++) {
            Ui.draw(ctx, letters[i], x, 4, color);
            x += Ui.width(letters[i]) + 3;
            Ui.draw(ctx, values[i], x, 4, 0xFFFFFFFF);
            x += Ui.width(values[i]) + 6;
        }
        Ui.round(ctx, x, 2, Ui.width(other) + 8, 13, 6, Config.alpha(color, 0.28f * m.alpha));
        Ui.draw(ctx, other, x + 4, 4, 0xFFDDDDEE);
        return new int[]{width, 17};
    }

    private static int[] arrayList(DrawContext ctx) {
        Module list = Module.ARRAY_LIST;
        int width = 40;
        for (Module m : Module.values()) {
            if (m.enabled) width = Math.max(width, Ui.width(m.title) + 14);
        }
        float y = 0;
        for (Module m : Module.values()) {
            int i = m.ordinal();
            LIST[i] = Anim.approach(LIST[i], m.enabled ? 1f : 0f, 12f, dt);
            if (LIST[i] < 0.03f) continue;
            int tw = Ui.width(m.title) + 12;
            float x = width - tw + (1f - LIST[i]) * tw;
            Ui.round(ctx, x, y, tw, 11, 4, back(list));
            Ui.draw(ctx, m.title, (int) x + 6, (int) y + 2, Config.of(m.color < 0 ? list : m));
            y += 12 * LIST[i];
        }
        return new int[]{width, Math.max(12, (int) y)};
    }

    private static int[] inventory(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player) {
        Module m = Module.INVENTORY;
        Ui.round(ctx, 0, 0, 170, 72, 7, back(m));
        Ui.draw(ctx, "Инвентарь", 6, 4, Config.of(m));
        for (int i = 0; i < 27; i++) {
            ItemStack stack = player.getInventory().getStack(i + 9);
            int x = 4 + i % 9 * 18;
            int y = 16 + i / 9 * 18;
            Ui.round(ctx, x, y, 17, 17, 3, 0x22FFFFFF);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, x, y);
            ctx.drawStackOverlay(client.textRenderer, stack, x, y);
        }
        return new int[]{170, 72};
    }

    private static int[] armor(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        List<ItemStack> stacks = new ArrayList<>();
        for (EquipmentSlot slot : slots) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty()) stacks.add(stack);
        }
        if (stacks.isEmpty()) return editing ? card(ctx, Module.ARMOR, List.of()) : null;
        int width = stacks.size() * 24 + 4;
        Ui.round(ctx, 0, 0, width, 32, 6, back(Module.ARMOR));
        int x = 6;
        for (ItemStack stack : stacks) {
            ctx.drawItem(stack, x, 3);
            ctx.drawStackOverlay(client.textRenderer, stack, x, 3);
            if (stack.isDamageable()) {
                int percent = (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage();
                Ui.center(ctx, percent + "%", x + 8, 21, percent < 20 ? 0xFFFF5555 : Config.of(Module.ARMOR));
            }
            x += 24;
        }
        return new int[]{width, 32};
    }

    private static int[] counters(DrawContext ctx, ClientPlayerEntity player) {
        Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL};
        List<Item> found = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (Item item : items) {
            int count = 0;
            for (int i = 0; i < player.getInventory().size(); i++) {
                ItemStack stack = player.getInventory().getStack(i);
                if (stack.isOf(item)) count += stack.getCount();
            }
            if (count > 0) {
                found.add(item);
                counts.add(count);
            }
        }
        if (found.isEmpty()) return editing ? card(ctx, Module.COUNTERS, List.of()) : null;
        int width = found.size() * 22 + 4;
        Ui.round(ctx, 0, 0, width, 32, 6, back(Module.COUNTERS));
        for (int i = 0; i < found.size(); i++) {
            ctx.drawItem(new ItemStack(found.get(i)), 5 + i * 22, 3);
            Ui.center(ctx, String.valueOf(counts.get(i)), 13 + i * 22, 21, Config.of(Module.COUNTERS));
        }
        return new int[]{width, 32};
    }

    private static int[] keystrokes(DrawContext ctx, MinecraftClient client) {
        long now = System.currentTimeMillis();
        boolean l = client.options.attackKey.isPressed();
        boolean r = client.options.useKey.isPressed();
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;

        key(ctx, "W", client.options.forwardKey, 22, 0, 20);
        key(ctx, "A", client.options.leftKey, 0, 22, 20);
        key(ctx, "S", client.options.backKey, 22, 22, 20);
        key(ctx, "D", client.options.rightKey, 44, 22, 20);
        key(ctx, "ЛКМ " + cps(LEFT, now), client.options.attackKey, 0, 44, 31);
        key(ctx, "ПКМ " + cps(RIGHT, now), client.options.useKey, 33, 44, 31);
        key(ctx, "―", client.options.jumpKey, 0, 66, 64);
        return new int[]{64, 86};
    }

    private static void key(DrawContext ctx, String label, KeyBinding binding, int x, int y, int width) {
        Module m = Module.KEYSTROKES;
        float press = Anim.approach(KEYS.getOrDefault(binding.getTranslationKey(), 0f),
                binding.isPressed() ? 1f : 0f, 22f, dt);
        KEYS.put(binding.getTranslationKey(), press);
        Ui.round(ctx, x, y, width, 20, 5, Anim.mix(back(m), Config.of(m), press));
        Snow.cap(ctx, x, y, width);
        Ui.center(ctx, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }

    private static int cps(ArrayDeque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.removeFirst();
        return clicks.size();
    }

    private static int[] compass(DrawContext ctx, ClientPlayerEntity player) {
        String[] names = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        float yaw = player.getYaw();
        Ui.round(ctx, 0, 0, 160, 15, 7, back(Module.COMPASS));
        for (int i = 0; i < names.length; i++) {
            float diff = ((i * 45 - yaw) % 360 + 540) % 360 - 180;
            if (Math.abs(diff) > 70) continue;
            Ui.center(ctx, names[i], 80 + (int) diff, 3, 0xFFFFFFFF);
        }
        Ui.round(ctx, 79, 13, 2, 5, 1, Config.of(Module.COMPASS));
        return new int[]{160, 18};
    }

    private static void targetPanel(DrawContext ctx, MinecraftClient client, int w, int h) {
        LivingEntity aimed = Seen.target(client);
        // цель ушла в невидимость - панель пропадает сразу
        if (shownTarget != null && shownTarget.isInvisible()) {
            shownTarget = null;
            targetShow = 0f;
        }
        if (aimed != null && aimed != shownTarget) {
            shownTarget = aimed;
            healthShow = aimed.getHealth() / aimed.getMaxHealth();
            targetSince = System.currentTimeMillis();
        }
        targetShow = Anim.approach(targetShow, aimed != null || editing ? 1f : 0f, 12f, dt);
        Module m = Module.TARGET_HUD;
        if (!m.enabled || targetShow < 0.05f) return;
        element(ctx, m, w / 2f + 14, h / 2f + 14, () -> {
            String name = shownTarget == null ? "Цель" : shownTarget.getName().getString();
            float health = shownTarget == null ? 20f : shownTarget.getHealth();
            float part = shownTarget == null ? 1f
                    : Math.max(0f, Math.min(1f, health / shownTarget.getMaxHealth()));
            healthShow = Anim.approach(healthShow, part, 8f, dt);
            float grow = editing ? 1f : targetShow;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0f, 17f, 0f);
            ctx.getMatrices().scale(grow, grow, 1f);
            ctx.getMatrices().translate(0f, -17f, 0f);
            Ui.round(ctx, 0, 0, 120, 34, 7, back(m));
            Ui.draw(ctx, Ui.trim(name, 108), 7, 5, 0xFFFFFFFF);
            Ui.draw(ctx, String.format("%.1f HP", health), 7, 17, 0xFFBBBBCC);
            Ui.round(ctx, 7, 28, 106, 3, 1.5f, 0x40FFFFFF);
            Ui.round(ctx, 7, 28, 106 * healthShow, 3, 1.5f, Config.of(m));
            Snow.cap(ctx, 0, 0, 120);
            ctx.getMatrices().pop();
            return new int[]{120, 34};
        });
    }

    private static void waypoints(DrawContext ctx, ClientPlayerEntity player, int w, int h) {
        Module m = Module.WAYPOINTS;
        for (Waypoint point : Waypoint.here()) {
            Vec3d pos = new Vec3d(point.x + 0.5, point.y + 1.5, point.z + 0.5);
            Projection.Point screen = Projection.project(pos, w, h);
            if (screen == null) continue;
            String label = point.name + "  " + (int) Math.sqrt(player.squaredDistanceTo(pos)) + " м";
            int tw = Ui.width(label);
            int color = Config.PALETTE[Math.floorMod(point.color, Config.PALETTE.length)];
            ctx.getMatrices().push();
            ctx.getMatrices().translate(screen.x(), screen.y(), 0f);
            ctx.getMatrices().scale(m.size, m.size, 1f);
            Ui.round(ctx, -tw / 2f - 6, -18, tw + 12, 14, 6, back(m));
            Ui.center(ctx, label, 0, -15, 0xFFFFFFFF);
            Ui.round(ctx, -3, -2, 6, 6, 3, color);
            ctx.getMatrices().pop();
        }
    }

    private static void center(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player, int w, int h) {
        if (Module.HIT_MARKER.enabled && System.currentTimeMillis() - Effects.lastHit < 250) {
            marker(ctx, w / 2f, h / 2f);
        }
        if (Module.COOLDOWN.enabled) {
            float charge = player.getAttackCooldownProgress(0f);
            if (charge < 1f) {
                Module m = Module.COOLDOWN;
                Ui.round(ctx, w / 2f - 12 * m.size, h / 2f + 10, 24 * m.size, 3, 1.5f, back(m));
                Ui.round(ctx, w / 2f - 12 * m.size, h / 2f + 10, 24 * m.size * charge, 3, 1.5f, Config.of(m));
            }
        }
        if (Module.COMBO.enabled && Effects.combo > 1) {
            float pop = 1f + 0.5f * (1f - Anim.easeOut((System.currentTimeMillis() - Effects.lastHit) / 250f));
            pop *= Module.COMBO.size;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(w / 2f, h / 2f - 30, 0f);
            ctx.getMatrices().scale(pop, pop, 1f);
            Ui.center(ctx, "Комбо x" + Effects.combo, 0, -4, Config.of(Module.COMBO));
            ctx.getMatrices().pop();
        }
        if (Module.CROSSHAIR.enabled && client.options.getPerspective().isFirstPerson()) {
            Module m = Module.CROSSHAIR;
            int color = Seen.target(client) != null ? 0xFFFF4444 : Config.of(m);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(w / 2f, h / 2f, 0f);
            ctx.getMatrices().scale(m.size, m.size, 1f);
            Crosshairs.draw(ctx, m.option, -7, -7, 1, Config.alpha(color, m.alpha));
            ctx.getMatrices().pop();
        }
    }

    static void marker(DrawContext ctx, float x, float y) {
        Module m = Module.HIT_MARKER;
        int color = m.color < 0 ? 0xFFFFFFFF : Config.of(m);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0f);
        ctx.getMatrices().scale(m.size, m.size, 1f);
        for (int i = 4; i < 9; i++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) ctx.fill(sx * i, sy * i, sx * i + 1, sy * i + 1, color);
            }
        }
        ctx.getMatrices().pop();
    }

    private static void screenEdges(DrawContext ctx, ClientPlayerEntity player, int w, int h) {
        Module m = Module.LOW_HP;
        lowShow = Anim.approach(lowShow, m.enabled && player.getHealth() <= 6f ? 1f : 0f, 5f, dt);
        if (lowShow <= 0.02f) return;
        float pulse = 0.7f + 0.3f * (float) Math.sin(System.currentTimeMillis() / 180.0 * m.speed);
        int rgb = m.color < 0 ? 0xFF2020 : Config.of(m) & 0xFFFFFF;
        int depth = (int) (24 * m.size);
        for (int i = 0; i < depth; i++) {
            int color = Config.alpha(rgb, lowShow * pulse * m.alpha * 0.45f * (depth - i) / depth);
            ctx.fill(i, i, w - i, i + 1, color);
            ctx.fill(i, h - i - 1, w - i, h - i, color);
            ctx.fill(i, i + 1, i + 1, h - i - 1, color);
            ctx.fill(w - i - 1, i + 1, w - i, h - i - 1, color);
        }
    }

    private static void notes(DrawContext ctx, int w, int h) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.time() > 2000);
        int y = h - 140;
        for (Note note : NOTES) {
            long age = now - note.time();
            float in = Anim.easeOut(age / 250f) * Anim.easeOut((2000 - age) / 250f);
            String text = note.text() + (note.on() ? ": вкл" : ": выкл");
            int tw = Ui.width(text);
            int x = w - (int) ((tw + 20) * in);
            Ui.round(ctx, x, y, tw + 16, 17, 6, back(Module.NOTIFY));
            Ui.round(ctx, x + 5, y + 6, 5, 5, 2.5f, note.on() ? Config.of(Module.NOTIFY) : 0xFF666677);
            Ui.draw(ctx, text, x + 13, y + 5, 0xFFFFFFFF);
            y -= 20;
        }
    }

    private static void add(StringBuilder text, String part) {
        if (text.length() > 0) text.append("  |  ");
        text.append(part);
    }

    private static void outline(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, y2 - 1, x2, y2, color);
        ctx.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        ctx.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }

    /** Квадрат рисуется только на цели под прицелом, то есть сквозь стены её не видно. */
    private static void square(DrawContext ctx, MinecraftClient client, LivingEntity target,
                               float tickDelta, int w, int h) {
        if (!client.options.getPerspective().isFirstPerson()) return;
        Vec3d middle = target.getLerpedPos(tickDelta).add(0, target.getHeight() / 2, 0);
        Projection.Point screen = Projection.project(middle, w, h);
        if (screen == null) return;
        Module m = Module.TARGET_SQUARE;
        float appear = Anim.easeOut((System.currentTimeMillis() - targetSince) / 250f);
        int size = (int) (Math.max(8, Math.min(60, 0.45 * screen.scale() / screen.depth()))
                * (1.8f - 0.8f * appear) * m.size);
        squareShape(ctx, screen.x(), screen.y(), size);
    }

    static void squareShape(DrawContext ctx, float x, float y, int size) {
        Module m = Module.TARGET_SQUARE;
        double time = System.currentTimeMillis() / 1000.0 * m.speed;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0f);
        if (m.option != 1) {
            float angle = (float) (time * 90 % 360 + Math.sin(time * 2) * 25);
            ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        }
        float pulse = 1f + 0.06f * (float) Math.sin(time * 5);
        ctx.getMatrices().scale(pulse, pulse, 1f);
        int color = Config.of(m);
        if (m.option == 1) {
            outline(ctx, -size, -size, size, size, Config.alpha(color, m.alpha));
            outline(ctx, -size + 1, -size + 1, size - 1, size - 1, Config.alpha(color, m.alpha));
        } else {
            boolean round = m.option == 0;
            int thick = Math.max(2, (int) (size / 5f * m.amount));
            for (int corner = 0; corner < 4; corner++) {
                ctx.getMatrices().push();
                ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(corner * 90f));
                bracket(ctx, size + 1, thick + 2, round, Config.alpha(color, 0.25f * m.alpha));
                bracket(ctx, size, thick, round, Config.alpha(color, 0.9f * m.alpha));
                ctx.getMatrices().pop();
            }
        }
        ctx.getMatrices().pop();
    }

    /** Одна скруглённая скобка в левом верхнем углу квадрата. */
    private static void bracket(DrawContext ctx, int size, int thick, boolean round, int color) {
        int length = Math.max(thick + 2, (int) (size * 0.65f));
        int radius = round ? Math.min(length - 1, thick * 2) : 0;
        int start = -size;
        ctx.fill(start + radius, start, start + length, start + thick, color);
        ctx.fill(start, start + Math.max(radius, thick), start + thick, start + length, color);
        for (int row = 0; row < radius; row++) {
            for (int col = 0; col < radius; col++) {
                double d = Math.hypot(radius - col - 0.5, radius - row - 0.5);
                if (d <= radius && d >= radius - thick) {
                    ctx.fill(start + col, start + row, start + col + 1, start + row + 1, color);
                }
            }
        }
        if (radius == 0) ctx.fill(start, start + thick, start + thick, start + thick, color);
    }
}
