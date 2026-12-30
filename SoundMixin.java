package ru.rwvisual.mixin;

import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Sounds;

/** Глушит ванильный звук удара, когда выбран свой. */
@Mixin(SoundSystem.class)
public class SoundMixin {
    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
    private void rwvisual$replaceHit(SoundInstance sound, CallbackInfo ci) {
        if (Sounds.replaces(sound.getId().getPath())) ci.cancel();
    }
}
