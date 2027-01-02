package ru.rwvisual;

import net.minecraft.client.gui.widget.ButtonWidget;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class RwVisual implements ClientModInitializer {
    public static KeyBinding menuKey;
    public static KeyBinding zoomKey;
    public static KeyBinding markKey;
    public static KeyBinding nearKey;
    public static KeyBinding copyKey;
    public static KeyBinding freeLookKey;

    /** Читаем клавишу напрямую: C занята и самой игрой, поэтому обычная проверка не срабатывает. */
    public static boolean zooming() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.ZOOM.enabled || client.currentScreen != null) return false;
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(zoomKey);
        if (key.getCode() < 0) return false;
        long window = client.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getCode()) == GLFW.GLFW_PRESS;
        }
        return InputUtil.isKeyPressed(window, key.getCode());
    }

    public static float zoomFactor() {
        return new float[]{4f, 2f, 8f}[Module.ZOOM.option];
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Меню MinusVisual", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "MinusVisual"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Зум", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "MinusVisual"));

        markKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Поставить метку", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "MinusVisual"));

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
                ScreenEvents.afterRender(screen).register((s, ctx, x, y, delta) -> Scroller.frame(s)));

        nearKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Команда /near", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "MinusVisual"));

        Emotes.key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Эмоции (держать)", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "MinusVisual"));
        ClientTickEvents.END_CLIENT_TICK.register(Emotes::tick);

        CommandFix.register();
        ClientSendMessageEvents.COMMAND.register(Near::onCommand);
        ClientReceiveMessageEvents.ALLOW_GAME.register(
                (message, overlay) -> overlay || Near.onMessage(message.getString()));

        copyKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Копировать координаты", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "MinusVisual"));

        freeLookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Фрилук (держать)", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "MinusVisual"));

        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (overlay || !Module.CHAT_TIME.enabled) return message;
            String time = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            return Text.literal("§7[" + time + "] §r").append(message);
        });

        // обычный список серверов (например, после отключения) подменяем своим
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!Module.MAIN_MENU.enabled || client.currentScreen == null
                    || client.currentScreen.getClass() != net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen.class
                    || client.currentScreen == ServerScreen.classic) return;
            client.setScreen(new ServerScreen(new TitleScreen()));
        });

        // выбранный ник возвращаем один раз после запуска, ванильное меню подменяем своим
        boolean[] applied = {false};
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.currentScreen == null || client.currentScreen.getClass() != TitleScreen.class) return;
            if (!applied[0]) {
                applied[0] = true;
                if (Accounts.valid(Accounts.current)) Accounts.use(Accounts.current);
            }
            if (Module.MAIN_MENU.enabled) client.setScreen(new MainMenuScreen());
        });

        // в классическом меню оставляем кнопку, чтобы вернуть своё
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen.getClass() != TitleScreen.class || Module.MAIN_MENU.enabled) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("MinusVisual"), button -> {
                Module.MAIN_MENU.enabled = true;
                Config.save();
            }).dimensions(4, 4, 90, 20).build());
        });

        // клон не настоящий: удар по нему не уходит на сервер, но эффекты показываются
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                Clone.is(entity) ? ActionResult.FAIL : ActionResult.PASS);

        // Пока открыт чат, блоки на экране можно перетаскивать
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) -> button != 0 || !Hud.press(x, y));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, x, y, button) -> {
                Hud.release();
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register(
                    (s, x, y, horizontal, vertical) -> !Hud.wheel(x, y, vertical));
            ScreenEvents.afterRender(screen).register((s, ctx, x, y, delta) -> Hud.editorFrame(ctx, x, y));
            ScreenEvents.remove(screen).register(s -> Hud.release());
        });

        InvManager.register();
        ClientTickEvents.END_CLIENT_TICK.register(Effects::tick);
        HudRenderCallback.EVENT.register((context, tickCounter) -> Hud.render(context, tickCounter.getTickDelta(true)));
        WorldRenderEvents.AFTER_ENTITIES.register(WorldFx::render);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) Effects.onAttack(player, entity);
            if (world.isClient && Clone.is(entity)) {
                ((LivingEntity) entity).animateDamage(player.getYaw());
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            Effects.restoreGamma(client);
            Config.save();
        });
    }
}
