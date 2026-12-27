package ru.rwvisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class RwVisual implements ClientModInitializer {
    public static KeyBinding menuKey;
    public static KeyBinding zoomKey;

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
                "Меню RW Visual", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "RW Visual"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Зум", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "RW Visual"));

        ClientTickEvents.END_CLIENT_TICK.register(Effects::tick);
        HudRenderCallback.EVENT.register((context, tickCounter) -> Hud.render(context, tickCounter.getTickDelta(true)));
        WorldRenderEvents.AFTER_ENTITIES.register(WorldFx::render);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) Effects.onAttack(player, entity);
            return ActionResult.PASS;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            Effects.restoreGamma(client);
            Config.save();
        });
    }
}
