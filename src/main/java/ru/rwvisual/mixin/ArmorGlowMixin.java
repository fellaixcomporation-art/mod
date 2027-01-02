package ru.rwvisual.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import ru.rwvisual.EntityLink;
import ru.rwvisual.Glow;

@Mixin(ArmorFeatureRenderer.class)
public class ArmorGlowMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/util/math/MatrixStack;"
            + "Lnet/minecraft/client/render/VertexConsumerProvider;I"
            + "Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V";

    @ModifyVariable(method = RENDER, at = @At("HEAD"), argsOnly = true, require = 0)
    private VertexConsumerProvider rwvisual$wrap(VertexConsumerProvider value, MatrixStack matrices,
                                                 VertexConsumerProvider consumers, int light,
                                                 BipedEntityRenderState state, float a, float b) {
        return Glow.armor(value, ((EntityLink) state).rwvisual$entity());
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void rwvisual$done(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                               BipedEntityRenderState state, float a, float b, CallbackInfo ci) {
        Glow.end();
    }
}
