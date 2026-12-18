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
import static com.nucleus.client.achievements.Achievements.*;
import static com.nucleus.client.achievements.AchievementList.*;
import static com.nucleus.client.achievements.AchievementText.*;
import com.nucleus.client.ModChat;

/**
 * Reads the game for achievements: syncs the run count from Hypixel's
 * achievement menu, checks same-lobby players and counts eggs in the inventory.
 */
public final class AchievementScanner {
	private AchievementScanner() {
	}

	/**
	 * Hypixel achievement menu sync: the "Crystal Nucleus V" item lore
	 * reads "Progress: DONE! (3,414)" — adopt the official lifetime total
	 * when our locally counted runs lag behind (missed tracking, pre-mod
	 * runs). Runs only while a container is open, so just open
	 * achievements once and the counter fixes itself. Only DONE lines
	 * count: tier fractions ("17/25") are not run totals.
	 */
	static void syncRunCountFromAchievements(Minecraft client) {
		long official = readOfficialRunCount(client);
		if (official > NucleusMod.SPEEDRUN.completedRuns) {
			adoptOfficialRunCount(client, official);
		}
	}

	/**
	 * /nut sync: syncs right now if the achievement menu is already
	 * open, else reports false so the command can print instructions.
	 */
	public static boolean syncRunsFromOpenMenu() {
		Minecraft client = Minecraft.getInstance();
		long official = readOfficialRunCount(client);
		if (official < 0) {
			return false;
		}
		if (official > NucleusMod.SPEEDRUN.completedRuns) {
			adoptOfficialRunCount(client, official);
		} else {
			ModChat.chat(client, Component.literal(
				"§b[NUT] §7Run count already in sync: §e" + NucleusMod.SPEEDRUN.completedRuns));
		}
		return true;
	}

	static void adoptOfficialRunCount(Minecraft client, long official) {
		NucleusMod.SPEEDRUN.completedRuns = official;
		NucleusMod.SPEEDRUN.save();
		recheck(true);
		ModChat.chat(client, Component.literal(
			"§b[NUT] §7Run count synced with Hypixel achievements: §e" + official));
		NucleusMod.LOGGER.info("Run count synced from achievement menu: {}", official);
	}

	/** Best official total visible in the open container, or -1 when absent. */
	static long readOfficialRunCount(Minecraft client) {
		if (client == null || client.player == null) {
			return -1;
		}
		try {
			if (!(client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> gs)) {
				return -1;
			}
			long official = -1;
			for (var slot : gs.getMenu().slots) {
				ItemStack stack;
				try {
					if (slot == null || !slot.hasItem()) {
						continue;
					}
					stack = slot.getItem();
					if (stack == null || stack.isEmpty()) {
						continue;
					}
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
					continue;
				}
				String name;
				try {
					name = stack.getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
					continue;
				}
				if (!name.contains("crystal nucleus")) {
					continue;
				}
				Long total = achievementProgressTotal(stack);
				if (total != null) {
					official = Math.max(official, total);
				}
			}
			return official;
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return -1;
		}
	}

	/** Lifetime total from a DONE achievement progress line, else null. */
	static Long achievementProgressTotal(ItemStack stack) {
		try {
			var lore = stack.get(net.minecraft.core.component.DataComponents.LORE);
			if (lore == null) {
				return null;
			}
			for (Component line : lore.lines()) {
				String t;
				try {
					t = line.getString().toLowerCase(java.util.Locale.ROOT);
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
					continue;
				}
				if (!t.contains("progress") || !t.contains("done")) {
					continue;
				}
				java.util.regex.Matcher m = ACH_PROGRESS_TOTAL.matcher(t);
				if (m.find()) {
					try {
						return Math.max(0L, Long.parseLong(m.group(1).replace(",", "")));
					} catch (NumberFormatException ignored) {
					}
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return null;
	}

	/** Same-lobby player achievements (Cosmixi and the {@link Achievements#LOBBY_PLAYER_ACHIEVEMENTS} ones). */
	static void checkLobbyPlayers(Minecraft client) {
		try {
			var connection = client.getConnection();
			if (connection == null) {
				return;
			}
			for (var info : connection.getOnlinePlayers()) {
				if (info == null) {
					continue;
				}
				String name;
				try {
					name = info.getProfile().name();
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
					continue;
				}
				if (name == null) {
					continue;
				}
				if (name.equalsIgnoreCase("Cosmixi")) {
					unlockFun("cosmixi");
				}
				// unlockFun skips these on the named player's own client.
				for (var lp : Achievements.LOBBY_PLAYER_ACHIEVEMENTS.entrySet()) {
					if (name.equalsIgnoreCase(lp.getValue())) {
						unlockFun(lp.getKey());
					}
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	static Map<String, Integer> scanEggs(Minecraft client) {		Map<String, Integer> out = new HashMap<>();
		if (client.player == null) {
			return out;
		}
		try {
			for (ItemStack stack : client.player.getInventory().getNonEquipmentItems()) {
				if (stack == null || stack.isEmpty()) {
					continue;
				}
				String name;
				try {
					name = stack.getHoverName().getString().toLowerCase();
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
					continue;
				}
				String key = null;
				if (name.contains("blue goblin egg")) {
					key = "blue goblin egg";
				} else if (name.contains("green goblin egg")) {
					key = "green goblin egg";
				} else if (name.contains("red goblin egg")) {
					key = "red goblin egg";
				} else if (name.contains("yellow goblin egg")) {
					key = "yellow goblin egg";
				} else if (name.contains("goblin egg")) {
					key = "goblin egg";
				}
				if (key != null) {
					out.put(key, out.getOrDefault(key, 0) + stack.getCount());
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return out;
	}
}
