package dev.plasticstraw.inf_music.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.plasticstraw.inf_music.InfiniteMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.Music;

@Mixin(MusicManager.class)
public class DisableMusic {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Nullable
    private SoundInstance currentMusic;

    @Shadow
    private float currentGain;

    @Shadow
    private boolean fadePlaying(float volume) {
        throw new AssertionError();
    }

    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true)
    private void redirectTick(CallbackInfo ci) {
        ci.cancel();

        // Keep the vanilla current track in step so the "Now playing" toast and the
        // music volume fade still work.
        currentMusic = InfiniteMusic.TRACKER.getCurrentMusic();
        float volume = minecraft.getMusicVolume();
        if (currentMusic != null && currentGain != volume && !fadePlaying(volume)) {
            return;
        }

        InfiniteMusic.TRACKER.tick();
    }

    @Inject(method = "startPlaying(Lnet/minecraft/sounds/Music;)V", at = @At("HEAD"), cancellable = true)
    private void redirectPlay(Music musicSound, CallbackInfo ci) {
        ci.cancel();
        InfiniteMusic.TRACKER.play(musicSound);
    }

    @Inject(method = "stopPlaying(Lnet/minecraft/sounds/Music;)V", at = @At("HEAD"), cancellable = true)
    private void redirectStop(Music musicSound, CallbackInfo ci) {
        ci.cancel();
        InfiniteMusic.TRACKER.stop(musicSound);
    }

    @Inject(method = "stopPlaying()V", at = @At("HEAD"), cancellable = true)
    private void redirectStop(CallbackInfo ci) {
        ci.cancel();
        InfiniteMusic.TRACKER.stop();
    }

    @Inject(method = "isPlayingMusic(Lnet/minecraft/sounds/Music;)Z", at = @At("HEAD"), cancellable = true)
    private void redirectIsPlayingType(Music musicSound, CallbackInfoReturnable<Boolean> cir) {
        cir.cancel();
        cir.setReturnValue(InfiniteMusic.TRACKER.isPlayingType(musicSound));
    }

}
