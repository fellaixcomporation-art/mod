package ru.rwvisual.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import ru.rwvisual.EntityLink;
import ru.rwvisual.Glow;

@Mixin(HeldItemFeatureRenderer.class)
public class ThirdPersonToolMixin {
    private static final String RENDER = "renderItem(Lnet/minecraft/client/render/entity/state/ArmedEntityRenderState;"
            + "Lnet/minecraft/client/render/item/ItemRenderState;Lnet/minecraft/util/Arm;"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @ModifyVariable(method = RENDER, at = @At("HEAD"), argsOnly = true, require = 0)
    private VertexConsumerProvider rwvisual$wrap(VertexConsumerProvider value, ArmedEntityRenderState state,
                                                 ItemRenderState item, Arm arm, MatrixStack matrices,
                                                 VertexConsumerProvider consumers, int light) {
        LivingEntity entity = ((EntityLink) state).rwvisual$entity();
        ItemStack stack = entity == null ? null : entity.getStackInArm(arm);
        return Glow.tool(value, entity, stack);
    }

    // здесь матрицы уже стоят там же, где будет нарисован предмет
    @Inject(method = RENDER, require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/ItemRenderState;render(Lnet/minecraft/client/util/math/MatrixStack;"
                    + "Lnet/minecraft/client/render/VertexConsumerProvider;II)V"))
    private void rwvisual$charm(ArmedEntityRenderState state, ItemRenderState item, Arm arm, MatrixStack matrices,
                                VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        LivingEntity entity = ((EntityLink) state).rwvisual$entity();
        if (entity == null) return;
        ru.rwvisual.Charms.render(matrices, consumers, entity, entity.getStackInArm(arm), arm == Arm.LEFT, false);
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void rwvisual$done(ArmedEntityRenderState state, ItemRenderState item, Arm arm, MatrixStack matrices,
                               VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        Glow.end();
    }
}
