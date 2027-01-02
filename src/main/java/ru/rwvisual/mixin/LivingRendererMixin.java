package ru.rwvisual.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import ru.rwvisual.EntityLink;
import ru.rwvisual.Glow;

@Mixin(LivingEntityRenderer.class)
public class LivingRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void rwvisual$link(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
        ((EntityLink) state).rwvisual$entity(entity);
        // убираем ванильное покраснение, иначе свой цвет удара не видно
        if (Glow.hitColor(entity, 1) != 0) state.hurt = false;
    }

    @Inject(method = "getMixColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void rwvisual$tint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Glow.skin(((EntityLink) state).rwvisual$entity(), cir.getReturnValueI()));
    }
}
