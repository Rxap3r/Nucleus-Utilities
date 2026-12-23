package com.nucleus.client;

import com.nucleus.NucleusLog;

import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.nucleus.NucleusMod;
import com.nucleus.client.runs.RunGuideScreen;
import com.nucleus.client.achievements.AchievementScanner;
import com.nucleus.client.achievements.Achievements;
import com.nucleus.client.bal.BalTimer;
import com.nucleus.client.bal.BalWatch;
import com.nucleus.client.divan.Scavenger;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.hollows.LobbyDay;
import com.nucleus.client.hollows.PetAlert;
import com.nucleus.client.hollows.SkyBlockDetector;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.jackpot.JackpotView;
import com.nucleus.client.jackpot.WheelStatsScreen;
import com.nucleus.client.runs.DropsScreen;
import com.nucleus.client.runs.ProfitHud;
import com.nucleus.client.runs.RunHistoryScreen;
import com.nucleus.client.runs.SpeedrunManager;
import com.nucleus.client.settings.MoveHudScreen;
import com.nucleus.client.settings.QuickSetupScreen;
import com.nucleus.client.settings.SettingsScreen;
import com.nucleus.client.settings.SettingsShortcuts;
import com.nucleus.client.ui.MenuSeason;
import com.nucleus.client.ui.MenuTheme;
import com.nucleus.client.waypoints.Waypoints;

/**
 * The only client command, /nut, and its subcommands: settings, setup, help, runs
 * (Run History), stats (in chat), lobby (current lobby totals), checklist,
 * guide, wheelstats, session/drops (every drop), profit reset, stop (cancel the run), safe [on|off]
 * (SAFE MODE), the settings shortcuts (waypoints, alerts, hud, wheel,
 * sounds, timer, themes, achievements; see SettingsShortcuts),
 * sync (adopt the official run total) and debug (status dump for bug reports),
 * /nut debug disableTabwarn (wire for the [Don't show again] button),
 * /nut debug unlockThemes, /nut debug season and /nut debug alloy (testing helpers).
 */
public final class ModCommands {
	private ModCommands() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			// Testing helpers live under /nut debug so they stay out of the way.
			var seasonCmd = ClientCommands.literal("season");
			seasonCmd.then(ClientCommands.literal("auto").executes(ctx -> {
				MenuSeason.preview(null);
				ModChat.feedback(ctx.getSource(), Component.literal("\u00a7b[NUT] \u00a77Seasons follow the date again."));
				return 1;
			}));
			for (MenuSeason.Season se : MenuSeason.Season.values()) {
				final MenuSeason.Season season = se;
				seasonCmd.then(ClientCommands.literal(se.name().toLowerCase(java.util.Locale.ROOT)).executes(ctx -> {
					MenuSeason.preview(season);
					ModChat.feedback(ctx.getSource(), Component.literal(
						"\u00a7b[NUT] \u00a77Previewing \u00a7f" + season.label + "\u00a77 until you close the game."));
					return 1;
				}));
			}
			var debugCmd = ClientCommands.literal("debug")
				.executes(ModCommands::debug)
				.then(ClientCommands.literal("disableTabwarn").executes(ModCommands::dismissTabWarn))
				.then(ClientCommands.literal("alloy").executes(ModCommands::debugAlloy))
				.then(ClientCommands.literal("unlockThemes").executes(ctx -> {
					MenuTheme.unlockAllForSession();
					ModChat.feedback(ctx.getSource(), Component.literal(
						"\u00a7b[NUT] \u00a77All themes unlocked until you close the game."));
					return 1;
				}))
				.then(seasonCmd);

			dispatcher.register(ClientCommands.literal("nut")
				.executes(ModCommands::openGui)
				.then(ClientCommands.literal("settings").executes(ModCommands::openGui))
				.then(ClientCommands.literal("setup").executes(ctx -> {
					QuickSetupScreen.open(null);
					return 1;
				}))
				.then(ClientCommands.literal("help").executes(ModCommands::help))
				.then(ClientCommands.literal("runs").executes(ModCommands::runsScreen))
				.then(ClientCommands.literal("stats").executes(ModCommands::history))
				.then(ClientCommands.literal("lobby").executes(ModCommands::lobbyStats))
				.then(ClientCommands.literal("start").executes(ctx -> {
					SpeedrunManager.startByHand();
					return 1;
				}))
				.then(ClientCommands.literal("checklist").executes(ctx -> {
					RunGuideScreen.open(RunGuideScreen.Page.CHECKLIST);
					return 1;
				}))
				.then(ClientCommands.literal("guide").executes(ctx -> {
					RunGuideScreen.open(RunGuideScreen.Page.GUIDE);
					return 1;
				}))
				.then(ClientCommands.literal("wheelstats").executes(ModCommands::wheelStats))
				.then(ClientCommands.literal("session").executes(ctx -> {
					DropsScreen.open(null);
					return 1;
				}))
				.then(ClientCommands.literal("drops").executes(ctx -> {
					DropsScreen.open(null);
					return 1;
				}))
				.then(ClientCommands.literal("rng").executes(ModCommands::rngMeter))
				.then(ClientCommands.literal("cost").executes(ModCommands::costOfGoal)
					.then(ClientCommands.argument("runs",
						com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, com.nucleus.client.runs.CostOfRuns.MAX_RUNS))
						.executes(ctx -> costOfRuns(ctx,
							com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "runs")))))
				.then(ClientCommands.literal("profit")
					.then(ClientCommands.literal("reset").executes(ModCommands::profitReset)))
				.then(ClientCommands.literal("stop").executes(ModCommands::stop))
				.then(ClientCommands.literal("safe").executes(ctx -> safe(ctx, !NucleusMod.CONFIG.safeMode))
					.then(ClientCommands.literal("on").executes(ctx -> safe(ctx, true)))
					.then(ClientCommands.literal("off").executes(ctx -> safe(ctx, false))))
				// Shortcuts straight to the settings players change most.
				.then(ClientCommands.literal("waypoints").executes(ctx -> section(SettingsShortcuts.WAYPOINTS))
					.then(ClientCommands.literal("on").executes(ctx -> waypoints(ctx, true)))
					.then(ClientCommands.literal("off").executes(ctx -> waypoints(ctx, false))))
				.then(ClientCommands.literal("alerts").executes(ctx -> section(SettingsShortcuts.ALERTS))
					.then(ClientCommands.literal("on").executes(ctx -> alerts(ctx, true)))
					.then(ClientCommands.literal("off").executes(ctx -> alerts(ctx, false))))
				.then(ClientCommands.literal("hud").executes(ctx -> {
					MoveHudScreen.open(null);
					return 1;
				}))
				.then(ClientCommands.literal("wheel").executes(ctx -> section(SettingsShortcuts.WHEEL)))
				.then(ClientCommands.literal("sounds").executes(ctx -> section(SettingsShortcuts.SOUNDS)))
				.then(ClientCommands.literal("timer").executes(ctx -> section(SettingsShortcuts.TIMER)))
				.then(ClientCommands.literal("themes").executes(ctx -> section(SettingsShortcuts.THEMES)))
				.then(ClientCommands.literal("achievements").executes(ctx -> section(SettingsShortcuts.ACHIEVEMENTS)))
				.then(ClientCommands.literal("sync").executes(ModCommands::syncRuns))
				.then(debugCmd));
		});
	}

	private static int openGui(CommandContext<FabricClientCommandSource> ctx) {
		SettingsScreen.open();
		return 1;
	}

	private static int history(CommandContext<FabricClientCommandSource> ctx) {
		SpeedrunManager.printHistory();
		return 1;
	}

	/** /nut runs: the Run History screen (every run, sortable). */
	private static int runsScreen(CommandContext<FabricClientCommandSource> ctx) {
		RunHistoryScreen.open(null);
		return 1;
	}

	/** /nut wheelstats: the Wheel Stats screen. */
	private static int wheelStats(CommandContext<FabricClientCommandSource> ctx) {
		WheelStatsScreen.open(null);
		return 1;
	}

	/** /nut cost &lt;runs&gt;: cost, shopping list, expected loot, profit and time. */
	private static int costOfRuns(CommandContext<FabricClientCommandSource> ctx, int runs) {
		com.nucleus.client.runs.DropPrices.refreshIfStale();
		for (String line : com.nucleus.client.runs.CostOfRuns.lines(runs)) {
			ModChat.feedback(ctx.getSource(), Component.literal(line));
		}
		return 1;
	}

	/** /nut cost: the runs left of today's goal, else how to ask. */
	private static int costOfGoal(CommandContext<FabricClientCommandSource> ctx) {
		int left = NucleusMod.CONFIG.runGoal - com.nucleus.client.runs.RunGoal.runsToday();
		if (NucleusMod.CONFIG.runGoalEnabled && left > 0) {
			return costOfRuns(ctx, left);
		}
		ModChat.feedback(ctx.getSource(), Component.literal("§b[NUT] §7How many runs? For example §e/nut cost 100§7."
			+ (NucleusMod.CONFIG.runGoalEnabled ? " Today's run goal is done." : "")));
		return 1;
	}

	/** /nut profit reset: the profit HUD starts a new session. */
	private static int profitReset(CommandContext<FabricClientCommandSource> ctx) {
		ProfitHud.resetSession();
		ModChat.feedback(ctx.getSource(), Component.literal("§b[NUT] §7Profit session reset."));
		return 1;
	}

	private static int help(CommandContext<FabricClientCommandSource> ctx) {
		String[] lines = {
			"§b[NUT] §6§lCommands",
			"§e/nut §7(or §e/nut settings§7) - open the settings",
			"§e/nut setup §7- quick setup: tools, robot parts or apparatus, prices",
			"§e/nut runs §7- Run History (every run, sortable)",
			"§e/nut stats §7- all-time, recent and today's run stats in chat",
			"§e/nut lobby §7- runs in this lobby so far",
			"§e/nut start §7- start (or restart) the run timer by hand",
			"§e/nut checklist §7- pre-run checklist (also the J key)",
			"§e/nut guide §7- how to do fast Nucleus runs",
			"§e/nut wheelstats §7- Wheel Stats (spins, biggest win, latest spins)",
			"§e/nut session §7(or §e/nut drops§7) - every drop this session or all time",
			"§e/nut rng §7- your Crystal Nucleus RNG meter and runs left",
			"§e/nut cost §7[runs] - what that many runs cost, bring and earn (no number: today's run goal)",
			"§e/nut profit reset §7- start a new profit HUD session",
			"§e/nut stop §7- cancel the current run",
			"§e/nut safe §7[on/off] - SAFE MODE (blocks every warp but /warp nucleus)",
			"§6Shortcuts to settings:",
			"§e/nut waypoints §7[on/off] - waypoint settings, or show/hide all waypoints",
			"§e/nut alerts §7[on/off] - alert settings, or turn all alerts on/off",
			"§e/nut hud §7- move and resize the HUD elements",
			"§e/nut wheel §7- jackpot wheel settings",
			"§e/nut sounds §7- sound volumes",
			"§e/nut timer §7- run timer settings",
			"§e/nut themes §7- menu themes and wheel sound packs",
			"§e/nut achievements §7- your achievements",
			"§e/nut sync §7- take your run count from the Nucleus menu",
			"§e/nut debug §7- what the mod sees right now (for bug reports)",
		};
		for (String l : lines) {
			ModChat.feedback(ctx.getSource(), Component.literal(l));
		}
		return 1;
	}

	private static int stop(CommandContext<FabricClientCommandSource> ctx) {
		SpeedrunManager.resetRun();
		return 1;
	}

	private static int lobbyStats(CommandContext<FabricClientCommandSource> ctx) {
		SpeedrunManager.printLobbyStats();
		return 1;
	}

	/** /nut sync: adopt the official run total, or say how. */
	private static int rngMeter(CommandContext<FabricClientCommandSource> ctx) {
		ModChat.feedback(ctx.getSource(), Component.literal("§b[NUT] §dCrystal Nucleus RNG meter"));
		for (String line : com.nucleus.client.runs.RngMeter.describe()) {
			ModChat.feedback(ctx.getSource(), Component.literal("  " + line));
		}
		return 1;
	}

	private static int syncRuns(CommandContext<FabricClientCommandSource> ctx) {
		try {
			if (AchievementScanner.syncRunsFromOpenMenu()) {
				return 1;
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		ModChat.feedback(ctx.getSource(), Component.literal(
			"§b[NUT] §7" + Achievements.SYNC_RUNS_HINT));
		return 1;
	}

	/** Dumps everything support would ask for: location, timers, pet, tracker, HUD state. */
	private static int debug(CommandContext<FabricClientCommandSource> ctx) {
		Minecraft client = Minecraft.getInstance();
		java.util.List<String> out = new java.util.ArrayList<>();
		out.add("§b[NUT] §6§lDebug");
		out.add("§7SkyBlock: " + yesNo(SkyBlockDetector.isOnSkyBlock())
			+ " §7| Hollows: " + yesNo(HollowsDetector.isInCrystalHollows()));
		HollowsDetector.tabArea(client).ifPresentOrElse(
			a -> out.add("§7Tab Area: §f" + a),
			() -> out.add("§7Tab Area: §c-"));
		out.add("§7Jungle Temple: " + yesNo(HollowsDetector.isInJungleTemple(client))
			+ " §7| Mines of Divan: " + yesNo(HollowsDetector.inMinesOfDivan(client)));
		if (client.player != null) {
			var pos = client.player.blockPosition();
			out.add("§7Pos: §f" + pos.getX() + " " + pos.getY() + " " + pos.getZ());
		}
		out.add("§7Waypoints: §f" + Waypoints.snapshot().size()
			+ " §7temple + §f" + Waypoints.customSnapshot().size() + " §7custom");
		out.add("§7Speedrun: §f" + SpeedrunManager.state()
			+ " §7(§f" + SpeedrunManager.splitIdx() + "§7/§f" + SpeedrunManager.runOrder().size() + "§7)"
			+ (SpeedrunManager.afkPaused() ? " §e[AFK]" : ""));
		out.add("§7Bal: §f" + BalTimer.displayString());
		out.add("§7Jackpot: " + (JackpotAnimation.isActive()
			? "§aactive §7(" + JackpotView.type().displayName + ")" : "§8idle"));
		out.add("§7Pet widget: " + (PetAlert.widgetFound() ? "§afound" : "§cnot found")
			+ " §7| pet: §f" + (PetAlert.currentPet() == null ? "-" : PetAlert.currentPet()));
		long ago = BalWatch.secondsSinceSeen();
		out.add("§7Bal state: §f" + BalWatch.state()
			+ " §7| last seen: §f" + (ago < 0 ? "never" : ago + "s ago"));
		out.add("§7Scavenger held: §f" + Scavenger.heldTools()
			+ " §7| rate: §f" + String.format("%.1f", Scavenger.toolsPerHour()) + "/h"
			+ " §7| sets: §e" + Scavenger.setsCompleted());
		String day = LobbyDay.displayDay();
		out.add("§7Lobby: §f" + (day.isEmpty() ? "-" : day + " | " + LobbyDay.displayLobby()));
		for (String line : out) {
			ModChat.feedback(ctx.getSource(), Component.literal(line));
		}
		int shown = 0;
		for (String line : HollowsDetector.sidebarLines(client)) {
			if (shown >= 6) {
				break;
			}
			String match = HollowsDetector.matches(line) ? "§a<==" : "§8--";
			String shortLine = line.length() > 50 ? line.substring(0, 50) : line;
			ModChat.feedback(ctx.getSource(), Component.literal(match + " §f" + shortLine));
			shown++;
		}
		return 1;
	}

	/**
	 * Shows how the Divan's Alloy pop-up item comes out (real one from the
	 * inventory, Hypixel's pack model, the stand-in) and plays the pop-up
	 * the wheel would use, so a missing pop-up can be traced in game.
	 */
	private static int debugAlloy(CommandContext<FabricClientCommandSource> ctx) {
		Minecraft mc = Minecraft.getInstance();
		ModChat.feedback(ctx.getSource(), Component.literal("§b[NUT] §7Divan's Alloy pop-up check:"));
		alloyLine(ctx, mc, "In your inventory", com.nucleus.client.jackpot.JackpotItems.alloyFromInventory());
		alloyLine(ctx, mc, "Wheel uses", com.nucleus.client.jackpot.JackpotItems.alloyStack());
		alloyLine(ctx, mc, "Stand-in", com.nucleus.client.jackpot.JackpotItems.alloyStandIn());
		com.nucleus.client.ui.ItemPopup.lighting = null;
		com.nucleus.client.ui.ItemPopup.popup(com.nucleus.client.jackpot.JackpotItems.alloyStack(), 100,
			false, true, false, 180f, 0.5f, com.nucleus.client.jackpot.JackpotItems.alloyStandIn());
		ModChat.feedback(ctx.getSource(), Component.literal(
			"§7Playing the pop-up now. If it doesn't show, send this chat and your latest.log."));
		return 1;
	}

	private static void alloyLine(CommandContext<FabricClientCommandSource> ctx, Minecraft mc, String label,
		net.minecraft.world.item.ItemStack s) {
		if (s == null) {
			ModChat.feedback(ctx.getSource(), Component.literal("  §7" + label + ": §8none"));
			return;
		}
		var model = s.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
		ModChat.feedback(ctx.getSource(), Component.literal("  §7" + label + ": §f" + s.getItem()
			+ " §8model " + (model == null ? "-" : model)
			+ " §7| frame: §f" + com.nucleus.client.ui.ItemPopup.describe(mc, s, net.minecraft.world.item.ItemDisplayContext.FIXED)
			+ " §7| inventory: §f" + com.nucleus.client.ui.ItemPopup.describe(mc, s, net.minecraft.world.item.ItemDisplayContext.GUI)));
	}

	/** Wire for the [Don't show again] button: no hand-typing. */
	private static int dismissTabWarn(CommandContext<FabricClientCommandSource> ctx) {
		NucleusMod.CONFIG.tabWarnEnabled = false;
		NucleusMod.CONFIG.save();
		ModChat.feedback(ctx.getSource(),
			Component.literal("§b[NUT] §7the annoying /tab message will no longer bother you :c"));
		return 1;
	}

	/** /nut safe [on|off]: says plainly what SAFE MODE does now. */
	private static int safe(CommandContext<FabricClientCommandSource> ctx, boolean on) {
		boolean was = NucleusMod.CONFIG.safeMode;
		NucleusMod.CONFIG.safeMode = on;
		NucleusMod.CONFIG.save();
		String now = on
			? "§aON§7: every /warp is blocked except /warp nucleus (and /warp cn)."
			: "§cOFF§7: all warps work again.";
		ModChat.feedback(ctx.getSource(), Component.literal(
			"§b[NUT] §7SAFE MODE " + (was == on ? "is already " : "is now ") + now));
		return 1;
	}

	private static int section(SettingsShortcuts.Shortcut s) {
		SettingsShortcuts.open(s);
		return 1;
	}

	/** /nut waypoints on|off: shows or hides all temple waypoints and the custom ones. */
	private static int waypoints(CommandContext<FabricClientCommandSource> ctx, boolean on) {
		NucleusMod.CONFIG.showWaypoint1 = on;
		NucleusMod.CONFIG.showWaypoint2 = on;
		NucleusMod.CONFIG.showWaypoint3 = on;
		NucleusMod.CONFIG.showCustomWaypoint = on;
		NucleusMod.CONFIG.save();
		ModChat.feedback(ctx.getSource(), Component.literal("§b[NUT] §7Waypoints (temple 1-3 and custom): "
			+ (on ? "§ashown" : "§chidden") + "§7. Each one can be set in §e/nut waypoints§7."));
		return 1;
	}

	/** /nut alerts on|off: the wrong pet, low tools and bad lobby alerts together. */
	private static int alerts(CommandContext<FabricClientCommandSource> ctx, boolean on) {
		NucleusMod.CONFIG.petAlertEnabled = on;
		NucleusMod.CONFIG.lowToolsAlertEnabled = on;
		NucleusMod.CONFIG.badLobbyAlertEnabled = on;
		NucleusMod.CONFIG.save();
		ModChat.feedback(ctx.getSource(), Component.literal("§b[NUT] §7Alerts (wrong pet, low tools, bad lobby): "
			+ (on ? "§aall on" : "§call off") + "§7. Each one can be set in §e/nut alerts§7."));
		return 1;
	}

	private static String yesNo(boolean v) {
		return v ? "§ayes" : "§cno";
	}
}
