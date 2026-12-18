package com.nucleus.client.waypoints;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import com.nucleus.client.ModChat;
import com.nucleus.client.hollows.HollowsDetector;

/**
 * Clears Temple/custom waypoints when the player actually changes worlds
 * (server switch / disconnect) or leaves the Crystal Hollows. Hollows
 * structures are randomized per lobby and Hypixel exposes no passive
 * same-lobby identifier (shared proxy address, no lobby cookies), so
 * waypoints are never kept across an exit — they would point at nothing.
 * Deliberately NOT based on teleport distance: Hollows travel pads, nucleus
 * entries and respawns are huge same-world teleports that must keep
 * waypoints while inside. Hypixel island switches always deliver a fresh
 * level instance (plus JOIN/DISCONNECT events), so instance comparison
 * plus the Hollows exit edge is both sufficient and false-positive-free.
 */
public final class WorldChangeWatcher {
	private static ClientLevel lastLevel = null;
	private static boolean wasInHollows = false;

	private WorldChangeWatcher() {
	}

	public static void onCapture() {
		Minecraft client = Minecraft.getInstance();
		if (client != null) {
			lastLevel = client.level;
		}
	}

	public static void onLeave() {
		lastLevel = null;
		wasInHollows = false;
	}

	public static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level != lastLevel) {
			if (Waypoints.hasWaypoints() || Waypoints.hasCustom()) {
				Waypoints.clear();
				com.nucleus.NucleusMod.LOGGER.info("Temple waypoints cleared (world change)");
				ModChat.chat(client,
					Component.literal("§b[NUT] §7Waypoints cleared (island switch)."));
			}
			lastLevel = level;
		}
		boolean inHollows = level != null && HollowsDetector.isInCrystalHollows();
		if (wasInHollows && !inHollows) {
			if (Waypoints.hasWaypoints() || Waypoints.hasCustom()) {
				Waypoints.clear();
				com.nucleus.NucleusMod.LOGGER.info("Temple waypoints cleared (left Crystal Hollows)");
				ModChat.chat(client,
					Component.literal("§b[NUT] §7Waypoints cleared (left Crystal Hollows)."));
			}
		}
		wasInHollows = inHollows;
	}
}
