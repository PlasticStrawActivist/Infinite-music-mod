package dev.plasticstraw.inf_music.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;

@Mixin(MusicManager.class)
public interface MusicManagerAccessor {

    @Accessor("currentMusic")
    void inf_music$setCurrentMusic(@Nullable SoundInstance music);

    @Accessor("toastShown")
    boolean inf_music$isToastShown();

    @Accessor("toastShown")
    void inf_music$setToastShown(boolean toastShown);

}
