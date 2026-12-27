package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayDeque;

public final class Hud {
    private static final int BG = 0x90101018;
    private static final long START = System.currentTimeMillis();
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown;
    private static boolean rightDown;

    public static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        int y = 4;

        if (Module.WATERMARK.enabled) y = panel(ctx, client, "RW Visual", 4, y);
        if (Module.INFO.enabled) {
            PlayerListEntry entry = client.getNetworkHandler() == null ? null
                    : client.getNetworkHandler().getPlayerListEntry(player.getUuid());
            int ping = entry == null ? 0 : entry.getLatency();
            y = panel(ctx, client, "FPS " + client.getCurrentFps() + " | Пинг " + ping, 4, y);
        }
        if (Module.COORDS.enabled) {
            int x = player.getBlockX();
            int z = player.getBlockZ();
            y = panel(ctx, client, "XYZ " + x + " " + player.getBlockY() + " " + z
                    + " [" + player.getHorizontalFacing().asString() + "]", 4, y);
            boolean nether = client.world.getRegistryKey().getValue().getPath().equals("the_nether");
            String other = nether ? "Мир: " + (x * 8) + " " + (z * 8)
                    : "Ад: " + Math.floorDiv(x, 8) + " " + Math.floorDiv(z, 8);
            y = panel(ctx, client, other, 4, y);
        }
        if (Module.SESSION.enabled) {
            long s = (System.currentTimeMillis() - START) / 1000;
            y = panel(ctx, client, String.format("Сессия %02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), 4, y);
        }
        if (Module.POTIONS.enabled) {
            for (StatusEffectInstance effect : player.getStatusEffects()) {
                int sec = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                y = panel(ctx, client, effect.getEffectType().value().getName().getString()
                        + " " + (effect.getAmplifier() + 1) + "  " + time, 4, y);
            }
        }

        if (Module.ARRAY_LIST.enabled) {
            int ly = 4;
            for (Module m : Module.values()) {
                if (!m.enabled) continue;
                int tw = client.textRenderer.getWidth(m.title);
                ctx.fill(w - tw - 10, ly, w - 2, ly + 11, BG);
                ctx.fill(w - 2, ly, w, ly + 11, Config.accent());
                ctx.drawTextWithShadow(client.textRenderer, m.title, w - tw - 6, ly + 2, 0xFFFFFFFF);
                ly += 11;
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

        if (Module.TARGET_HUD.enabled && client.targetedEntity instanceof LivingEntity target) {
            int x = w / 2 + 14;
            int ty = h / 2 + 14;
            float part = Math.max(0f, Math.min(1f, target.getHealth() / target.getMaxHealth()));
            ctx.fill(x, ty, x + 110, ty + 28, BG);
            ctx.drawTextWithShadow(client.textRenderer, target.getName().getString(), x + 5, ty + 4, 0xFFFFFFFF);
            ctx.drawTextWithShadow(client.textRenderer, String.format("%.1f HP", target.getHealth()), x + 5, ty + 15, 0xFFBBBBBB);
            ctx.fill(x, ty + 26, x + (int) (110 * part), ty + 28, Config.accent());
        }

        if (Module.CROSSHAIR.enabled && client.options.getPerspective().isFirstPerson()) {
            int cx = w / 2;
            int cy = h / 2;
            int c = client.targetedEntity instanceof LivingEntity ? 0xFFFF4444 : Config.accent();
            ctx.fill(cx - 6, cy, cx - 2, cy + 1, c);
            ctx.fill(cx + 3, cy, cx + 7, cy + 1, c);
            ctx.fill(cx, cy - 6, cx + 1, cy - 2, c);
            ctx.fill(cx, cy + 3, cx + 1, cy + 7, c);
        }
    }

    private static int panel(DrawContext ctx, MinecraftClient client, String text, int x, int y) {
        int tw = client.textRenderer.getWidth(text);
        ctx.fill(x, y, x + tw + 10, y + 13, BG);
        ctx.fill(x, y, x + 2, y + 13, Config.accent());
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
        ctx.fill(x, y, x + width, y + 20, binding.isPressed() ? Config.accent() : BG);
        ctx.drawCenteredTextWithShadow(client.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }
}
