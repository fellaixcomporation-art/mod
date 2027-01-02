package ru.rwvisual.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Unique;
import ru.rwvisual.EntityLink;

@Mixin(LivingEntityRenderState.class)
public class LivingStateMixin implements EntityLink {
    @Unique
    private LivingEntity rwvisual$owner;

    @Override
    public LivingEntity rwvisual$entity() {
        return rwvisual$owner;
    }

    @Override
    public void rwvisual$entity(LivingEntity entity) {
        rwvisual$owner = entity;
    }
}
