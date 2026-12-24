package com.nucleus.client;

import com.nucleus.NucleusLog;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

import com.nucleus.NucleusMod;
import com.nucleus.client.hollows.SkyBlockDetector;
import com.nucleus.client.achievements.Achievements;
import com.nucleus.client.bal.BalPetDrop;
import com.nucleus.client.bal.BalTimer;
import com.nucleus.client.bal.BalTimerHud;
import com.nucleus.client.bal.BalWatch;
import com.nucleus.client.bal.TerrorStacks;
import com.nucleus.client.bal.TerrorStacksHud;
import com.nucleus.client.divan.DivanChestRenderer;
import com.nucleus.client.divan.DivanDetectorSolver;
import com.nucleus.client.divan.DyeCelebration;
import com.nucleus.client.divan.DyeHud;
import com.nucleus.client.divan.Scavenger;
import com.nucleus.client.divan.ScavengerHud;
import com.nucleus.client.hollows.AlertHud;
import com.nucleus.client.hollows.BadLobbyAlert;
import com.nucleus.client.hollows.CrystalChat;
import com.nucleus.client.hollows.CrystalTracker;
import com.nucleus.client.hollows.HideBundleBox;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.hollows.LobbyDay;
import com.nucleus.client.hollows.LobbyDayHud;
import com.nucleus.client.hollows.NpcHighlight;
import com.nucleus.client.hollows.NpcHighlightRenderer;
import com.nucleus.client.hollows.NpcMarkers;
import com.nucleus.client.hollows.NpcTradeWatch;
import com.nucleus.client.hollows.PetAlert;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.jackpot.JackpotDetector;
import com.nucleus.client.jackpot.JackpotHud;
import com.nucleus.client.rngdle.RngdleGame;
import com.nucleus.client.rngdle.RngdleHud;
import com.nucleus.client.runs.DropPrices;
import com.nucleus.client.runs.ObjectiveSounds;
import com.nucleus.client.runs.ProfitHud;
import com.nucleus.client.runs.SpeedrunHud;
import com.nucleus.client.runs.SpeedrunManager;
import com.nucleus.client.ui.ItemPopup;
import com.nucleus.client.waypoints.TempleAutoPlace;
import com.nucleus.client.waypoints.WaypointRenderer;
import com.nucleus.client.waypoints.Waypoints;
import com.nucleus.client.waypoints.WorldChangeWatcher;

public class NucleusClient implements ClientModInitializer {
	/** When the last Metal Detector find line was hidden (its "PICK IT UP!" follows). */
	private static volatile long lastHiddenFindMs = 0L;
	/**
	 * An info HUD that steps aside while a menu is open (inventory, chests,
	 * any screen but chat) when "Hide HUDs in menus" is on, so it doesn't
	 * sit on top of other mods' menu overlays, and while the player list
	 * (Tab) is held when "Hide HUDs on the player list" is on.
	 */
	private static net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement hiddenInMenus(
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement hud) {
		return (gfx, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (NucleusMod.CONFIG.hideHudsOnTab && mc.options.keyPlayerList.isDown()) {
				return;
			}
			if (NucleusMod.CONFIG.hideHudsInMenus) {
				var screen = mc.gui.screen();
				if (screen != null && !(screen instanceof net.minecraft.client.gui.screens.ChatScreen)) {
					return;
				}
			}
			hud.extractRenderState(gfx, delta);
		};
	}

	@Override
	public void onInitializeClient() {
		ModKeybinds.register();

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			SkyBlockDetector.reset();
			resetLobbyState();
			if (NucleusMod.CONFIG.safeMode) {
				NucleusMod.CONFIG.safeMode = false;
				NucleusMod.CONFIG.save();
				ModChat.chat(client, net.minecraft.network.chat.Component.literal(
					"§b[NUT] §7Safe mode §cOFF §7(left lobby)."));
			}
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			// Recolour the jackpot wheel for its theme now, not when a drop lands.
			com.nucleus.client.jackpot.WheelSkin.prepare();
			resetLobbyState();
			if (NucleusMod.CONFIG.safeMode) {
				NucleusMod.CONFIG.safeMode = false;
				NucleusMod.CONFIG.save();
			}
			// Warm the jackpot roll-up prices (background, at most every 10 min).
			DropPrices.refreshIfStale();
		});

		// "Hide Metal Detector finds", "Hide NPC dialogue" and the other "Hide ..." switches: the line is
		// read first (locator, sounds, splits, stats), so hiding only skips
		// showing it.
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
			if (overlay || !(NucleusMod.CONFIG.hideDetectorFinds || NucleusMod.CONFIG.hideNpcDialogue
				|| NucleusMod.CONFIG.hideCrystalChat || NucleusMod.CONFIG.hideNoBreakChat)) {
				return true;
			}
			try {
				dispatchGameMessage(message.getString());
				String stripped = HollowsDetector.stripFormatting(message.getString());
				if (NucleusMod.CONFIG.hideNpcDialogue
					&& ChatLines.isHollowsNpcTalk(stripped, HollowsDetector.isInCrystalHollows())) {
					return false;
				}
				if (NucleusMod.CONFIG.hideCrystalChat && HollowsDetector.isInCrystalHollows()
					&& CrystalChat.hides(stripped, CrystalChat.isPurpleBorder(message), System.currentTimeMillis())) {
					return false;
				}
				if (NucleusMod.CONFIG.hideNoBreakChat && HollowsDetector.isInCrystalHollows()
					&& ChatLines.isNoBreakLine(stripped)) {
					return false;
				}
				if (!NucleusMod.CONFIG.hideDetectorFinds) {
					return true;
				}
				long now = System.currentTimeMillis();
				if (ChatLines.isDetectorFind(stripped)) {
					lastHiddenFindMs = now;
					return false;
				}
				// The "PICK IT UP!" line that comes with a find.
				// Alone on its line it's always the detector's; inside a longer
				// line (pet drops) only right after a find.
				boolean alone = stripped.trim().equalsIgnoreCase("pick it up!");
				return !(ChatLines.isPickItUp(stripped) && (alone || now - lastHiddenFindMs < 3000));
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
				return true;
			}
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) {
				return;
			}
			dispatchGameMessage(message.getString());
		});

		UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			try {
				NpcTradeWatch.onInteract(entity);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
			return InteractionResult.PASS;
		});
		// Handovers also work with a left-click: same touch tracking.
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			try {
				NpcTradeWatch.onInteract(entity);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
			return InteractionResult.PASS;
		});
		// Shuriken throws (right-click): name-matched so any shuriken counts.
		UseItemCallback.EVENT.register((player, world, hand) -> {
			try {
				var stack = player.getItemInHand(hand);
				if (stack != null && !stack.isEmpty()) {
					String name = stack.getHoverName().getString().toLowerCase();
					if (name.contains("shuriken")
						&& HollowsDetector.inKhazadDum(Minecraft.getInstance())) {
						Achievements.unlockFun("nt");
					}
				}
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
			return InteractionResult.PASS;
		});

		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(c -> {
			try {
				NucleusMod.SPEEDRUN.flushRuns(true);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		});
		ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			try {
				NpcHighlight.onEntityLoad(entity, world);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		});
		Achievements.migrateOldAchievements();
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "bal-timer"), hiddenInMenus(BalTimerHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "jackpot"), JackpotHud.INSTANCE);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "speedrun"), hiddenInMenus(SpeedrunHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "lobby-day"), hiddenInMenus(LobbyDayHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "scavenger"), hiddenInMenus(ScavengerHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "profit"), hiddenInMenus(ProfitHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "rng"), hiddenInMenus(com.nucleus.client.runs.RngHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "run_goal"), hiddenInMenus(com.nucleus.client.runs.RunGoal.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "terror-stacks"), hiddenInMenus(TerrorStacksHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "rngdle"), hiddenInMenus(RngdleHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "alerts"), hiddenInMenus(AlertHud.INSTANCE));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "dye"), DyeHud.INSTANCE);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NucleusMod.MOD_ID, "bal-pet"), BalPetDrop.INSTANCE);

		WaypointRenderer.register();
		HideBundleBox.register();
		NpcHighlightRenderer.register();
		DivanChestRenderer.register();

		ModCommands.register();
	}

	/** Per-lobby state: wiped on both join and disconnect. */
	private static void resetLobbyState() {
		HollowsDetector.reset();
		BadLobbyAlert.onLeaveLobby();
		LobbyDay.reset();
		Waypoints.clear();
		WorldChangeWatcher.onLeave();
		JackpotDetector.reset();
		JackpotAnimation.stop();
		TerrorStacks.reset();
		BalTimer.reset();
		BalWatch.resetLobby();
		SpeedrunManager.onLeave();
		Scavenger.onLeave();
		PetAlert.resetLobby();
		NpcMarkers.clear();
		NpcTradeWatch.reset();
		DyeCelebration.reset();
		DivanDetectorSolver.onLeave();
		RngdleGame.onLeave();
	}

	/**
	 * Single choke point for game chat: the packet mixin (pre-filter) and the
	 * Fabric event (normal path) both land here. Same text twice within half
	 * a second is the same server line seen twice — process once so counters
	 * (placements) and sounds never double-fire.
	 */
	private static String lastDispatched = "";
	private static long lastDispatchedAt = 0L;

	public static void dispatchGameMessage(String text) {
		if (text == null) {
			return;
		}
		long now = System.currentTimeMillis();
		synchronized (NucleusClient.class) {
			if (text.equals(lastDispatched) && now - lastDispatchedAt < 500L) {
				return;
			}
			lastDispatched = text;
			lastDispatchedAt = now;
		}
		// One guard per handler: a failure in one (say the speedrun split)
		// must never swallow the others (the objective sounds after it).
		guarded("BalTimer", () -> BalTimer.onGameMessage(text));
		guarded("BalWatch", () -> BalWatch.onGameMessage(text));
		guarded("BadLobbyAlert", () -> BadLobbyAlert.onGameMessage(text));
		guarded("JackpotDetector", () -> JackpotDetector.onGameMessage(text));
		guarded("SpeedrunManager", () -> SpeedrunManager.onGameMessage(text));
		guarded("Achievements", () -> Achievements.onGameMessage(text));
		guarded("CrystalTracker", () -> CrystalTracker.onGameMessage(text));
		guarded("ObjectiveSounds", () -> ObjectiveSounds.onGameMessage(text));
		guarded("DivanDetectorSolver", () -> DivanDetectorSolver.onGameMessage(text));
		guarded("PetAlert", () -> PetAlert.onGameMessage(text));
	}

	private static void guarded(String name, Runnable handler) {
		try {
			handler.run();
		} catch (Exception e) {
			NucleusMod.LOGGER.warn("{} chat handler failed", name, e);
		}
	}

	private void onTick(Minecraft client) {
		NucleusMod.SPEEDRUN.flushRuns(false);
		SkyBlockDetector.tick(client);
		HollowsDetector.tick(client);
		LobbyDay.tick(client);
		BadLobbyAlert.tick(client);
		ModKeybinds.tick(client);
		WorldChangeWatcher.tick(client);
		BalTimer.tick(client);
		BalWatch.tick(client);
		JackpotAnimation.tick(client);
		ItemPopup.tick();
		SpeedrunManager.tick(client);
		Scavenger.tick(client);
		RngdleGame.pollSets();
		RngdleGame.tick();
		PetAlert.tick(client);
		Achievements.tick(client);
		NpcHighlight.tick(client);
		TempleAutoPlace.tick(client);
		NpcTradeWatch.tick(client);
		DivanDetectorSolver.tick(client);
		com.nucleus.client.divan.DetectorMute.tick(client);
		com.nucleus.client.runs.RngMeter.tick(client);
		// No outside-GUI text besides waypoints + timers + jackpot by design.
	}
}
