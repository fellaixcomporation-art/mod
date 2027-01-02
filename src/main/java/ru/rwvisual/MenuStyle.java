package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.AddServerScreen;
import net.minecraft.client.gui.screen.multiplayer.DirectConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

/** Оформление экранов настроек, выбора сервера и мира. Сами экраны и их кнопки остаются игровыми. */
public final class MenuStyle {
    public static boolean styled(Screen screen) {
        return Module.MAIN_MENU.enabled && (screen instanceof MultiplayerScreen || screen instanceof SelectWorldScreen
                || screen instanceof AddServerScreen || screen instanceof DirectConnectScreen
                || screen instanceof OptionsScreen || screen instanceof GameOptionsScreen
                || screen instanceof PackScreen);
    }

    public static boolean active() {
        return styled(MinecraftClient.getInstance().currentScreen);
    }

    public static void slider(DrawContext ctx, int x, int y, int w, int h, String text, float value,
                              boolean enabled, boolean over) {
        int color = Config.accent();
        Ui.round(ctx, x, y, w, h, 9, Config.alpha(color, over ? 0.9f : 0.5f));
        Ui.round(ctx, x + 1, y + 1, w - 2, h - 2, 8, 0xF0151320);
        float filled = Math.max(8f, (w - 2) * value);
        Ui.round(ctx, x + 1, y + 1, filled, h - 2, 8, Config.alpha(color, 0.45f));
        Ui.round(ctx, x + 2 + (w - 8) * value, y + 3, 4, h - 6, 2, 0xFFFFFFFF);
        Ui.center(ctx, Ui.trim(text, w - 6), x + w / 2, y + (h - 8) / 2, enabled ? 0xFFFFFFFF : 0xFF77758A);
    }

    public static void button(DrawContext ctx, int x, int y, int w, int h, String text, boolean enabled,
                              boolean over) {
        int color = Config.accent();
        boolean lit = enabled && over;
        Ui.round(ctx, x, y, w, h, 9, Config.alpha(color, enabled ? 0.9f : 0.3f));
        Ui.round(ctx, x + 1, y + 1, w - 2, h - 2, 8, Anim.mix(0xF0151320, color, lit ? 0.85f : 0.18f));
        Snow.cap(ctx, x, y, w);
        Ui.center(ctx, Ui.trim(text, w - 6), x + w / 2, y + (h - 8) / 2, enabled ? 0xFFFFFFFF : 0xFF77758A);
    }
}
