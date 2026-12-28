package ru.rwvisual.mixin;

import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Module;

@Mixin(InGameOverlayRenderer.class)
public class OverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void rwvisual$fireDown(MatrixStack matrices, VertexConsumerProvider consumers, CallbackInfo ci) {
        matrices.push();
        if (Module.LOW_FIRE.enabled) matrices.translate(0.0f, -0.3f, 0.0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void rwvisual$fireRestore(MatrixStack matrices, VertexConsumerProvider consumers, CallbackInfo ci) {
        matrices.pop();
    }

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true)
    private static void rwvisual$noWater(CallbackInfo ci) {
        if (Module.WATER_VIEW.enabled) ci.cancel();
    }
}
