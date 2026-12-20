package com.nucleus.client.divan;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;

import com.nucleus.NucleusMod;
import com.nucleus.client.hollows.HollowsDetector;

/**
 * "Mute metal detector": silences the harp/note-block ding while the
 * detector is held in the Mines of Divan, and for 2 seconds after. Called from the sound engine on
 * the client thread; only world (non-relative) sounds are touched, so the
 * mod's own UI sounds always play.
 */
public final class DetectorMute {
	private DetectorMute() {
	}

	/**
	 * The server's dings lag behind the client: right after you switch
	 * away from the detector, open a chest or warp, a ding from a moment
	 * ago still arrives. So the mute holds this long after the detector was
	 * last in your hand in the Mines.
	 */
	static final long GRACE_MS = 2_000L;
	private static volatile long lastHeldAt = 0L;

	/** Called every client tick: remembers when the detector was last held in the Mines. */
	public static void tick(Minecraft client) {
		if (client != null && client.player != null && NucleusMod.CONFIG.divanMuteDetector
			&& HollowsDetector.inMinesOfDivan(client) && DivanDetectorSolver.isHoldingDetector(client)) {
			lastHeldAt = System.currentTimeMillis();
		}
	}

	/** Set while the mod plays its own sound (the chest found pling), so it's never muted. */
	public static boolean ownSound = false;

	public static boolean shouldMute(SoundInstance sound) {
		if (ownSound || !NucleusMod.CONFIG.divanMuteDetector || sound == null || sound.isRelative()) {
			return false;
		}
		String name = String.valueOf(sound.getIdentifier());
		if (!(name.contains("harp") || name.contains("note_block"))) {
			return false;
		}
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null) {
			return false;
		}
		if (client.isSameThread() && HollowsDetector.inMinesOfDivan(client) && DivanDetectorSolver.isHoldingDetector(client)) {
			lastHeldAt = System.currentTimeMillis();
			return true;
		}
		return isRecent(lastHeldAt, System.currentTimeMillis());
	}

	/** True within {@link #GRACE_MS} after {@code heldAt} (0 = never held). */
	static boolean isRecent(long heldAt, long now) {
		return heldAt > 0L && now - heldAt >= 0L && now - heldAt <= GRACE_MS;
	}
}
