package dev.plasticstraw.inf_music.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.plasticstraw.inf_music.InfiniteMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;

@Mixin(SoundManager.class)
public class ValidateSounds {

    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("HEAD"), cancellable = true)
    private void validateSounds(SoundInstance soundInstance, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (soundInstance.getSource() == SoundSource.MUSIC) {
            InfiniteMusic.musicInstanceList.add(soundInstance);
        } else if (soundInstance.getIdentifier().getPath().startsWith("music_disc.")) {
            InfiniteMusic.musicDiscInstanceList.add(soundInstance);

            if (InfiniteMusic.CONFIG.pauseForDiscMusic) {
                Minecraft.getInstance().getSoundManager().stop(InfiniteMusic.musicInstance);
            }
        }
    }

}
