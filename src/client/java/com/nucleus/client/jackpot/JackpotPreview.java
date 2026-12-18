package com.nucleus.client.jackpot;

import com.nucleus.NucleusLog;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.nucleus.NucleusMod;
import static com.nucleus.client.jackpot.JackpotSounds.*;
import static com.nucleus.client.jackpot.JackpotWheel.*;
import static com.nucleus.client.jackpot.JackpotItems.*;
import static com.nucleus.client.jackpot.JackpotView.*;
import static com.nucleus.client.jackpot.JackpotAnimation.*;
import static com.nucleus.client.jackpot.JackpotGeometry.*;

/**
 * Preview and test spins from the settings screen and commands: pick a
 * drop by id, cycle through the preview list, or roll a random test
 * spin. Starts the wheel through {@link JackpotAnimation}.
 */
public final class JackpotPreview {
	private JackpotPreview() {
	}

	/** Test button: a real gamble — slice-weighted spin, wheel reveals it. */
	public static DropType startTest() {
		synchronized (JackpotAnimation.class) {
			// Weighted by the slices' real widths, so it always matches the wheel.
			double total = 0;
			for (Slice s : SLICES) {
				total += s.end() - s.start();
			}
			double r = Math.random() * total;
			DropType t = SLICES[SLICES.length - 1].type();
			for (Slice s : SLICES) {
				r -= s.end() - s.start();
				if (r <= 0) {
					t = s.type();
					break;
				}
			}
			if (t == DropType.FLAWLESS_GEMSTONE) {
				String gem = randomFlawlessGem();
				setFlawless("Flawless " + Character.toUpperCase(gem.charAt(0)) + gem.substring(1), gem);
			}
			start(t, true);
			return t;
		}
	}

	/** Preview-drop picker ids for the config screen (first = random). */
	public static final String[] PREVIEW_OPTIONS = {
		"random", "alloy", "claw", "jade", "jaderald", "fragment", "mixture", "flawless", "pearl"
	};

	public static String previewLabel(String id) {
		if (id == null) {
			return "Random";
		}
		return switch (id.trim().toLowerCase()) {
			case "alloy" -> "Divan's Alloy";
			case "claw" -> "Quick Claw";
			case "jade" -> "Jade Dye";
			case "jaderald" -> "Jaderald";
			case "fragment" -> "Divan Fragment";
			case "mixture" -> "Gemstone Mixture";
			case "flawless" -> "Flawless Gemstone";
			case "pearl" -> "Precious Pearl";
			default -> "Random";
		};
	}

	/** Next picker id after the given one (wraps around). */
	public static String nextPreview(String id) {
		for (int i = 0; i < PREVIEW_OPTIONS.length; i++) {
			if (PREVIEW_OPTIONS[i].equals(id)) {
				return PREVIEW_OPTIONS[(i + 1) % PREVIEW_OPTIONS.length];
			}
		}
		return PREVIEW_OPTIONS[0];
	}

	/** Test button entry: fixed drop for a chosen id, gamble for random. */
	public static DropType startPreview(String id) {
		synchronized (JackpotAnimation.class) {
			if (id == null) {
				return startTest();
			}
			if (id.trim().equalsIgnoreCase("flawless")) {
				// Preview rolls a random gem every time; real runs name the
				// gem parsed from the loot line instead (see detector).
				String gem = randomFlawlessGem();
				setFlawless("Flawless " + Character.toUpperCase(gem.charAt(0)) + gem.substring(1), gem);
				start(DropType.FLAWLESS_GEMSTONE, true);
				return DropType.FLAWLESS_GEMSTONE;
			}
			DropType t = switch (id.trim().toLowerCase()) {
				case "alloy" -> DropType.DIVANS_ALLOY;
				case "claw" -> DropType.QUICK_CLAW;
				case "jade" -> DropType.JADE_DYE;
				case "jaderald" -> DropType.JADERALD;
				case "fragment" -> DropType.DIVAN_FRAGMENT;
				case "mixture" -> DropType.GEMSTONE_MIXTURE;
				case "pearl" -> DropType.PRECIOUS_PEARL;
				default -> null;
			};
			if (t == null) {
				return startTest();
			}
			start(t, true);
			return t;
		}
	}

	static final String[] FLAWLESS_GEMS = {
		"ruby", "sapphire", "jade", "amber", "amethyst", "topaz", "jasper"
	};

	/** Random gem id for flawless previews. */
	public static String randomFlawlessGem() {
		return FLAWLESS_GEMS[(int) (Math.random() * FLAWLESS_GEMS.length)];
	}
}
