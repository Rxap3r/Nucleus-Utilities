package com.nucleus.client;

import java.util.regex.Pattern;

/**
 * Guards against player-chat false triggers.
 *
 * <p>On Hypixel, other players' chat arrives as GAME messages, so a player
 * typing "recall potion" or "I got a quick claw!" would otherwise trip
 * achievement/split detection built on {@code contains()}. NPC dialogue
 * always carries an {@code [NPC]} prefix; real player (and party/guild/dm)
 * chat matches the name-colon patterns below.
 */
public final class ChatLines {
	private ChatLines() {
	}

	/** "[VIP] Name: hi", "Name: hi" — but never "[NPC] ...". */
	private static final Pattern PLAYER_CHAT = Pattern.compile(
		"^(\\[[^\\]]{1,24}\\]\\s*)*[a-z0-9_]{3,16}:\\s.*");
	/** "Guild > ...", "Party > ...", "Co-op > ...". */
	private static final Pattern CHANNEL_CHAT = Pattern.compile(
		"^(guild|party|officer|co-op)\\s*>.*", Pattern.CASE_INSENSITIVE);
	private static final Pattern NO_BREAK = Pattern.compile("^\\W*a magical force\\b.*\\bprevents you from\\b");
	/** "From [MVP+] X: hi" / "To X: hi". */
	private static final Pattern DM_CHAT = Pattern.compile(
		"^(from|to)\\b.*", Pattern.CASE_INSENSITIVE);

	/**
	 * "You found Flawed Jade Gemstone with your Metal Detector!" and the
	 * like (stripped, any case). Player chat never counts.
	 */
	public static boolean isDetectorFind(String stripped) {
		if (stripped == null) {
			return false;
		}
		String s = stripped.trim().toLowerCase(java.util.Locale.ROOT);
		return s.startsWith("you found ") && s.contains(" with your ") && s.contains("metal detector")
			&& !isPlayerChat(s);
	}

	/**
	 * True for the "PICK IT UP!" line Hypixel sends with a Metal Detector
	 * find. Only hidden right after a find line, so other "pick it up"
	 * lines (pet drops) still show.
	 */
	public static boolean isPickItUp(String stripped) {
		if (stripped == null) {
			return false;
		}
		String s = stripped.trim().toLowerCase(java.util.Locale.ROOT);
		return s.contains("pick it up") && !isPlayerChat(s);
	}

	/**
	 * True when the stripped line looks like something a player typed
	 * (public, party/guild/officer/co-op, or DM chat). NPC lines and
	 * second-person server lines ("You ...") return false.
	 */
	public static boolean isPlayerChat(String strippedLower) {
		if (strippedLower == null) {
			return false;
		}
		String s = strippedLower.trim();
		if (s.startsWith("[npc]")) {
			return false;
		}
		if (CHANNEL_CHAT.matcher(s).matches() || DM_CHAT.matcher(s).matches()) {
			return true;
		}
		return PLAYER_CHAT.matcher(s).matches();
	}

	/** True for Hypixel NPC dialogue ("[NPC] Name: ..."). */
	public static boolean isNpc(String strippedLower) {
		return strippedLower != null && strippedLower.trim().startsWith("[npc]");
	}

	/** The Door Guardian took the Jungle Key: "A Jungle Key! I will open the door for you." */
	public static boolean isKeyHandIn(String strippedLower) {
		return strippedLower != null && strippedLower.contains("kalhuiki door guardian")
			&& strippedLower.contains("jungle key") && strippedLower.contains("i will open the door");
	}

	/**
	 * "Hide "can't break blocks" messages": what a protected area (the
	 * Nucleus, the Jungle Temple) answers when you try to break a block.
	 */
	public static boolean isNoBreakLine(String stripped) {
		return stripped != null && NO_BREAK.matcher(stripped.trim().toLowerCase(java.util.Locale.ROOT)).find();
	}

	/**
	 * "Hide NPC dialogue": an NPC's talk in the Crystal Hollows (King
	 * Yolkar, the Goblin Queen, the Keepers...). Only "[NPC] Name: ..."
	 * lines; server lines without the tag (missing items, rewards) stay.
	 */
	public static boolean isHollowsNpcTalk(String stripped, boolean inHollows) {
		return inHollows && stripped != null && isNpc(stripped.toLowerCase(java.util.Locale.ROOT));
	}
}
