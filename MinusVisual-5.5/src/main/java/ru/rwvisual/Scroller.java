package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;
import ru.rwvisual.mixin.HandledScreenAccessor;

/** ItemScroller: Shift + зажатая ЛКМ переносит предметы из слотов, по которым водишь мышкой. */
public final class Scroller {
    private static boolean held;
    private static Slot last;

    public static void frame(Screen screen) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.SCROLLER.enabled || client.player == null || client.interactionManager == null
                || screen instanceof CreativeInventoryScreen || !(screen instanceof HandledScreen<?> handled)) {
            held = false;
            return;
        }
        long window = client.getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS
                && (InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_RIGHT_SHIFT));
        if (!down) {
            held = false;
            return;
        }
        Slot slot = ((HandledScreenAccessor) handled).rwvisual$focusedSlot();
        if (!held) {
            // первый слот переносит сама игра
            held = true;
            last = slot;
            return;
        }
        ScreenHandler handler = handled.getScreenHandler();
        if (slot != null && slot != last && slot.hasStack() && handler.getCursorStack().isEmpty()) {
            client.interactionManager.clickSlot(handler.syncId, slot.id, 0, SlotActionType.QUICK_MOVE, client.player);
        }
        last = slot;
    }
}
