package ru.rwvisual.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Module;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void rwvisual$hotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (Module.HOTBAR.enabled) {
            ru.rwvisual.Hotbar.render(context);
            ci.cancel();
        }
    }

    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void rwvisual$hideEffects(CallbackInfo ci) {
        if (Module.POTIONS.enabled) ci.cancel();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void rwvisual$hideCrosshair(CallbackInfo ci) {
        if (Module.CROSSHAIR.enabled) ci.cancel();
    }
}
