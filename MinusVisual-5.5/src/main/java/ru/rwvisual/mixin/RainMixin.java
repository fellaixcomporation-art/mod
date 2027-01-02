package ru.rwvisual.mixin;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rwvisual.Module;

@Mixin(World.class)
public class RainMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void rwvisual$noRain(float delta, CallbackInfoReturnable<Float> cir) {
        if (Module.NO_RAIN.enabled && (Object) this instanceof ClientWorld) cir.setReturnValue(0f);
    }
}
