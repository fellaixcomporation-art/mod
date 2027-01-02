package ru.rwvisual.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Hands;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    // float-аргументы по порядку: tickDelta, pitch, swingProgress, equipProgress
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float rwvisual$swing(float value, AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                 Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                 MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        return Hands.swing(value, player, hand, item);
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 3, argsOnly = true)
    private float rwvisual$equip(float value, AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                 Hand hand) {
        return Hands.equip(value, player, hand);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void rwvisual$start(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        matrices.push();
        Hands.move(player, hand, matrices);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void rwvisual$end(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                              float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                              VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        matrices.pop();
    }

    @Inject(method = "renderFirstPersonItem", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void rwvisual$item(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                               float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                               VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        Hands.item(matrices);
    }
}
