package com.nucleus.client;

import com.nucleus.NucleusLog;

import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.nucleus.NucleusMod;

/**
 * The only client commands: /reap3r (config), /reap3r times|runs (run history),
 * /reap3r wheelstats, /reap3r profit reset, /reap3r checklist|guide,
 * /reap3r stop (reset speedrun), /reap3r lobbyStats (current lobby totals),
 * /reap3r safe (safe mode), /reap3r syncRuns (adopt official run total),
 * /reap3rdebug (status dump for bug reports),
 * /reap3rdebug disableTabwarn (wire for the [Don't show again] button),
 * /reap3rdebug unlockThemes and /reap3rdebug season (testing helpers).
 */
public final class Reap3rCommands {
	private Reap3rCommands() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(ClientCommands.literal("reap3r")
				.executes(Reap3rCommands::openGui)
				.then(ClientCommands.literal("help").executes(Reap3rCommands::help))
				.then(ClientCommands.literal("times").executes(Reap3rCommands::history))
				.then(ClientCommands.literal("stats").executes(Reap3rCommands::history))
				.then(ClientCommands.literal("runs").executes(Reap3rCommands::runsScreen))
				.then(ClientCommands.literal("wheelstats").executes(Reap3rCommands::wheelStats))
				.then(ClientCommands.literal("checklist").executes(ctx -> {
					RunGuideScreen.open(RunGuideScreen.Page.CHECKLIST);
					return 1;
				}))
				.then(ClientCommands.literal("guide").executes(ctx -> {
					RunGuideScreen.open(RunGuideScreen.Page.GUIDE);
					return 1;
				}))
				.then(ClientCommands.literal("profit")
					.then(ClientCommands.literal("reset").executes(Reap3rCommands::profitReset)))
				.then(ClientCommands.literal("stop").executes(Reap3rCommands::stop))
				.then(ClientCommands.literal("lobbyStats").executes(Reap3rCommands::lobbyStats))
				.then(ClientCommands.literal("safe").executes(Reap3rCommands::safe))
				.then(ClientCommands.literal("syncRuns").executes(Reap3rCommands::syncRuns)));
			// Testing helpers live under /reap3rdebug so they stay out of the way:
			// /reap3rdebug unlockThemes opens every theme until the game closes,
			// /reap3rdebug season <season|auto> previews a seasonal look.
			var seasonCmd = ClientCommands.literal("season");
			seasonCmd.then(ClientCommands.literal("auto").executes(ctx -> {
				NucleusSeason.preview(null);
				Reap3rChat.feedback(ctx.getSource(), Component.literal("\u00a7b[RNU] \u00a77Seasons follow the date again."));
				return 1;
			}));
			for (NucleusSeason.Season se : NucleusSeason.Season.values()) {
				final NucleusSeason.Season season = se;
				seasonCmd.then(ClientCommands.literal(se.name().toLowerCase(java.util.Locale.ROOT)).executes(ctx -> {
					NucleusSeason.preview(season);
					Reap3rChat.feedback(ctx.getSource(), Component.literal(
						"\u00a7b[RNU] \u00a77Previewing \u00a7f" + season.label + "\u00a77 until you close the game."));
					return 1;
				}));
			}
			dispatcher.register(ClientCommands.literal("reap3rdebug")
				.executes(Reap3rCommands::debug)
				.then(ClientCommands.literal("disableTabwarn").executes(Reap3rCommands::dismissTabWarn))
				.then(ClientCommands.literal("unlockThemes").executes(ctx -> {
					NucleusTheme.unlockAllForSession();
					Reap3rChat.feedback(ctx.getSource(), Component.literal(
						"\u00a7b[RNU] \u00a77All themes unlocked until you close the game."));
					return 1;
				}))
				.then(seasonCmd));
		});
	}

	private static int openGui(CommandContext<FabricClientCommandSource> ctx) {
		Reap3rScreen.open();
		return 1;
	}

	private static int history(CommandContext<FabricClientCommandSource> ctx) {
		SpeedrunManager.printHistory();
		return 1;
	}

	/** /reap3r runs: the Run History screen (every run, sortable). */
	private static int runsScreen(CommandContext<FabricClientCommandSource> ctx) {
		RunHistoryScreen.open(null);
		return 1;
	}

	/** /reap3r wheelstats: the Wheel Stats screen. */
	private static int wheelStats(CommandContext<FabricClientCommandSource> ctx) {
		WheelStatsScreen.open(null);
		return 1;
	}

	/** /reap3r profit reset: the profit HUD starts a new session. */
	private static int profitReset(CommandContext<FabricClientCommandSource> ctx) {
		ProfitHud.resetSession();
		Reap3rChat.feedback(ctx.getSource(), Component.literal("§b[RNU] §7Profit session reset."));
		return 1;
	}

	private static int help(CommandContext<FabricClientCommandSource> ctx) {
		String[] lines = {
			"§b[RNU] §6§lCommands",
			"§e/reap3r §7- open the settings",
			"§e/reap3r runs §7- Run History (every run, sortable)",
			"§e/reap3r checklist §7- pre-run checklist (also the J key)",
			"§e/reap3r guide §7- how to do Nucleus runs, step by step",
			"§e/reap3r wheelstats §7- Wheel Stats (spins, biggest win, latest spins)",
			"§e/reap3r profit reset §7- start a new profit HUD session",
			"§e/reap3r stats §7(or §e/reap3r times§7) - all-time, recent and today's run stats in chat",
			"§e/reap3r lobbyStats §7- runs in this lobby so far",
			"§e/reap3r stop §7- cancel the current run",
			"§e/reap3r safe §7- toggle safe mode",
			"§e/reap3r syncRuns §7- take your run count from the Nucleus menu",
			"§e/reap3rdebug §7- what the mod sees right now (for bug reports)",
		};
		for (String l : lines) {
			Reap3rChat.feedback(ctx.getSource(), Component.literal(l));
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

	/** /reap3r syncRuns: adopt the official run total, or say how. */
	private static int syncRuns(CommandContext<FabricClientCommandSource> ctx) {
		try {
			if (AchievementScanner.syncRunsFromOpenMenu()) {
				return 1;
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		Reap3rChat.feedback(ctx.getSource(), Component.literal(
			"§b[RNU] §7" + Achievements.SYNC_RUNS_HINT));
		return 1;
	}

	/** Dumps everything support would ask for: location, timers, pet, tracker, HUD state. */
	private static int debug(CommandContext<FabricClientCommandSource> ctx) {
		Minecraft client = Minecraft.getInstance();
		java.util.List<String> out = new java.util.ArrayList<>();
		out.add("§b[RNU] §6§lDebug");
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
		out.add("§7Waypoints: §f" + Reap3rWaypoints.snapshot().size()
			+ " §7temple + §f" + Reap3rWaypoints.customSnapshot().size() + " §7custom");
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
			Reap3rChat.feedback(ctx.getSource(), Component.literal(line));
		}
		int shown = 0;
		for (String line : HollowsDetector.sidebarLines(client)) {
			if (shown >= 6) {
				break;
			}
			String match = HollowsDetector.matches(line) ? "§a<==" : "§8--";
			String shortLine = line.length() > 50 ? line.substring(0, 50) : line;
			Reap3rChat.feedback(ctx.getSource(), Component.literal(match + " §f" + shortLine));
			shown++;
		}
		return 1;
	}

	/** Wire for the [Don't show again] button: no hand-typing. */
	private static int dismissTabWarn(CommandContext<FabricClientCommandSource> ctx) {
		NucleusMod.CONFIG.tabWarnEnabled = false;
		NucleusMod.CONFIG.save();
		Reap3rChat.feedback(ctx.getSource(),
			Component.literal("§b[RNU] §7the annoying /tab message will no longer bother you :c"));
		return 1;
	}

	private static int safe(CommandContext<FabricClientCommandSource> ctx) {
		boolean next = !NucleusMod.CONFIG.safeMode;
		NucleusMod.CONFIG.safeMode = next;
		NucleusMod.CONFIG.save();
		Reap3rChat.feedback(ctx.getSource(), Component.literal(
			"§b[RNU] §7Safe mode: " + (next ? "§aON §7(only /warp nucleus|cn)" : "§cOFF")));
		return 1;
	}

	private static String yesNo(boolean v) {
		return v ? "§ayes" : "§cno";
	}
}
