package ru.rwvisual.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.MenuStyle;

@Mixin(PressableWidget.class)
public class ButtonStyleMixin {
    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void rwvisual$button(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!MenuStyle.active()) return;
        ClickableWidget widget = (ClickableWidget) (Object) this;
        MenuStyle.button(context, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(),
                widget.getMessage().getString(), widget.active, widget.isSelected());
        ci.cancel();
    }
}
