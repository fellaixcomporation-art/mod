package ru.rwvisual.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Emotes;
import ru.rwvisual.EntityLink;

@Mixin(BipedEntityModel.class)
public class EmotePoseMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    // после игровой анимации, поэтому поза заменяет её; броня идёт тем же путём
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V",
            at = @At("TAIL"), require = 0)
    private void rwvisual$emote(BipedEntityRenderState state, CallbackInfo ci) {
        if (((EntityLink) state).rwvisual$entity() != MinecraftClient.getInstance().player) return;
        if (MinecraftClient.getInstance().player == null) return;
        Emotes.pose(head, body, rightArm, leftArm, rightLeg, leftLeg);
    }
}
