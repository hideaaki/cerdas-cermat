package com.example.cerdascermat.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Semua suara pakai suara bawaan Minecraft (tanpa file audio tambahan). */
public final class Sfx {
	private Sfx() {}

	// Dua overload supaya aman baik field SoundEvents bertipe SoundEvent maupun Holder<SoundEvent>.
	private static void play(SoundEvent e, float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, pitch, volume));
	}

	private static void play(Holder<SoundEvent> e, float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, pitch, volume));
	}

	/** Detak tiap detik; makin cepat dan tinggi di 3 detik terakhir. */
	public static void tick(int secondsLeft) {
		if (secondsLeft > 3) {
			play(SoundEvents.NOTE_BLOCK_HAT, 1.0f, 0.7f);
		} else {
			float up = (3 - secondsLeft) * 0.25f;
			play(SoundEvents.NOTE_BLOCK_BASEDRUM, 0.7f + up, 1.0f);
			play(SoundEvents.NOTE_BLOCK_HAT, 1.4f + up, 1.0f);
		}
	}

	public static void timeUp() {
		play(SoundEvents.BELL_BLOCK, 0.7f, 1.0f);
	}

	public static void correct() {
		play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
		play(SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f, 0.9f);
		play(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.1f, 0.9f);
	}

	public static void wrong() {
		play(SoundEvents.VILLAGER_NO, 1.0f, 1.0f);
	}

	public static void throwTomato() {
		play(SoundEvents.EGG_THROW, 0.9f, 0.8f);
	}

	public static void splat() {
		play(SoundEvents.SLIME_BLOCK_BREAK, 0.8f, 1.0f);
	}
}
