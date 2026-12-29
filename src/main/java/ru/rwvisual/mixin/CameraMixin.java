package ru.rwvisual.mixin;

import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import ru.rwvisual.FreeLook;

@Mixin(Camera.class)
public class CameraMixin {
    @ModifyArgs(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V", ordinal = 0))
    private void rwvisual$freeLook(Args args) {
        if (FreeLook.active) {
            args.set(0, FreeLook.yaw);
            args.set(1, FreeLook.pitch);
        }
    }
}
