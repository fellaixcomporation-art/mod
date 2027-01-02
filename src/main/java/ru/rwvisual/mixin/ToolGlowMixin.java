package ru.rwvisual.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import ru.rwvisual.Glow;

@Mixin(HeldItemRenderer.class)
public class ToolGlowMixin {
    private static final String RENDER = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;"
            + "Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @ModifyVariable(method = RENDER, at = @At("HEAD"), argsOnly = true, require = 0)
    private VertexConsumerProvider rwvisual$wrap(VertexConsumerProvider value, LivingEntity entity, ItemStack stack,
                                                 ModelTransformationMode mode, boolean left, MatrixStack matrices,
                                                 VertexConsumerProvider consumers, int light) {
        if (mode.isFirstPerson()) ru.rwvisual.Charms.render(matrices, value, entity, stack, left, true);
        return Glow.tool(value, entity, stack);
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void rwvisual$done(LivingEntity entity, ItemStack stack, ModelTransformationMode mode, boolean left,
                               MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        Glow.end();
    }
}
