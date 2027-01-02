package ru.rwvisual.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.MenuStyle;

@Mixin(SliderWidget.class)
public class SliderStyleMixin {
    @Shadow
    protected double value;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true, require = 0)
    private void rwvisual$slider(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!MenuStyle.active()) return;
        ClickableWidget widget = (ClickableWidget) (Object) this;
        MenuStyle.slider(context, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(),
                widget.getMessage().getString(), (float) value, widget.active, widget.isSelected());
        ci.cancel();
    }
}
