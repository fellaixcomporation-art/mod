package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.time.LocalTime;
import java.util.ArrayDeque;

public final class Hud {
    private static final int BG = 0x90101018;
    private static final long START = System.currentTimeMillis();
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown;
    private static boolean rightDown;

    private static final float[] LIST = new float[Module.values().length];
    private static final java.util.Map<String, Float> KEYS = new java.util.HashMap<>();
    private static final java.util.List<Note> NOTES = new java.util.ArrayList<>();
    private static long lastFrame = System.nanoTime();
    private static float dt;
    private static LivingEntity shownTarget;
    private static float targetShow;
    private static float healthShow;
    private static float lowShow;
    private static long targetSince;

    private record Note(String text, boolean on, long time) {}

    public static void notify(Module module) {
        if (!Module.NOTIFY.enabled) return;
        NOTES.add(new Note(module.title, module.enabled, System.currentTimeMillis()));
        if (NOTES.size() > 4) NOTES.remove(0);
    }

    public static void render(DrawContext ctx, float tickDelta) {
        long frame = System.nanoTime();
        dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        int y = 4;

        // Левый угол рисуется уменьшенным, чтобы не занимать пол-экрана
        ctx.getMatrices().push();
        ctx.getMatrices().scale(0.75f, 0.75f, 1f);

        StringBuilder mark = new StringBuilder(Module.WATERMARK.enabled ? "RW" : "");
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
        if (mark.length() > 0) y = panel(ctx, client, mark.toString(), 4, y, Module.WATERMARK);
        if (Module.SPEED.enabled) {
            double dx = player.getX() - player.prevX;
            double dz = player.getZ() - player.prevZ;
            y = panel(ctx, client, String.format("%.1f бл/с", Math.sqrt(dx * dx + dz * dz) * 20), 4, y, Module.SPEED);
        }
        if (Module.COORDS.enabled) {
            int x = player.getBlockX();
            int z = player.getBlockZ();
            y = panel(ctx, client, "XYZ " + x + " " + player.getBlockY() + " " + z
                    + " [" + player.getHorizontalFacing().asString() + "]", 4, y, Module.COORDS);
            boolean nether = client.world.getRegistryKey().getValue().getPath().equals("the_nether");
            String other = nether ? "Мир: " + (x * 8) + " " + (z * 8)
                    : "Ад: " + Math.floorDiv(x, 8) + " " + Math.floorDiv(z, 8);
            y = panel(ctx, client, other, 4, y, Module.COORDS);
        }
        if (Module.BIOME.enabled) {
            String biome = client.world.getBiome(player.getBlockPos()).getKey()
                    .map(k -> Text.translatable(k.getValue().toTranslationKey("biome")).getString()).orElse("?");
            y = panel(ctx, client, "Биом: " + biome, 4, y, Module.BIOME);
        }
        if (Module.MEMORY.enabled) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576;
            y = panel(ctx, client, "ОЗУ " + used + " / " + rt.maxMemory() / 1048576 + " МБ", 4, y, Module.MEMORY);
        }
        if (Module.HAND_ITEM.enabled && !player.getMainHandStack().isEmpty()) {
            ItemStack held = player.getMainHandStack();
            y = panel(ctx, client, held.getName().getString() + " x" + held.getCount(), 4, y, Module.HAND_ITEM);
        }
        if (Module.SESSION.enabled) {
            long s = (System.currentTimeMillis() - START) / 1000;
            y = panel(ctx, client, String.format("Сессия %02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), 4, y, Module.SESSION);
        }
        if (Module.POTIONS.enabled) {
            for (StatusEffectInstance effect : player.getStatusEffects()) {
                int sec = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                y = panel(ctx, client, effect.getEffectType().value().getName().getString()
                        + " " + (effect.getAmplifier() + 1) + "  " + time, 4, y, Module.POTIONS);
            }
        }

        ctx.getMatrices().pop();

        if (Module.INVENTORY.enabled) inventory(ctx, client, player, w, h);
        if (Module.TARGET_SQUARE.enabled && client.targetedEntity instanceof LivingEntity seen) {
            square(ctx, client, seen, tickDelta, w, h);
        }
        if (Module.HIT_MARKER.enabled && System.currentTimeMillis() - Effects.lastHit < 250) {
            for (int i = 4; i < 9; i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        ctx.fill(w / 2 + sx * i, h / 2 + sy * i, w / 2 + sx * i + 1, h / 2 + sy * i + 1,
                                Module.HIT_MARKER.color < 0 ? 0xFFFFFFFF : Config.of(Module.HIT_MARKER));
                    }
                }
            }
        }
        if (Module.COOLDOWN.enabled) {
            float charge = player.getAttackCooldownProgress(0f);
            if (charge < 1f) {
                ctx.fill(w / 2 - 12, h / 2 + 10, w / 2 + 12, h / 2 + 12, BG);
                ctx.fill(w / 2 - 12, h / 2 + 10, w / 2 - 12 + (int) (24 * charge), h / 2 + 12, Config.of(Module.COOLDOWN));
            }
        }

        if (Module.ARRAY_LIST.enabled) {
            float ly = 4;
            for (Module m : Module.values()) {
                int i = m.ordinal();
                LIST[i] = Anim.approach(LIST[i], m.enabled ? 1f : 0f, 12f, dt);
                if (LIST[i] < 0.03f) continue;
                int tw = client.textRenderer.getWidth(m.title);
                int off = (int) ((1f - LIST[i]) * (tw + 14));
                int row = (int) ly;
                ctx.fill(w - tw - 10 + off, row, w - 2 + off, row + 11, BG);
                ctx.fill(w - 2 + off, row, w + off, row + 11, Config.of(m));
                ctx.drawTextWithShadow(client.textRenderer, m.title, w - tw - 6 + off, row + 2, 0xFFFFFFFF);
                ly += 11 * LIST[i];
            }
        }

        if (Module.ARMOR.enabled) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                    EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
            int x = w / 2 + 95;
            for (EquipmentSlot slot : slots) {
                ItemStack stack = player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                ctx.drawItem(stack, x, h - 20);
                ctx.drawStackOverlay(client.textRenderer, stack, x, h - 20);
                if (stack.isDamageable()) {
                    int percent = (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage();
                    ctx.drawTextWithShadow(client.textRenderer, percent + "%", x, h - 30,
                            percent < 20 ? 0xFFFF5555 : 0xFFFFFFFF);
                }
                x += 26;
            }
        }

        if (Module.COUNTERS.enabled) {
            Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL};
            int x = w / 2 - 111;
            for (Item item : items) {
                int count = 0;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack stack = player.getInventory().getStack(i);
                    if (stack.isOf(item)) count += stack.getCount();
                }
                if (count == 0) continue;
                ctx.drawItem(new ItemStack(item), x, h - 20);
                ctx.drawTextWithShadow(client.textRenderer, "" + count, x + 4, h - 30, 0xFFFFFFFF);
                x -= 20;
            }
        }

        if (Module.KEYSTROKES.enabled) keystrokes(ctx, client, h);

        LivingEntity aimed = client.targetedEntity instanceof LivingEntity living ? living : null;
        if (aimed != null && aimed != shownTarget) {
            shownTarget = aimed;
            healthShow = aimed.getHealth() / aimed.getMaxHealth();
            targetSince = System.currentTimeMillis();
        }
        targetShow = Anim.approach(targetShow, aimed != null ? 1f : 0f, 12f, dt);
        if (Module.TARGET_HUD.enabled && shownTarget != null && targetShow > 0.05f) {
            float part = Math.max(0f, Math.min(1f, shownTarget.getHealth() / shownTarget.getMaxHealth()));
            healthShow = Anim.approach(healthShow, part, 8f, dt);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(w / 2f + 14, h / 2f + 28, 0f);
            ctx.getMatrices().scale(targetShow, targetShow, 1f);
            ctx.fill(0, -14, 110, 14, BG);
            ctx.drawTextWithShadow(client.textRenderer, shownTarget.getName().getString(), 5, -10, 0xFFFFFFFF);
            ctx.drawTextWithShadow(client.textRenderer, String.format("%.1f HP", shownTarget.getHealth()), 5, 1, 0xFFBBBBBB);
            ctx.fill(0, 12, (int) (110 * healthShow), 14, Config.of(Module.TARGET_HUD));
            ctx.getMatrices().pop();
        }

        if (Module.COMPASS.enabled) compass(ctx, client, player, w);
        if (Module.COMBO.enabled && Effects.combo > 1) {
            float pop = 1f + 0.5f * (1f - Anim.easeOut((System.currentTimeMillis() - Effects.lastHit) / 250f));
            ctx.getMatrices().push();
            ctx.getMatrices().translate(w / 2f, h / 2f - 30, 0f);
            ctx.getMatrices().scale(pop, pop, 1f);
            ctx.drawCenteredTextWithShadow(client.textRenderer, "Комбо x" + Effects.combo, 0, -4, Config.of(Module.COMBO));
            ctx.getMatrices().pop();
        }
        lowShow = Anim.approach(lowShow, Module.LOW_HP.enabled && player.getHealth() <= 6f ? 1f : 0f, 5f, dt);
        if (lowShow > 0.02f) {
            float pulse = 0.7f + 0.3f * (float) Math.sin(System.currentTimeMillis() / 180.0);
            for (int i = 0; i < 24; i++) {
                int color = ((int) (lowShow * pulse * (24 - i) * 5) << 24) | (Module.LOW_HP.color < 0 ? 0xFF2020 : Config.of(Module.LOW_HP) & 0xFFFFFF);
                ctx.fill(i, i, w - i, i + 1, color);
                ctx.fill(i, h - i - 1, w - i, h - i, color);
                ctx.fill(i, i + 1, i + 1, h - i - 1, color);
                ctx.fill(w - i - 1, i + 1, w - i, h - i - 1, color);
            }
        }
        notes(ctx, client, w, h);

        if (Module.CROSSHAIR.enabled && client.options.getPerspective().isFirstPerson()) {
            int cx = w / 2;
            int cy = h / 2;
            int c = client.targetedEntity instanceof LivingEntity ? 0xFFFF4444 : Config.of(Module.CROSSHAIR);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(cx, cy, 0f);
            ctx.getMatrices().scale(Module.CROSSHAIR.size, Module.CROSSHAIR.size, 1f);
            ctx.getMatrices().translate(-cx, -cy, 0f);
            if (Module.CROSSHAIR.option == 0) {
                ctx.fill(cx - 6, cy, cx - 2, cy + 1, c);
                ctx.fill(cx + 3, cy, cx + 7, cy + 1, c);
                ctx.fill(cx, cy - 6, cx + 1, cy - 2, c);
                ctx.fill(cx, cy + 3, cx + 1, cy + 7, c);
            } else if (Module.CROSSHAIR.option == 1) {
                ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, c);
            } else {
                outline(ctx, cx - 4, cy - 4, cx + 5, cy + 5, c);
            }
            ctx.getMatrices().pop();
        }
    }

    private static void add(StringBuilder text, String part) {
        if (text.length() > 0) text.append(" | ");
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
        Camera camera = client.gameRenderer.getCamera();
        Vec3d rel = target.getLerpedPos(tickDelta).add(0, target.getHeight() / 2, 0).subtract(camera.getPos());
        double yaw = Math.toRadians(camera.getYaw());
        double pitch = Math.toRadians(camera.getPitch());
        Vec3d forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(forward);
        double depth = rel.dotProduct(forward);
        if (depth < 0.2 || !client.options.getPerspective().isFirstPerson()) return;

        double fov = client.options.getFov().getValue();
        if (RwVisual.zooming()) fov /= RwVisual.zoomFactor();
        double scale = (h / 2.0) / Math.tan(Math.toRadians(fov) / 2);
        float x = (float) (w / 2.0 + rel.dotProduct(right) / depth * scale);
        float y = (float) (h / 2.0 - rel.dotProduct(up) / depth * scale);
        float appear = Anim.easeOut((System.currentTimeMillis() - targetSince) / 250f);
        int size = (int) (Math.max(8, Math.min(60, 0.45 * scale / depth)) * (1.8f - 0.8f * appear));

        Module m = Module.TARGET_SQUARE;
        size = (int) (size * m.size);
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
            outline(ctx, -size, -size, size, size, color);
            outline(ctx, -size + 1, -size + 1, size - 1, size - 1, color);
        } else {
            boolean round = m.option == 0;
            int thick = Math.max(2, size / 5);
            for (int corner = 0; corner < 4; corner++) {
                ctx.getMatrices().push();
                ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(corner * 90f));
                // мягкое свечение и сама скобка
                bracket(ctx, size + 1, thick + 2, round, Config.alpha(color, 0.25f));
                bracket(ctx, size, thick, round, Config.alpha(color, 0.9f));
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

    private static void inventory(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player, int w, int h) {
        int x = w - 9 * 18 - 8;
        int y = h - 3 * 18 - 40;
        ctx.fill(x - 4, y - 14, x + 9 * 18 + 4, y + 3 * 18 + 3, BG);
        ctx.fill(x - 4, y - 14, x + 9 * 18 + 4, y - 13, Config.of(Module.INVENTORY));
        ctx.drawTextWithShadow(client.textRenderer, "Инвентарь", x, y - 10, 0xFFFFFFFF);
        for (int i = 0; i < 27; i++) {
            ItemStack stack = player.getInventory().getStack(i + 9);
            int sx = x + i % 9 * 18;
            int sy = y + i / 9 * 18;
            ctx.fill(sx, sy, sx + 17, sy + 17, 0x40FFFFFF);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, sx, sy);
            ctx.drawStackOverlay(client.textRenderer, stack, sx, sy);
        }
    }

    private static void compass(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player, int w) {
        String[] names = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        float yaw = player.getYaw();
        ctx.fill(w / 2 - 80, 4, w / 2 + 80, 17, BG);
        for (int i = 0; i < names.length; i++) {
            float diff = ((i * 45 - yaw) % 360 + 540) % 360 - 180;
            if (Math.abs(diff) > 70) continue;
            ctx.drawCenteredTextWithShadow(client.textRenderer, names[i], w / 2 + (int) diff, 7, 0xFFFFFFFF);
        }
        ctx.fill(w / 2, 17, w / 2 + 1, 20, Config.of(Module.COMPASS));
    }

    private static void notes(DrawContext ctx, MinecraftClient client, int w, int h) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.time() > 2000);
        int y = h - 130;
        for (Note note : NOTES) {
            long age = now - note.time();
            float in = Anim.easeOut(age / 250f) * Anim.easeOut((2000 - age) / 250f);
            String text = note.text() + (note.on() ? ": вкл" : ": выкл");
            int tw = client.textRenderer.getWidth(text);
            int x = w - (int) ((tw + 14) * in);
            ctx.fill(x, y, x + tw + 10, y + 15, BG);
            ctx.fill(x, y, x + 2, y + 15, note.on() ? Config.of(Module.NOTIFY) : 0xFF666677);
            ctx.drawTextWithShadow(client.textRenderer, text, x + 6, y + 4, 0xFFFFFFFF);
            y -= 17;
        }
    }

    private static int panel(DrawContext ctx, MinecraftClient client, String text, int x, int y, Module module) {
        int tw = client.textRenderer.getWidth(text);
        ctx.fill(x, y, x + tw + 10, y + 13, BG);
        ctx.fill(x, y, x + 2, y + 13, Config.of(module));
        ctx.drawTextWithShadow(client.textRenderer, text, x + 6, y + 3, 0xFFFFFFFF);
        return y + 15;
    }

    private static int cps(ArrayDeque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.removeFirst();
        return clicks.size();
    }

    private static void keystrokes(DrawContext ctx, MinecraftClient client, int h) {
        long now = System.currentTimeMillis();
        boolean l = client.options.attackKey.isPressed();
        boolean r = client.options.useKey.isPressed();
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;

        int y = h - 92;
        key(ctx, client, "W", client.options.forwardKey, 26, y, 20);
        key(ctx, client, "A", client.options.leftKey, 4, y + 22, 20);
        key(ctx, client, "S", client.options.backKey, 26, y + 22, 20);
        key(ctx, client, "D", client.options.rightKey, 48, y + 22, 20);
        key(ctx, client, "ЛКМ " + cps(LEFT, now), client.options.attackKey, 4, y + 44, 31);
        key(ctx, client, "ПКМ " + cps(RIGHT, now), client.options.useKey, 37, y + 44, 31);
        key(ctx, client, "___", client.options.jumpKey, 4, y + 66, 64);
    }

    private static void key(DrawContext ctx, MinecraftClient client, String label, KeyBinding binding, int x, int y, int width) {
        float press = Anim.approach(KEYS.getOrDefault(binding.getTranslationKey() + width, 0f),
                binding.isPressed() ? 1f : 0f, 22f, dt);
        KEYS.put(binding.getTranslationKey() + width, press);
        ctx.fill(x, y, x + width, y + 20, Anim.mix(BG, Config.of(Module.KEYSTROKES), press));
        ctx.drawCenteredTextWithShadow(client.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }
}
