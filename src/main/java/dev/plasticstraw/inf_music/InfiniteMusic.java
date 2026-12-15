package dev.plasticstraw.inf_music;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import dev.plasticstraw.inf_music.config.InfiniteMusicConfig;
import dev.plasticstraw.inf_music.config.InfiniteMusicConfig.MusicOptions;
import dev.plasticstraw.inf_music.mixin.MusicManagerAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

public class InfiniteMusic implements ClientModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("inf-music");
    public static final InfiniteMusicConfig CONFIG = InfiniteMusicConfig.load();
    public static final Tracker TRACKER = new Tracker();

    private static final List<Music> gameplayMusic = new ArrayList<Music>();
    public static final List<SoundInstance> musicDiscInstanceList = new ArrayList<SoundInstance>();
    public static final List<SoundInstance> musicInstanceList = new ArrayList<SoundInstance>();
    public static Minecraft client = Minecraft.getInstance();
    public static SoundInstance musicInstance;

    @Override
    public void onInitializeClient() {
        client = Minecraft.getInstance();
        updateMusicDelay(Musics.MENU, CONFIG.mainMenuMusic);
    }

    public static void addGameplayMusic(Music musicSound) {
        gameplayMusic.add(musicSound);
    }

    public static void updateMusicDelays() {
        // Dimensions and biomes decode their music with Music.CODEC, which builds new
        // records, so the tracks are matched by sound id rather than by instance.
        for (Music musicSound : gameplayMusic) {
            MusicOptions options = getMusicOptions(musicSound);
            if (options != null) {
                updateMusicDelay(musicSound, options);
            }
        }

        TRACKER.shouldDoFullTick();
    }

    @Nullable
    private static MusicOptions getMusicOptions(Music musicSound) {
        if (!musicSound.sound().isBound()) {
            return null;
        }

        Identifier sound = musicSound.sound().value().location();
        if (isSound(sound, Musics.MENU)) {
            return CONFIG.mainMenuMusic;
        } else if (isSound(sound, Musics.CREATIVE)) {
            return CONFIG.creativeMusic;
        } else if (isSound(sound, Musics.UNDER_WATER)) {
            return CONFIG.underwaterMusic;
        } else if (isSound(sound, Musics.END)) {
            return CONFIG.endMusic;
        } else if (isSound(sound, Musics.END_BOSS) || isSound(sound, Musics.CREDITS)) {
            return null;
        }

        return CONFIG.gameplayMusic;
    }

    private static boolean isSound(Identifier sound, Music musicSound) {
        return musicSound.sound().value().location().equals(sound);
    }

    public static boolean isMusicDiscMusicPlaying() {
        for (SoundInstance soundInstance : new ArrayList<SoundInstance>(musicDiscInstanceList)) {
            if (Minecraft.getInstance().getSoundManager().isActive(soundInstance)) {
                return true;
            }

            musicDiscInstanceList.remove(soundInstance);
        }

        if (musicDiscInstanceList.size() == 0) {
            return false;
        }

        return true;
    }

    private static void updateMusicDelay(Music musicSound, MusicOptions config) {
        musicSound.updateMusicDelays(config.getMinTicks(), config.getMaxTicks(), config.enabled);
    }

    public static class Tracker {

        @Nullable
        private SoundInstance currentMusicPlaying;
        private final RandomSource random = RandomSource.create();
        private float randomFloat = random.nextFloat();
        private int timeSinceLastSong = -1;
        private boolean hasJoinedWorld = true;
        private boolean readyToPlay = false;
        private Music musicSound;
        @Nullable
        private TickCondition evaluatedTickCondition;

        public void tick() {
            musicSound = client.getSituationalMusic();

            if (evaluatedTickCondition == null || evaluatedTickCondition.musicSoundType != musicSound) {
                evaluatedTickCondition = fullTick();
            }

            if (evaluatedTickCondition.tick()) {
                evaluatedTickCondition = null;
            }
        }

        public TickCondition fullTick() {
            Music musicSound = client.getSituationalMusic();

            if (musicSound == null || fixForMcBug()) {
                return new TickCondition(null);
            }

            if (!musicSound.enabled()) { // is music disabled?
                stop(musicSound);
                return new TickCondition(musicSound);
            }

            if (musicSound.replaceCurrentMusic() && !isPlayingType(musicSound)) {
                // should music start immediately and is not playing self?
                // the skip next condition
            }

            else if (currentMusicPlaying != null) { // is waiting for music to finish?
                return new TickCondition(musicSound) {

                    public boolean tick() {
                        if (isPlayingMusic()) {
                            return false;
                        }

                        setCurrentMusic(null);
                        return true;
                    }

                };
            }

            if (hasJoinedWorld && !musicSound.equals(Musics.MENU)) {
                hasJoinedWorld = false;

                if (CONFIG.playMusicImmediately) {
                    readyToPlay = true;
                }
            }

            if (musicSound.minDelay() == 0 && musicSound.maxDelay() == 0) {
                readyToPlay = true;
            }

            if (readyToPlay) {
                return new TickCondition(musicSound) {
                    public boolean tick() {
                        if (isDiscMusicBlocking()) {
                            return false;
                        }

                        stop();
                        play(musicSound);
                        return true;
                    }
                };
            }

            return new TickCondition(musicSound) {

                private final int musicDelay;

                {
                    musicDelay = Math.round(randomFloat * (musicSound.maxDelay() - musicSound.minDelay()))
                            + musicSound.minDelay();
                }

                public boolean tick() {
                    timeSinceLastSong++;

                    if (timeSinceLastSong < musicDelay) {
                        return false;
                    }

                    if (isDiscMusicBlocking()) {
                        readyToPlay = true;
                    } else {
                        stop();
                        play(musicSound);
                    }

                    return true;
                }

            };
        }

        private class TickCondition {

            @Nullable
            public final Music musicSoundType;

            TickCondition(@Nullable Music musicSoundType) {
                this.musicSoundType = musicSoundType;
            }

            public boolean tick() {
                return false;
            }

        }

        public void play(Music type) {
            if (isDiscMusicBlocking()) {
                return;
            }

            readyToPlay = false;
            timeSinceLastSong = -1;
            randomFloat = random.nextFloat();

            for (SoundInstance soundInstance : new ArrayList<SoundInstance>(musicInstanceList)) {
                if (!Minecraft.getInstance().getSoundManager().isActive(soundInstance)) {
                    musicInstanceList.remove(soundInstance);
                }
            }

            if (musicInstanceList.size() != 0) {
                return;
            }

            SoundInstance nextMusic = SimpleSoundInstance.forMusic(type.sound().value());
            InfiniteMusic.musicInstance = nextMusic;

            // Same outcomes as MusicManager.startPlaying. A track that did not start is
            // dropped, because vanilla reads its sound for the "Now playing" toast.
            switch (client.getSoundManager().play(nextMusic)) {
                case STARTED -> {
                    client.gui.toastManager().showNowPlayingToast();
                    setToastShown(true);
                    setCurrentMusic(nextMusic);
                }
                case STARTED_SILENTLY -> {
                    setToastShown(false);
                    setCurrentMusic(nextMusic);
                }
                case NOT_STARTED -> {
                    client.gui.toastManager().hideNowPlayingToast();
                    InfiniteMusic.musicInstance = null;
                    setCurrentMusic(null);
                }
            }
        }

        // Keeps MusicManager's own fields in step, since the toast and the volume fade
        // read them.
        private void setCurrentMusic(@Nullable SoundInstance music) {
            currentMusicPlaying = music;
            if (client.getMusicManager() != null) {
                ((MusicManagerAccessor) client.getMusicManager()).inf_music$setCurrentMusic(music);
            }
        }

        private void setToastShown(boolean toastShown) {
            if (client.getMusicManager() != null) {
                ((MusicManagerAccessor) client.getMusicManager()).inf_music$setToastShown(toastShown);
            }
        }

        public void stop(Music type) {
            if (this.isPlayingType(type)) {
                this.stop();
            }
        }

        public void stop() {
            if (currentMusicPlaying == null) {
                return;
            }
            client.getSoundManager().stop(currentMusicPlaying);
            client.gui.toastManager().hideNowPlayingToast();
            setCurrentMusic(null);
        }

        public boolean isPlayingType(Music musicSound) {
            if (currentMusicPlaying == null) {
                return false;
            }

            return musicSound.sound().value().location().equals(currentMusicPlaying.getIdentifier());
        }

        @Nullable
        public SoundInstance getCurrentMusic() {
            return currentMusicPlaying;
        }

        public boolean isPlayingMusic() {
            return client.getSoundManager().isActive(currentMusicPlaying);
        }

        public void hasJoinedWorld() {
            hasJoinedWorld = true;
        }

        public void shouldDoFullTick() {
            evaluatedTickCondition = null;
        }

        private boolean isDiscMusicBlocking() {
            return CONFIG.pauseForDiscMusic && isMusicDiscMusicPlaying();
        }

        // Fix for World.getBiome() returning "minecraft:plains" when still in the
        // loading screen. At the moment this functions just checks to see if the player
        // is not in the overworld and in a plains biome. Should probably come up with a
        // better solution.
        private boolean fixForMcBug() {
            if (client.player != null) {
                return client.player.level().dimension() != Level.OVERWORLD
                        && client.player.level().getBiome(client.player.blockPosition())
                                .getRegisteredName().equals("minecraft:plains");
            }

            return false;
        }

    }

}
