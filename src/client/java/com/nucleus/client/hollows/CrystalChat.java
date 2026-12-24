package com.nucleus.client.hollows;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import com.nucleus.client.ChatLines;

/**
 * "Hide crystal messages in chat": which of Hypixel's lines that hides.
 * <ul>
 * <li>the "CRYSTAL FOUND (x/5)" block, from its dark purple border line to
 * the closing one (the loot bundle's border is dark aqua and always stays)</li>
 * <li>"You placed the X Crystal!" and "Keep exploring the Crystal Hollows
 * to find the rest!"</li>
 * <li>what a crystal spot answers when that crystal is missing or already
 * placed</li>
 * </ul>
 * Player and NPC chat never counts. The caller lets the mod read the line first.
 */
public final class CrystalChat {
	private static final Pattern FOUND = Pattern.compile("crystal found\\s*!?\\s*\\(\\s*[1-5]\\s*/\\s*5\\s*\\)");
	private static final Pattern PLACED = Pattern.compile("^\\W*you placed the \\w+ crystal!?$");
	private static final Pattern NOT_YET = Pattern.compile(
		"^\\W*you (haven't|have not|don't have|do not have|need|must|already|have already|'?ve already)\\b.*\\bcrystals?\\b.*");
	/** The block's lines arrive together; one that never closes must not eat later chat. */
	private static final long BLOCK_MS = 1000L;

	private static long blockSince = 0L;
	private static boolean blockNamed = false;

	private CrystalChat() {
	}

	/** Should this server line be hidden? Call once per line, in order. */
	public static synchronized boolean hides(String stripped, boolean purpleBorder, long now) {
		String s = stripped == null ? "" : stripped.trim().toLowerCase(Locale.ROOT);
		if (ChatLines.isPlayerChat(s) || ChatLines.isNpc(s)) {
			return false;
		}
		boolean open = blockSince > 0L && now - blockSince < BLOCK_MS;
		if (purpleBorder) {
			blockSince = open ? 0L : now;
			blockNamed = false;
			return true;
		}
		if (FOUND.matcher(s).find()) {
			blockNamed = open;
			return true;
		}
		if (open && (s.isEmpty() || blockNamed) && !s.contains("▬")) {
			return true;
		}
		return PLACED.matcher(s).matches() || NOT_YET.matcher(s).matches()
			|| s.startsWith("keep exploring the crystal hollows");
	}

	/** A line of only "▬" in dark purple: the edge of the "CRYSTAL FOUND" block. */
	public static boolean isPurpleBorder(Component message) {
		String text = HollowsDetector.stripFormatting(message.getString()).trim();
		if (text.length() < 10 || !text.chars().allMatch(c -> c == '▬')) {
			return false;
		}
		// The colour is either a style or an old "§5" code inside the text.
		return message.visit((Style style, String part) -> {
			int bar = part.indexOf('▬');
			if (bar < 0) {
				return Optional.<Boolean>empty();
			}
			String codes = part.substring(0, bar).toLowerCase(Locale.ROOT);
			if (codes.contains("§")) {
				return Optional.of(codes.contains("§5"));
			}
			return Optional.of(TextColor.fromLegacyFormat(ChatFormatting.DARK_PURPLE).equals(style.getColor()));
		}, Style.EMPTY).orElse(false) || message.getString().contains("§5§l▬");
	}
}
