package ru.rwvisual;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryOps;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import ru.rwvisual.mixin.HandledScreenAccessor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Наборы вещей: запоминает расположение инвентаря и подсказывает, что куда положить
 * и чего не хватает. Сам вещи не перекладывает.
 */
public final class InvManager {
    public static final class Entry {
        int slot;
        String id;
        String name;
        int count;
        JsonElement data;
        transient ItemStack stack;
    }

    public static final class Kit {
        String name;
        List<Entry> items = new ArrayList<>();
    }

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static final int MAX = 4;
    private static final int WIDTH = 134;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rwvisual_inventories.json");

    private static List<Kit> kits;
    private static boolean open;
    private static int selected = -1;
    private static int deleting = -1;
    private static boolean swallow;
    private static final List<Hit> HITS = new ArrayList<>();
    private static Hit panel;

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) return;
            HITS.clear();
            panel = null;
            deleting = -1;
            swallow = false;
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(ctx, inventory, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) -> {
                swallow = click(x, y, button);
                return !swallow;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, x, y, button) -> {
                boolean block = swallow;
                swallow = false;
                return !block;
            });
        });
    }

    private static boolean click(double x, double y, int button) {
        if (!Module.INV_MANAGER.enabled) return false;
        for (Hit hit : HITS) {
            if (hit.has(x, y)) {
                if (button == 0) hit.action.run();
                return true;
            }
        }
        return panel != null && panel.has(x, y);
    }

    private static List<Kit> kits() {
        if (kits != null) return kits;
        kits = new ArrayList<>();
        try {
            if (Files.exists(FILE)) {
                List<Kit> read = new Gson().fromJson(Files.readString(FILE, StandardCharsets.UTF_8),
                        new TypeToken<List<Kit>>() { }.getType());
                if (read != null) kits.addAll(read);
            }
        } catch (Exception e) {
            System.err.println("[MinusVisual] Не удалось прочитать наборы: " + e);
        }
        return kits;
    }

    private static void store() {
        try {
            Files.writeString(FILE, new Gson().toJson(kits()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[MinusVisual] Не удалось сохранить наборы: " + e);
        }
    }

    private static RegistryOps<JsonElement> ops() {
        return MinecraftClient.getInstance().player.getRegistryManager().getOps(JsonOps.INSTANCE);
    }

    private static void save() {
        if (kits().size() >= MAX) return;
        PlayerInventory inventory = MinecraftClient.getInstance().player.getInventory();
        Kit kit = new Kit();
        int number = 1;
        while (taken("Набор " + number)) number++;
        kit.name = "Набор " + number;
        for (int slot = 0; slot <= 40; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            Entry entry = new Entry();
            entry.slot = slot;
            entry.id = Registries.ITEM.getId(stack.getItem()).toString();
            entry.name = stack.getName().getString();
            entry.count = stack.getCount();
            try {
                entry.data = ItemStack.CODEC.encodeStart(ops(), stack).result().orElse(null);
            } catch (Exception e) {
                entry.data = null;
            }
            entry.stack = stack.copy();
            kit.items.add(entry);
        }
        kits().add(kit);
        selected = kits().size() - 1;
        store();
    }

    private static boolean taken(String name) {
        for (Kit kit : kits()) if (name.equals(kit.name)) return true;
        return false;
    }

    public static void rename(Kit kit, String name) {
        if (!name.isBlank()) kit.name = name.trim();
        store();
    }

    private static ItemStack stack(Entry entry) {
        if (entry.stack != null) return entry.stack;
        if (entry.data != null) {
            try {
                entry.stack = ItemStack.CODEC.parse(ops(), entry.data).result().orElse(null);
            } catch (Exception e) {
                entry.stack = null;
            }
        }
        if (entry.stack == null) {
            entry.stack = new ItemStack(Registries.ITEM.get(Identifier.of(entry.id)), Math.max(1, entry.count));
        }
        return entry.stack;
    }

    /** Одинаковыми считаются вещи с одним типом и названием. */
    private static boolean same(Entry entry, ItemStack stack) {
        return !stack.isEmpty() && entry.id.equals(Registries.ITEM.getId(stack.getItem()).toString())
                && entry.name.equals(stack.getName().getString());
    }

    private static Map<String, Integer> missing(Kit kit, PlayerInventory inventory) {
        Map<String, Integer> need = new LinkedHashMap<>();
        Map<String, Entry> sample = new LinkedHashMap<>();
        for (Entry entry : kit.items) {
            String key = entry.id + "|" + entry.name;
            need.merge(key, entry.count, Integer::sum);
            sample.put(key, entry);
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        need.forEach((key, count) -> {
            int have = 0;
            for (int slot = 0; slot <= 40; slot++) {
                if (same(sample.get(key), inventory.getStack(slot))) have += inventory.getStack(slot).getCount();
            }
            if (have < count) result.merge(sample.get(key).name, count - have, Integer::sum);
        });
        return result;
    }

    private static void button(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my,
                               Runnable action) {
        Hit hit = new Hit(x, y, w, h, action);
        Ui.round(ctx, x, y, w, h, 4, hit.has(mx, my) ? Config.accent() : 0xFF2A2738);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        HITS.add(hit);
    }

    private static void render(DrawContext ctx, InventoryScreen screen, int mx, int my) {
        HITS.clear();
        panel = null;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.INV_MANAGER.enabled || client.player == null) return;
        HandledScreenAccessor bounds = (HandledScreenAccessor) screen;
        int left = bounds.rwvisual$x();
        int top = bounds.rwvisual$y();
        PlayerInventory inventory = client.player.getInventory();
        if (selected >= kits().size()) selected = -1;
        Kit kit = selected < 0 ? null : kits().get(selected);

        if (kit != null) ghosts(ctx, screen, kit, inventory, left, top);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 300f);
        button(ctx, left + 176 - 60, top - 18, 60, 15, "Наборы", mx, my, () -> open = !open);
        ItemStack hovered = null;
        if (open) {
            Map<String, Integer> lack = kit == null ? Map.of() : missing(kit, inventory);
            int lines = kit == null ? 0 : lack.isEmpty() ? 1 : 1 + Math.min(5, lack.size()) + (lack.size() > 5 ? 1 : 0);
            int height = 38 + kits().size() * 15 + (kit == null ? 0 : 100 + lines * 10) + 4;
            int x = Math.max(2, left - WIDTH - 4);
            int y = Math.max(2, Math.min(top, screen.height - height - 2));
            panel = new Hit(x, y, WIDTH, height, () -> { });
            Ui.round(ctx, x, y, WIDTH, height, 8, 0xF0121119);
            Ui.center(ctx, "Наборы вещей", x + WIDTH / 2, y + 5, Config.accent());
            int row = y + 18;
            button(ctx, x + 4, row, WIDTH - 8, 15, kits().size() < MAX ? "+ Сохранить инвентарь" : "Мест нет (максимум 4)",
                    mx, my, InvManager::save);
            row += 19;
            for (int i = 0; i < kits().size(); i++) {
                int index = i;
                Hit hit = new Hit(x + 4, row, WIDTH - 8, 13, () -> {
                    selected = selected == index ? -1 : index;
                    deleting = -1;
                });
                Ui.round(ctx, hit.x, hit.y, hit.w, hit.h, 4,
                        i == selected ? Config.alpha(Config.accent(), 0.55f) : hit.has(mx, my) ? 0xFF2A2738 : 0xFF1C1A27);
                Ui.draw(ctx, Ui.trim(kits().get(i).name, WIDTH - 16), hit.x + 4, hit.y + 2, 0xFFFFFFFF);
                HITS.add(hit);
                row += 15;
            }
            if (kit != null) {
                int half = (WIDTH - 11) / 2;
                button(ctx, x + 4, row, half, 14, "Имя", mx, my, () -> {
                    if (client.player.currentScreenHandler.getCursorStack().isEmpty()) {
                        client.setScreen(new InvRenameScreen(kit));
                    }
                });
                button(ctx, x + 7 + half, row, half, 14, deleting == selected ? "Точно?" : "Удалить", mx, my, () -> {
                    if (deleting != selected) {
                        deleting = selected;
                        return;
                    }
                    kits().remove(selected);
                    selected = deleting = -1;
                    store();
                });
                row += 18;
                for (int slot = 0; slot <= 40; slot++) {
                    int col = slot < 36 ? slot % 9 : slot == 40 ? 5 : 39 - slot;
                    int line = slot >= 36 ? 62 : slot < 9 ? 44 : (slot / 9 - 1) * 14;
                    int cx = x + 4 + col * 14;
                    int cy = row + line;
                    ctx.fill(cx, cy, cx + 13, cy + 13, 0xFF1C1A27);
                    for (Entry entry : kit.items) {
                        if (entry.slot != slot) continue;
                        ItemStack item = stack(entry);
                        ctx.getMatrices().push();
                        ctx.getMatrices().translate(cx + 0.5f, cy + 0.5f, 0f);
                        ctx.getMatrices().scale(0.75f, 0.75f, 0.75f);
                        ctx.drawItem(item, 0, 0);
                        ctx.drawStackOverlay(client.textRenderer, item, 0, 0);
                        ctx.getMatrices().pop();
                        if (mx >= cx && mx < cx + 13 && my >= cy && my < cy + 13) hovered = item;
                    }
                }
                row += 80;
                if (lack.isEmpty()) {
                    Ui.draw(ctx, "Всё на месте", x + 5, row, 0xFF6EE7A0);
                } else {
                    Ui.draw(ctx, "Не хватает:", x + 5, row, 0xFFFF7B7B);
                    int shown = 0;
                    for (Map.Entry<String, Integer> item : lack.entrySet()) {
                        if (shown++ == 5) {
                            Ui.draw(ctx, "...и ещё " + (lack.size() - 5), x + 5, row += 10, 0xFF9C9AAE);
                            break;
                        }
                        String count = " x" + item.getValue();
                        Ui.draw(ctx, Ui.trim(item.getKey(), WIDTH - 12 - Ui.width(count)) + count, x + 5, row += 10,
                                0xFFFFFFFF);
                    }
                }
            }
        }
        if (hovered != null) ctx.drawTooltip(client.textRenderer, Text.literal(hovered.getName().getString()), mx, my);
        ctx.getMatrices().pop();
    }

    /** Подсказки прямо в слотах: жёлтая рамка - слот пуст, красная - лежит другое. */
    private static void ghosts(DrawContext ctx, InventoryScreen screen, Kit kit, PlayerInventory inventory,
                               int left, int top) {
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory != inventory) continue;
            for (Entry entry : kit.items) {
                if (entry.slot != slot.getIndex() || same(entry, slot.getStack())) continue;
                int x = left + slot.x;
                int y = top + slot.y;
                boolean empty = slot.getStack().isEmpty();
                ctx.getMatrices().push();
                if (empty) {
                    ctx.drawItem(stack(entry), x, y);
                } else {
                    ctx.getMatrices().translate(x, y, 40f);
                    ctx.getMatrices().scale(0.5f, 0.5f, 0.5f);
                    ctx.drawItem(stack(entry), 0, 0);
                }
                ctx.getMatrices().pop();
                ctx.getMatrices().push();
                ctx.getMatrices().translate(0f, 0f, 210f);
                if (empty) ctx.fill(x, y, x + 16, y + 16, 0x808B8B8B);
                ctx.drawBorder(x - 1, y - 1, 18, 18, empty ? 0xFFFFD23F : 0xFFFF4D4D);
                ctx.getMatrices().pop();
            }
        }
    }
}
