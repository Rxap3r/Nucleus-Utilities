package com.nucleus.client;

import com.nucleus.NucleusLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import com.nucleus.NucleusMod;

/**
 * Features tab of the config menu. One layer of the {@link Reap3rScreen}
 * chain: Reap3rTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- Reap3rScreen (navigation, input, saving).
 */
public abstract class Reap3rFeaturesTab extends Reap3rWaypointsTab {
	/** Misc: where the Themes label sits, and each theme button's colours (for its swatch). */
	int themesLabelY = -1;
	final java.util.Map<Button, NucleusTheme.Theme> themeSwatches = new java.util.IdentityHashMap<>();
	int soundPacksLabelY = -1;

	protected Reap3rFeaturesTab(Component title) {
		super(title);
	}

	void buildFeaturesTab(int cx, int startY) {
		int y = startY;
		int rowH = 22;

		// --- Mines of Divan (tool solver + tools tracker) ---
		catMinesY = y;
		y += 14;

		NucleusUi.NToggle divanChestBox = NucleusUi.NToggle.builder(Component.literal("Divan chest locator"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanChestEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanChestEnabled = val;
				if (!val) {
					DivanDetectorSolver.clearSpots();
				}
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanChestBox, "Does math to find the position\nof MoD treasure chests!\nNo tracer, hides behind blocks (rule-safe).");
		addRenderableWidget(divanChestBox);
		y += rowH;

		NucleusUi.NToggle divanTextBox = NucleusUi.NToggle.builder(Component.literal("Chest distance text"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanChestText)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanChestText = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanTextBox, "Show distance labels on chests.");
		addRenderableWidget(divanTextBox);
		y += rowH;

		NucleusUi.NToggle divanMuteBox = NucleusUi.NToggle.builder(Component.literal("Mute metal detector"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanMuteDetector)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanMuteDetector = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanMuteBox, "Silences the detector harp ding\nwhile the detector is held.");
		addRenderableWidget(divanMuteBox);
		y += rowH;

		NucleusUi.NToggle scavengerBox = NucleusUi.NToggle.builder(Component.literal("Scavenger tracker"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.scavengerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.scavengerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(scavengerBox, "Tracks your mines of divan's tool farming performence");
		addRenderableWidget(scavengerBox);
		y += rowH;

		Button trackRateButton = NucleusUi.NButton.create(trackRateLabel(), btn -> {
			boolean next = !NucleusMod.CONFIG.scavengerSetsPerHour;
			NucleusMod.CONFIG.scavengerSetsPerHour = next;
			NucleusMod.CONFIG.save();
			btn.setMessage(trackRateLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(trackRateButton, "Tracker rate line counts tools or full sets per hour.");
		addRenderableWidget(trackRateButton);
		y += rowH;

		NucleusUi.NToggle rngdleBox = NucleusUi.NToggle.builder(Component.literal("RNGdle"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.rngdleEnabled = val;
				NucleusMod.CONFIG.save();
				rebuildWidgets();
			}).build();
		tip(rngdleBox, "Get a dopamine rush every 3 sets of tools\nto make tool grinding actually enjoyable!");
		addRenderableWidget(rngdleBox);
		y += rowH;

		if (NucleusMod.CONFIG.rngdleEnabled) {
			NucleusUi.NToggle rngdleDescBox = NucleusUi.NToggle.builder(Component.literal("RNGdle badge descriptions"), this.font)
				.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleShowDescriptions)
				.onValueChange((box, val) -> {
					NucleusMod.CONFIG.rngdleShowDescriptions = val;
					NucleusMod.CONFIG.save();
				}).build();
			tip(rngdleDescBox, "Shows a short description under\neach badge on the RNGdle card.");
			addRenderableWidget(rngdleDescBox);
			y += rowH;

			NucleusUi.NToggle rngdleShotBox = NucleusUi.NToggle.builder(Component.literal("RNGdle screenshot mythics"), this.font)
				.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleAutoScreenshot)
				.onValueChange((box, val) -> {
					NucleusMod.CONFIG.rngdleAutoScreenshot = val;
					NucleusMod.CONFIG.save();
				}).build();
			tip(rngdleShotBox, "Saves a screenshot on top 1%\n(Mythic) RNGdle rolls.");
			addRenderableWidget(rngdleShotBox);
			y += rowH;
		}

		// Best-rolls board, opened from here (only when enabled).
		if (NucleusMod.CONFIG.rngdleEnabled) {
			Button rngdleBestButton = NucleusUi.NButton.create(Component.literal("View best rolls"),
				btn -> RngdleBestScreen.open(this))
				.pos(cx - 150, y).size(300, 20).build();
			tip(rngdleBestButton, "Top 100 RNGdle rolls with\nbadge breakdowns.");
			addRenderableWidget(rngdleBestButton);
			y += rowH;
		}

		divanChestColorButton = NucleusUi.NButton.create(divanChestColorLabel(NucleusMod.CONFIG.divanChestColor),
			btn -> cycleDivanChestColor())
			.pos(cx - 150, y).size(300, 20).build();
		tip(divanChestColorButton, "Change the chest box color.");
		addRenderableWidget(divanChestColorButton);
		y += rowH;

		// --- Alerts ---
		catAlertsY = y;
		y += 14;

		NucleusUi.NToggle petAlertBox = NucleusUi.NToggle.builder(Component.literal("Wrong pet alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.petAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.petAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(petAlertBox, "Warns you when you're using the wrong pet, *Requires the Pet tab widget to work!");
		addRenderableWidget(petAlertBox);
		y += rowH;

		NucleusUi.NToggle lowToolsBox = NucleusUi.NToggle.builder(Component.literal("Low tools alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lowToolsAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lowToolsAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lowToolsBox, "Warns when you're low or out\nof scavenged tools.");
		addRenderableWidget(lowToolsBox);
		y += rowH;

		NucleusUi.NToggle badLobbyBox = NucleusUi.NToggle.builder(Component.literal("Bad lobby alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.badLobbyAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.badLobbyAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(badLobbyBox, "Warns when you warp into a Hollows lobby you were\nalready in, or one over 14 days old (day "
			+ BadLobbyAlert.OLD_DAY + "+).");
		addRenderableWidget(badLobbyBox);
		y += rowH;

		// --- Mob highlights ---
		catMobsY = y;
		y += 14;

		NucleusUi.NToggle mobBox = NucleusUi.NToggle.builder(Component.literal("Highlight NPC's"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.mobHighlightEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.mobHighlightEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(mobBox, "Highlights NPC's u give stuff to in Nucleus Runs.\nBoxes hide behind blocks (rule-safe).");
		addRenderableWidget(mobBox);
		y += rowH;

		Button mobClearButton = NucleusUi.NButton.create(Component.literal("Clear markers"), btn -> {
			MobMarkers.clear();
			Reap3rChat.chat(Minecraft.getInstance(), Component.literal("§b[RNU] §7Mob markers cleared."));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(mobClearButton, "Forget every recorded mob spot.");
		addRenderableWidget(mobClearButton);
		y += rowH;

		// --- Trackers and texts ---
		catBalY = y;
		y += 14;

		NucleusUi.NToggle lobbyDayBox = NucleusUi.NToggle.builder(Component.literal("Lobby day display"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lobbyDayEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lobbyDayEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lobbyDayBox, "Show the lobby day and time.");
		addRenderableWidget(lobbyDayBox);
		y += rowH;

		NucleusUi.NToggle profitHudBox = NucleusUi.NToggle.builder(Component.literal("Profit HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.profitHudEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.profitHudEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(profitHudBox, "Session profit, runs and profit per hour\nin the Crystal Hollows. A session starts\nwith the game; /reap3r profit reset starts a new one.");
		addRenderableWidget(profitHudBox);
		y += rowH;

		NucleusUi.NToggle balTimerBox = NucleusUi.NToggle.builder(Component.literal("Bal timer"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balTimerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balTimerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balTimerBox, "Countdown to the next Bal respawn.");
		addRenderableWidget(balTimerBox);
		NucleusUi.NToggle balDetectorBox = NucleusUi.NToggle.builder(Component.literal("Bal Detector"), this.font)
			.pos(cx + 5, y).selected(NucleusMod.CONFIG.balDetectorEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balDetectorEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balDetectorBox, (Component.literal(
			"A Bal detector that shows you extra information about the state of Bal. ")
			.append(Component.literal("WARNING : This could maybe be seen as an unfair advantage.").withColor(0xFF5555))));
		addRenderableWidget(balDetectorBox);
		y += rowH;

		NucleusUi.NToggle balPetBox = NucleusUi.NToggle.builder(Component.literal("Bal pet drop animation"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balPetAnimEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balPetAnimEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balPetBox, "Quick pop showing the rarity\nwhen you get a Bal pet drop.");
		addRenderableWidget(balPetBox);
		Button balPetTest = NucleusUi.NButton.create(Component.literal("Test"), btn -> {
			BalPetDrop.reset();
			BalPetDrop.start(Math.random() < 0.5);
			this.onClose();
		}).pos(cx + 5, y).size(145, 20).build();
		tip(balPetTest, "Preview the Bal pet drop animation.");
		addRenderableWidget(balPetTest);
		y += rowH;

		NucleusUi.NToggle terrorStacksBox = NucleusUi.NToggle.builder(Component.literal("Terror stacks overlay"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.terrorStacksEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.terrorStacksEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(terrorStacksBox, "Shows your Terror (Hydra Strike)\narmor stacks from the action bar.");
		addRenderableWidget(terrorStacksBox);
		y += rowH;

		IntSlider timerBgSlider = new IntSlider(cx - 150, y, 300, "Timer background", 0, 100,
			NucleusMod.CONFIG.timerBg, "%", v -> NucleusMod.CONFIG.timerBg = v);
		tip(timerBgSlider, "Background shade behind timer text.");
		addRenderableWidget(timerBgSlider);
		y += rowH;

		// --- Safe mode ---
		catSafeY = y;
		y += 14;

		NucleusUi.NToggle safeBox = NucleusUi.NToggle.builder(Component.literal("Safe mode"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.safeMode)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.safeMode = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(safeBox, "Blocks every /warp except /warp nucleus|cn.\nToggle with /reap3r safe.");
		addRenderableWidget(safeBox);
		y += rowH;

		NucleusUi.NToggle autoSafeBox = NucleusUi.NToggle.builder(Component.literal("Auto safe mode"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.autoSafeMode)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.autoSafeMode = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(autoSafeBox, "Turns safe mode on automatically after N\nfinished runs in the same lobby.");
		addRenderableWidget(autoSafeBox);
		y += rowH;

		IntSlider safeRunsSlider = new IntSlider(cx - 150, y, 300, "Runs in lobby",
			1, 20, NucleusMod.CONFIG.autoSafeModeRuns, v -> NucleusMod.CONFIG.autoSafeModeRuns = v);
		tip(safeRunsSlider, "Finished runs in one lobby before safe\nmode switches itself on.");
		addRenderableWidget(safeRunsSlider);
		y += rowH;

		// --- Misc ---
		catMiscY = y;
		y += 14;

		NucleusUi.NToggle reap3rEnabledBox = NucleusUi.NToggle.builder(Component.literal("Mod enabled"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.reap3rEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.reap3rEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(reap3rEnabledBox, "Master switch for the whole mod.");
		addRenderableWidget(reap3rEnabledBox);
		y += rowH;

		NucleusUi.NToggle quietBox = NucleusUi.NToggle.builder(Component.literal("Don't send chat messages"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.quietChat)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.quietChat = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(quietBox, "Stops the mod sending chat messages.");
		addRenderableWidget(quietBox);
		y += rowH;

		NucleusUi.NToggle tipsBox = NucleusUi.NToggle.builder(Component.literal("Show tips"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showTips)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showTips = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(tipsBox, "A random tip under this menu each time you open it.");
		addRenderableWidget(tipsBox);
		y += rowH;

		Button resetButton = NucleusUi.NButton.create(Component.literal("Reset to defaults"), btn ->
			ConfirmResetScreen.open(this)).pos(cx - 155, y).size(150, 20).build();
		tip(resetButton, "Restore default settings.");
		addRenderableWidget(resetButton);
		Button resetAchButton = NucleusUi.NButton.create(Component.literal("Reset achievements"), btn ->
			ConfirmResetScreen.open(this, ConfirmResetScreen.Mode.ACHIEVEMENTS)).pos(cx + 5, y).size(150, 20).build();
		tip(resetAchButton, "Lock every achievement again.");
		addRenderableWidget(resetAchButton);
		y += rowH + 4;

		// --- Themes (its own sidebar tab): unlocked by the share of achievements you have ---
		catThemesY = y;
		y += 14;
		themesLabelY = y;
		y += 13;
		themeSwatches.clear();
		int pct = NucleusTheme.achievementPct();
		NucleusTheme.Theme active = NucleusTheme.current();
		for (NucleusTheme.Theme th : NucleusTheme.THEMES) {
			final NucleusTheme.Theme theme = th;
			boolean open = NucleusTheme.unlocked(th);
			String label = th.name() + (th == active ? "  \u2714" : open ? "" : "  \u00a78" + th.unlockPct() + "%");
			NucleusUi.NButton b = NucleusUi.NButton.create(Component.literal(label), btn -> {
				NucleusTheme.select(theme);
				rebuildWidgets();
			}).pos(cx - 150, y).size(300, 20).accent(th.title()[0]).build();
			b.selected(th == active);
			b.active = open;
			tip(b, th.desc() + (open ? "" : "\nUnlocks at " + th.unlockPct() + "% of achievements (you have " + pct + "%)."));
			addRenderableWidget(b);
			themeSwatches.put(b, th);
			y += rowH;
		}
		y += 4;

		NucleusUi.NToggle seasonBox = NucleusUi.NToggle.builder(Component.literal("Seasonal effects"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.seasonalEffects)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.seasonalEffects = val;
				NucleusMod.CONFIG.save();
			}).build();
		NucleusSeason.Season today = NucleusSeason.today();
		StringBuilder seasonTip = new StringBuilder("Little extras on top of any theme, by date:");
		for (NucleusSeason.Season se : NucleusSeason.Season.values()) {
			if (se != NucleusSeason.Season.NONE) {
				seasonTip.append("\n").append(se == today ? "\u00a7a\u25b6 " : "\u00a77  ").append(se.label)
					.append(": \u00a78").append(se.desc);
			}
		}
		seasonTip.append("\n\u00a7r").append(today == NucleusSeason.Season.NONE ? "Nothing on right now."
			: "Now: " + today.label);
		tip(seasonBox, seasonTip.toString());
		addRenderableWidget(seasonBox);
		y += rowH + 6;

		NucleusUi.NToggle wheelFxBox = NucleusUi.NToggle.builder(Component.literal("Themed gambling visuals"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.themedWheelFx)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.themedWheelFx = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(wheelFxBox, "Dress the wheel animation in your theme: its colours,\ndrifting light bands, side glows and particles.\nOff: the plain dark backdrop.");
		addRenderableWidget(wheelFxBox);
		y += rowH + 6;

		// --- Gambling sound packs: same unlock shares as the themes ---
		soundPacksLabelY = y;
		y += 13;
		NucleusSoundPack.Pack activePack = NucleusSoundPack.current();
		for (NucleusSoundPack.Pack pk : NucleusSoundPack.PACKS) {
			final NucleusSoundPack.Pack pack = pk;
			boolean open = NucleusSoundPack.unlocked(pk);
			String label = pk.name() + (pk == activePack ? "  \u2714" : open ? "" : "  \u00a78" + pk.unlockPct() + "%");
			NucleusUi.NButton b = NucleusUi.NButton.create(Component.literal(label), btn -> {
				NucleusSoundPack.select(pack);
				NucleusSoundPack.preview(pack);
				rebuildWidgets();
			}).pos(cx - 150, y).size(300, 20).accent(NucleusSoundPack.accent(pk)).build();
			b.selected(pk == activePack);
			b.active = open;
			tip(b, pk.desc() + (open ? "\nClick to use it (plays a short preview)." : "\nUnlocks at " + pk.unlockPct()
				+ "% of achievements (you have " + NucleusTheme.achievementPct() + "%)."));
			addRenderableWidget(b);
			y += rowH;
		}

		finishScrollable(Tab.FEATURES, cx, y);
	}

	void cycleDivanChestColor() {
		NucleusMod.CONFIG.divanChestColor = nextColor(NucleusMod.CONFIG.divanChestColor);
		NucleusMod.CONFIG.save();
		refreshColorButtons();
	}

	static Component trackRateLabel() {
		return Component.literal("Track in: "
			+ (NucleusMod.CONFIG.scavengerSetsPerHour ? "sets of tools" : "tools"));
	}

}
