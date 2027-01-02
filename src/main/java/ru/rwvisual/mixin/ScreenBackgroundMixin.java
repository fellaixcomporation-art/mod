package ru.rwvisual.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Backdrop;
import ru.rwvisual.MenuStyle;

@Mixin(Screen.class)
public class ScreenBackgroundMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void rwvisual$background(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        if (MenuStyle.styled(screen)) {
            // в игре настройки затемняем, чтобы было видно, что меняется
            if (net.minecraft.client.MinecraftClient.getInstance().world != null) {
                context.fill(0, 0, screen.width, screen.height, 0x90080710);
            } else {
                Backdrop.render(context, screen.width, screen.height);
            }
            ci.cancel();
        }
    }
}
