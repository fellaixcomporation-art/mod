package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

/** Хотбар в стиле клиента вместо ванильного. Размеры те же, чтобы здоровье и опыт не съезжали. */
public final class Hotbar {
    private static float selectedShown;
    private static long lastFrame = System.nanoTime();

    public static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        long frame = System.nanoTime();
        float dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;

        Module m = Module.HOTBAR;
        int color = Config.of(m);
        int back = Config.alpha(0x100F18, 0.82f * m.alpha);
        int cell = Config.alpha(0xFFFFFF, 0.08f * m.alpha);
        int x = ctx.getScaledWindowWidth() / 2 - 91;
        int y = ctx.getScaledWindowHeight() - 22;
        int selected = player.getInventory().selectedSlot;
        selectedShown = Anim.approach(selectedShown, selected, 18f * m.speed, dt);

        if (m.option == 0) {
            // одна общая панель с обводкой
            Ui.round(ctx, x - 1, y - 2, 184, 23, 8, Config.alpha(color, 0.5f * m.alpha));
            Ui.round(ctx, x, y - 1, 182, 21, 7, back);
        } else if (m.option == 1) {
            // каждый слот отдельной карточкой
            for (int i = 0; i < 9; i++) Ui.round(ctx, x + 2 + i * 20, y, 18, 19, 5, back);
        } else {
            // минимализм: только тонкая черта снизу
            Ui.round(ctx, x, y + 19, 182, 2, 1, Config.alpha(color, 0.35f * m.alpha));
        }

        float sx = x + 1 + selectedShown * 20;
        if (m.option == 2) {
            Ui.round(ctx, sx + 2, y + 19, 16, 2, 1, color);
        } else {
            Ui.round(ctx, sx, y - 1, 20, 21, 6, color);
            Ui.round(ctx, sx + 1, y, 18, 19, 5, Config.alpha(0x100F18, 0.9f));
            Ui.round(ctx, sx + 1, y, 18, 19, 5, Config.alpha(color, 0.3f));
        }

        for (int i = 0; i < 9; i++) {
            if (m.option == 0 && i != selected) Ui.round(ctx, x + 2 + i * 20, y + 1, 18, 17, 4, cell);
            item(ctx, client, player.getInventory().getStack(i), x + 3 + i * 20, y + 1);
        }

        // предмет во второй руке отдельным слотом со стороны этой руки
        ItemStack off = player.getOffHandStack();
        if (!off.isEmpty()) {
            int ox = player.getMainArm() == Arm.RIGHT ? x - 27 : x + 188;
            Ui.round(ctx, ox - 1, y - 2, 23, 23, 8, Config.alpha(color, 0.5f * m.alpha));
            Ui.round(ctx, ox, y - 1, 21, 21, 7, back);
            item(ctx, client, off, ox + 3, y + 1);
        }
    }

    private static void item(DrawContext ctx, MinecraftClient client, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        ctx.drawItem(stack, x, y);
        ctx.drawStackOverlay(client.textRenderer, stack, x, y);
    }
}
