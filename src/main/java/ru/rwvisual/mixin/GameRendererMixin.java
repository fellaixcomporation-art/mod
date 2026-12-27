package ru.rwvisual.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rwvisual.Module;
import ru.rwvisual.RwVisual;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void rwvisual$zoom(CallbackInfoReturnable<Float> cir) {
        if (Module.ZOOM.enabled && RwVisual.zoomKey.isPressed() && MinecraftClient.getInstance().currentScreen == null) {
            cir.setReturnValue(cir.getReturnValueF() / 4.0f);
        }
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void rwvisual$noHurtCam(CallbackInfo ci) {
        if (Module.NO_HURT_CAM.enabled) ci.cancel();
    }
}
