package com.nucleus.client.achievements;

import com.nucleus.NucleusLog;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import static com.nucleus.client.achievements.AchievementScanner.*;
import static com.nucleus.client.achievements.Achievements.*;
import static com.nucleus.client.achievements.AchievementList.*;

/**
 * How achievements look in text: gradient titles with tier colours, glitch
 * edges for the hardest tiers, locked titles and hover tooltips.
 */
public final class AchievementText {
	private AchievementText() {
	}

	/**
	 * Display name: gradient across every tier; Very Hard and Impossible
	 * additionally get one scrambling glitch glyph at each end, in the tier
	 * color. Same component in tab, chat and the screen alert.
	 */
	public static Component titleComponent(Entry e) {
		return titleComponent(e, true);
	}

	/** Variant without the [Tier] suffix (achievements tab relies on color). */
	public static Component titleComponent(Entry e, boolean withTier) {
		String title = withTier ? e.name() + " [" + TIER_NAMES[e.tier()] + "]" : e.name();
		int from = TIER_COLORS[e.tier()] & 0xFFFFFF;
		Component body = gradient(title, from, TIER_GRADIENT_TO[e.tier()] & 0xFFFFFF);
		if (e.tier() == VERY_HARD || e.tier() == IMPOSSIBLE) {
			net.minecraft.network.chat.MutableComponent out = Component.empty();
			out.append(glitchEdge(from));
			out.append(Component.literal(" "));
			out.append(body);
			out.append(Component.literal(" "));
			out.append(glitchEdge(from));
			return out;
		}
		return body;
	}

	/** RGB per character of the card name: the tier gradient, darkened while locked. */
	public static int[] nameColors(Entry e, boolean done) {
		int from;
		int to;
		if (done) {
			from = TIER_COLORS[e.tier()] & 0xFFFFFF;
			to = TIER_GRADIENT_TO[e.tier()] & 0xFFFFFF;
		} else if (e.tier() == IMPOSSIBLE) {
			from = 0x707070;
			to = 0x3A3A3A;
		} else {
			from = darken(TIER_COLORS[e.tier()] & 0xFFFFFF);
			to = darken(TIER_GRADIENT_TO[e.tier()] & 0xFFFFFF);
		}
		int n = e.name().length();
		int[] out = new int[n];
		for (int i = 0; i < n; i++) {
			float t = n <= 1 ? 0f : (float) i / (float) (n - 1);
			int r = Math.round(((from >> 16) & 0xFF) * (1f - t) + ((to >> 16) & 0xFF) * t);
			int g = Math.round(((from >> 8) & 0xFF) * (1f - t) + ((to >> 8) & 0xFF) * t);
			int b = Math.round((from & 0xFF) * (1f - t) + (to & 0xFF) * t);
			out[i] = (r << 16) | (g << 8) | b;
		}
		return out;
	}

	/** Unlocked Very Hard / Impossible names get a scrambling glyph on each side. */
	public static boolean hasGlitchEdges(Entry e) {
		return e.tier() == VERY_HARD || e.tier() == IMPOSSIBLE;
	}

	/** Per-character RGB lerp across the whole string. */
	static net.minecraft.network.chat.MutableComponent gradient(String text, int from, int to) {
		net.minecraft.network.chat.MutableComponent out = Component.empty();
		int n = text.length();
		for (int i = 0; i < n; i++) {
			float t = n <= 1 ? 0f : (float) i / (float) (n - 1);
			int r = Math.round(((from >> 16) & 0xFF) * (1f - t) + ((to >> 16) & 0xFF) * t);
			int g = Math.round(((from >> 8) & 0xFF) * (1f - t) + ((to >> 8) & 0xFF) * t);
			int b = Math.round((from & 0xFF) * (1f - t) + (to & 0xFF) * t);
			int c = (r << 16) | (g << 8) | b;
			out.append(Component.literal(String.valueOf(text.charAt(i))).withColor(c));
		}
		return out;
	}

	/** One scrambling glyph in the tier color (vanilla obfuscated text). */
	static Component glitchEdge(int rgb) {
		return Component.literal("§k#").withColor(rgb);
	}

	/** Locked-row gradient: tier hues darkened so they still read as locked. */
	public static Component lockedTitleComponent(Entry e) {
		if (e.tier() == IMPOSSIBLE) {
			return gradient(e.name(), 0x707070, 0x3A3A3A);
		}
		return gradient(e.name(),
			darken(TIER_COLORS[e.tier()] & 0xFFFFFF),
			darken(TIER_GRADIENT_TO[e.tier()] & 0xFFFFFF));
	}

	static int darken(int rgb) {
		int r = (int) (((rgb >> 16) & 0xFF) * 0.45);
		int g = (int) (((rgb >> 8) & 0xFF) * 0.45);
		int b = (int) ((rgb & 0xFF) * 0.45);
		return (r << 16) | (g << 8) | b;
	}

	/** Wraps a name component with a "how you got it" hover tooltip. */
	public static Component hoverable(Component name, String how) {
		if (how == null || how.isEmpty()) {
			return name;
		}
		try {
			return name.copy().withStyle(style -> style.withHoverEvent(
				new net.minecraft.network.chat.HoverEvent.ShowText(
					Component.literal("§7" + how))));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return name;
		}
	}
}
