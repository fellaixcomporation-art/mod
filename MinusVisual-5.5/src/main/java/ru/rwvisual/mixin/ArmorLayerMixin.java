package ru.rwvisual.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import ru.rwvisual.Glow;

@Mixin(RenderLayer.class)
public class ArmorLayerMixin {
    @Inject(method = "getArmorCutoutNoCull", at = @At("RETURN"), require = 0)
    private static void rwvisual$remember(Identifier texture, CallbackInfoReturnable<RenderLayer> cir) {
        Glow.armorLayer(cir.getReturnValue(), texture);
    }
}
