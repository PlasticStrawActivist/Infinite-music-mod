package dev.plasticstraw.inf_music.test;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import dev.plasticstraw.inf_music.InfiniteMusic;
import dev.plasticstraw.inf_music.config.InfiniteMusicConfig.MusicOptions;
import dev.plasticstraw.inf_music.mixin.MusicManagerAccessor;
import dev.plasticstraw.inf_music.screen.InfiniteMusicOptions;
import dev.plasticstraw.inf_music.screen.MusicDelayOptions;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * Sets the menu music delay to zero and checks that the title screen music starts at once,
 * stops for a music disc and when disabled, and that a track which fails to start is dropped.
 * Then checks that the config screens open, that the gameplay delays reach the biome music in
 * a world, and that decoded creative, underwater and End music each get their own settings.
 */
public class InfiniteMusicClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		MixinEnvironment.getCurrentEnvironment().audit();
		ok("every mixin applies");

		context.runOnClient(mc -> {
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
			mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(1.0);
		});

		MusicOptions menu = InfiniteMusic.CONFIG.mainMenuMusic;
		context.runOnClient(mc -> {
			menu.enabled = true;
			menu.delay = 4;
			menu.randomness = 1;
			InfiniteMusic.updateMusicDelays();
		});
		check(Musics.MENU.minDelay() == 60 && Musics.MENU.maxDelay() == 100,
			"menu music delay follows the config (" + Musics.MENU.minDelay() + " to " + Musics.MENU.maxDelay() + " ticks)");

		context.runOnClient(mc -> {
			menu.delay = 0;
			menu.randomness = 0;
			InfiniteMusic.updateMusicDelays();
		});
		context.waitFor(mc -> mc.getMusicManager().isPlayingMusic(Musics.MENU), 40);
		ok("title screen music starts within 2 seconds with a zero delay");
		check(context.computeOnClient(mc -> mc.getMusicManager().getCurrentMusicTranslationKey() != null),
			"the vanilla music manager knows the current track, so the now playing toast can name it");
		check(context.computeOnClient(mc -> ((MusicManagerAccessor) mc.getMusicManager()).inf_music$isToastShown()),
			"the vanilla music manager records that the toast was shown");
		context.takeScreenshot("infinite-music-title-playing");

		SoundInstance disc = SimpleSoundInstance.forJukeboxSong(SoundEvents.MUSIC_DISC_CAT.value(), Vec3.ZERO);
		context.runOnClient(mc -> mc.getSoundManager().play(disc));
		context.waitTicks(5);
		check(context.computeOnClient(mc -> !mc.getSoundManager().isActive(InfiniteMusic.musicInstance)),
			"menu music stops while a music disc plays");
		context.waitTicks(40);
		check(context.computeOnClient(mc -> !mc.getMusicManager().isPlayingMusic(Musics.MENU)),
			"menu music stays paused while the disc keeps playing");
		context.runOnClient(mc -> mc.getSoundManager().stop(disc));
		context.waitFor(mc -> mc.getMusicManager().isPlayingMusic(Musics.MENU), 60);
		ok("menu music resumes after the disc stops");

		context.runOnClient(mc -> {
			menu.enabled = false;
			InfiniteMusic.updateMusicDelays();
		});
		context.waitFor(mc -> !mc.getMusicManager().isPlayingMusic(Musics.MENU), 40);
		context.waitTicks(40);
		check(context.computeOnClient(mc -> !mc.getMusicManager().isPlayingMusic(Musics.MENU)
				&& !mc.getSoundManager().isActive(InfiniteMusic.musicInstance)),
			"disabled menu music stops and stays off");

		// A track whose sound event is unknown does not start. Vanilla reads the current
		// track's sound for the toast and throws if it never resolved.
		Music missing = new Music(Holder.direct(SoundEvent.createVariableRangeEvent(
			Identifier.fromNamespaceAndPath("inf_music_test", "missing"))), 0, 0, true);
		check(context.computeOnClient(mc -> {
			InfiniteMusic.TRACKER.play(missing);
			return InfiniteMusic.TRACKER.getCurrentMusic() == null;
		}), "a track that does not start is not kept as the current track");
		context.waitTicks(2);
		check(context.computeOnClient(mc -> mc.getMusicManager().getCurrentMusicTranslationKey() == null),
			"the now playing toast has no track to name after a failed start");

		context.runOnClient(mc -> mc.gui.setScreen(new InfiniteMusicOptions(null)));
		context.waitTicks(2);
		context.takeScreenshot("infinite-music-options");
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof InfiniteMusicOptions), "the options screen opens");
		context.runOnClient(mc -> mc.gui.setScreen(new MusicDelayOptions(mc.gui.screen(), "inf_music.config.delay.gameplay", InfiniteMusic.CONFIG.gameplayMusic)));
		context.waitTicks(2);
		context.takeScreenshot("infinite-music-delay-options");
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof MusicDelayOptions), "the delay screen opens");
		context.runOnClient(mc -> mc.gui.setScreen(null));

		MusicOptions gameplay = InfiniteMusic.CONFIG.gameplayMusic;
		context.runOnClient(mc -> {
			menu.enabled = true;
			gameplay.enabled = true;
			gameplay.delay = 30;
			gameplay.randomness = 10;
		});
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode survival @a");
			context.waitTicks(10);
			Music music = context.computeOnClient(mc -> mc.getSituationalMusic());
			check(music != null && music != Musics.MENU, "the world has gameplay music");
			check(music.minDelay() == 400 && music.maxDelay() == 800,
				"gameplay music delay follows the config (" + music.minDelay() + " to " + music.maxDelay() + " ticks)");
			context.takeScreenshot("infinite-music-world");

			// Dimensions and biomes decode their music, so these are new records rather
			// than the Musics constants. Each category needs its own settings.
			Music[] decoded = context.computeOnClient(mc -> {
				RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, mc.level.registryAccess());
				Music[] tracks = new Music[5];
				Music[] sources = {Musics.CREATIVE, Musics.UNDER_WATER, Musics.END, Musics.GAME, Musics.END_BOSS};
				for (int i = 0; i < sources.length; i++) {
					JsonElement json = Music.CODEC.encodeStart(ops, sources[i]).getOrThrow();
					tracks[i] = Music.CODEC.parse(ops, json).getOrThrow();
				}
				setDelay(InfiniteMusic.CONFIG.creativeMusic, 5, 1);
				setDelay(InfiniteMusic.CONFIG.underwaterMusic, 7, 2);
				setDelay(InfiniteMusic.CONFIG.endMusic, 9, 3);
				InfiniteMusic.updateMusicDelays();
				return tracks;
			});
			check(decoded[0] != Musics.CREATIVE, "decoding builds a new music record");
			checkDelay(decoded[0], 80, 120, "decoded creative music");
			checkDelay(decoded[1], 100, 180, "decoded underwater music");
			checkDelay(decoded[2], 120, 240, "decoded End music");
			checkDelay(decoded[3], 400, 800, "decoded overworld music");
			check(decoded[4].minDelay() == 0 && decoded[4].maxDelay() == 0,
				"decoded dragon fight music does not take the overworld settings");

			sp.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			Music creative = context.computeOnClient(mc -> mc.getSituationalMusic());
			check(creative != null && creative.sound().is(SoundEvents.MUSIC_CREATIVE.unwrapKey().orElseThrow()),
				"creative mode in the test world selects creative music");
			checkDelay(creative, 80, 120, "creative music in the world");
		}
	}

	private static void setDelay(MusicOptions options, int delay, int randomness) {
		options.enabled = true;
		options.delay = delay;
		options.randomness = randomness;
	}

	private static void checkDelay(Music music, int min, int max, String name) {
		check(music.minDelay() == min && music.maxDelay() == max,
			name + " follows its own config (" + music.minDelay() + " to " + music.maxDelay() + " ticks)");
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			System.out.println("[InfiniteMusicTest] FAIL: " + message);
			throw new AssertionError(message);
		}
		ok(message);
	}

	private static void ok(String message) {
		System.out.println("[InfiniteMusicTest] ok: " + message);
	}
}
