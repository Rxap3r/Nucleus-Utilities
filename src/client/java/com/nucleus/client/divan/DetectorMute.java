package com.nucleus.client.divan;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;

import com.nucleus.NucleusMod;
import com.nucleus.client.hollows.HollowsDetector;

/**
 * "Mute metal detector": silences the harp/note-block ding while the
 * detector is held in the Mines of Divan. Called from the sound engine on
 * the client thread; only world (non-relative) sounds are touched, so the
 * mod's own UI sounds always play.
 */
public final class DetectorMute {
	private DetectorMute() {
	}

	public static boolean shouldMute(SoundInstance sound) {
		if (!NucleusMod.CONFIG.divanMuteDetector || sound == null || sound.isRelative()) {
			return false;
		}
		String name = String.valueOf(sound.getIdentifier());
		if (!(name.contains("harp") || name.contains("note_block"))) {
			return false;
		}
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null || !client.isSameThread()) {
			return false;
		}
		return HollowsDetector.inMinesOfDivan(client) && DivanDetectorSolver.isHoldingDetector(client);
	}
}
