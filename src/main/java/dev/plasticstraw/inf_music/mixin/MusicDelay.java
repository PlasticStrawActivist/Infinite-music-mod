package dev.plasticstraw.inf_music.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.plasticstraw.inf_music.InfiniteMusic;
import dev.plasticstraw.inf_music.util.MusicSoundInterface;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;

@Mixin(Music.class)
public class MusicDelay implements MusicSoundInterface {

    private int customMinDelay;
    private int customMaxDelay;

    private boolean enabled = true;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void addGameplayMusic(Holder<SoundEvent> sound, int minDelay, int maxDelay,
            boolean replaceCurrentMusic, CallbackInfo ci) {
        InfiniteMusic.addGameplayMusic((Music) (Object) this);
    }

    @Inject(method = "minDelay()I", at = @At("HEAD"), cancellable = true)
    private void getMinDelay(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(this.customMinDelay);
    }

    @Inject(method = "maxDelay()I", at = @At("HEAD"), cancellable = true)
    private void getMaxDelay(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(this.customMaxDelay);
    }

    @Override
    public void updateMusicDelays(int minDelay, int maxDelay, boolean enabled) {
        this.customMinDelay = minDelay;
        this.customMaxDelay = maxDelay;
        this.enabled = enabled;
    }

    @Override
    public boolean enabled() {
        return this.enabled;
    }

}
