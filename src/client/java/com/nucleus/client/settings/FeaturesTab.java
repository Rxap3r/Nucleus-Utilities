package com.nucleus.client.settings;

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
import com.nucleus.client.ui.MenuTheme;
import com.nucleus.client.ModChat;
import com.nucleus.client.bal.BalPetDrop;
import com.nucleus.client.divan.DivanDetectorSolver;
import com.nucleus.client.hollows.BadLobbyAlert;
import com.nucleus.client.hollows.NpcMarkers;
import com.nucleus.client.jackpot.SoundPack;
import com.nucleus.client.rngdle.RngdleBestScreen;
import com.nucleus.client.runs.ConfirmResetScreen;
import com.nucleus.client.ui.IntSlider;
import com.nucleus.client.ui.MenuSeason;
import com.nucleus.client.ui.UiKit;

/**
 * Features tab of the config menu. One layer of the {@link SettingsScreen}
 * chain: SettingsTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- SettingsScreen (navigation, input, saving).
 */
public abstract class FeaturesTab extends WaypointsTab {
	/** Misc: where the Themes label sits, and each theme button's colours (for its swatch). */
	int themesLabelY = -1;
	final java.util.Map<Button, MenuTheme.Theme> themeSwatches = new java.util.IdentityHashMap<>();
	int soundPacksLabelY = -1;

	protected FeaturesTab(Component title) {
		super(title);
	}

	void buildFeaturesTab(int cx, int startY) {
		int y = startY;
		int rowH = 22;

		// --- Mines of Divan (tool solver + tools tracker) ---
		catMinesY = y;
		y += 14;

		UiKit.NToggle divanChestBox = UiKit.NToggle.builder(Component.literal("Divan chest locator"), this.font)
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

		UiKit.NToggle divanTextBox = UiKit.NToggle.builder(Component.literal("Chest distance text"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanChestText)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanChestText = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanTextBox, "Show distance labels on chests.");
		addRenderableWidget(divanTextBox);
		y += rowH;

		UiKit.NToggle divanMuteBox = UiKit.NToggle.builder(Component.literal("Mute metal detector"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanMuteDetector)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanMuteDetector = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanMuteBox, "Silences the detector harp ding\nwhile the detector is held.");
		addRenderableWidget(divanMuteBox);
		y += rowH;

		UiKit.NToggle scavengerBox = UiKit.NToggle.builder(Component.literal("Scavenger tracker"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.scavengerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.scavengerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(scavengerBox, "Tracks your mines of divan's tool farming performence");
		addRenderableWidget(scavengerBox);
		y += rowH;

		Button trackRateButton = UiKit.NButton.create(trackRateLabel(), btn -> {
			boolean next = !NucleusMod.CONFIG.scavengerSetsPerHour;
			NucleusMod.CONFIG.scavengerSetsPerHour = next;
			NucleusMod.CONFIG.save();
			btn.setMessage(trackRateLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(trackRateButton, "Tracker rate line counts tools or full sets per hour.");
		addRenderableWidget(trackRateButton);
		y += rowH;

		UiKit.NToggle rngdleBox = UiKit.NToggle.builder(Component.literal("RNGdle"), this.font)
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
			UiKit.NToggle rngdleDescBox = UiKit.NToggle.builder(Component.literal("RNGdle badge descriptions"), this.font)
				.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleShowDescriptions)
				.onValueChange((box, val) -> {
					NucleusMod.CONFIG.rngdleShowDescriptions = val;
					NucleusMod.CONFIG.save();
				}).build();
			tip(rngdleDescBox, "Shows a short description under\neach badge on the RNGdle card.");
			addRenderableWidget(rngdleDescBox);
			y += rowH;

			UiKit.NToggle rngdleShotBox = UiKit.NToggle.builder(Component.literal("RNGdle screenshot mythics"), this.font)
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
			Button rngdleBestButton = UiKit.NButton.create(Component.literal("View best rolls"),
				btn -> RngdleBestScreen.open(this))
				.pos(cx - 150, y).size(300, 20).build();
			tip(rngdleBestButton, "Top 100 RNGdle rolls with\nbadge breakdowns.");
			addRenderableWidget(rngdleBestButton);
			y += rowH;
		}

		divanChestColorButton = UiKit.NButton.create(divanChestColorLabel(NucleusMod.CONFIG.divanChestColor),
			btn -> cycleDivanChestColor())
			.pos(cx - 150, y).size(300, 20).build();
		tip(divanChestColorButton, "Change the chest box color.");
		addRenderableWidget(divanChestColorButton);
		y += rowH;

		// --- Alerts ---
		catAlertsY = y;
		y += 14;

		UiKit.NToggle petAlertBox = UiKit.NToggle.builder(Component.literal("Wrong pet alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.petAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.petAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(petAlertBox, "Warns you when you're using the wrong pet, *Requires the Pet tab widget to work!");
		addRenderableWidget(petAlertBox);
		y += rowH;

		UiKit.NToggle lowToolsBox = UiKit.NToggle.builder(Component.literal("Low tools alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lowToolsAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lowToolsAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lowToolsBox, "Warns when you're low or out\nof scavenged tools.");
		addRenderableWidget(lowToolsBox);
		y += rowH;

		UiKit.NToggle badLobbyBox = UiKit.NToggle.builder(Component.literal("Bad lobby alert"), this.font)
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

		UiKit.NToggle mobBox = UiKit.NToggle.builder(Component.literal("Highlight NPC's"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.mobHighlightEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.mobHighlightEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(mobBox, "Highlights NPC's u give stuff to in Nucleus Runs.\nBoxes hide behind blocks (rule-safe).");
		addRenderableWidget(mobBox);
		y += rowH;

		Button mobClearButton = UiKit.NButton.create(Component.literal("Clear markers"), btn -> {
			NpcMarkers.clear();
			ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §7Mob markers cleared."));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(mobClearButton, "Forget every recorded mob spot.");
		addRenderableWidget(mobClearButton);
		y += rowH;

		// --- Trackers and texts ---
		catBalY = y;
		y += 14;

		UiKit.NToggle lobbyDayBox = UiKit.NToggle.builder(Component.literal("Lobby day display"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lobbyDayEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lobbyDayEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lobbyDayBox, "Show the lobby day and time.");
		addRenderableWidget(lobbyDayBox);
		y += rowH;

		UiKit.NToggle profitHudBox = UiKit.NToggle.builder(Component.literal("Profit HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.profitHudEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.profitHudEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(profitHudBox, "Session profit, runs and profit per hour\nin the Crystal Hollows. A session starts\nwith the game; /nut profit reset starts a new one.");
		addRenderableWidget(profitHudBox);
		y += rowH;

		UiKit.NToggle balTimerBox = UiKit.NToggle.builder(Component.literal("Bal timer"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balTimerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balTimerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balTimerBox, "Countdown to the next Bal respawn.");
		addRenderableWidget(balTimerBox);
		UiKit.NToggle balDetectorBox = UiKit.NToggle.builder(Component.literal("Bal Detector"), this.font)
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

		UiKit.NToggle balPetBox = UiKit.NToggle.builder(Component.literal("Bal pet drop animation"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balPetAnimEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balPetAnimEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balPetBox, "Quick pop showing the rarity\nwhen you get a Bal pet drop.");
		addRenderableWidget(balPetBox);
		Button balPetTest = UiKit.NButton.create(Component.literal("Test"), btn -> {
			BalPetDrop.reset();
			BalPetDrop.start(Math.random() < 0.5);
			this.onClose();
		}).pos(cx + 5, y).size(145, 20).build();
		tip(balPetTest, "Preview the Bal pet drop animation.");
		addRenderableWidget(balPetTest);
		y += rowH;

		UiKit.NToggle terrorStacksBox = UiKit.NToggle.builder(Component.literal("Terror stacks overlay"), this.font)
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

		UiKit.NToggle safeBox = UiKit.NToggle.builder(Component.literal("Safe mode"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.safeMode)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.safeMode = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(safeBox, "Blocks every /warp except /warp nucleus|cn.\nToggle with /nut safe.");
		addRenderableWidget(safeBox);
		y += rowH;

		UiKit.NToggle autoSafeBox = UiKit.NToggle.builder(Component.literal("Auto safe mode"), this.font)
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

		UiKit.NToggle reap3rEnabledBox = UiKit.NToggle.builder(Component.literal("Mod enabled"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.reap3rEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.reap3rEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(reap3rEnabledBox, "Master switch for the whole mod.");
		addRenderableWidget(reap3rEnabledBox);
		y += rowH;

		UiKit.NToggle quietBox = UiKit.NToggle.builder(Component.literal("Don't send chat messages"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.quietChat)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.quietChat = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(quietBox, "Stops the mod sending chat messages.");
		addRenderableWidget(quietBox);
		y += rowH;

		UiKit.NToggle tipsBox = UiKit.NToggle.builder(Component.literal("Show tips"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showTips)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showTips = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(tipsBox, "A random tip under this menu each time you open it.");
		addRenderableWidget(tipsBox);
		y += rowH;

		Button resetButton = UiKit.NButton.create(Component.literal("Reset to defaults"), btn ->
			ConfirmResetScreen.open(this)).pos(cx - 155, y).size(150, 20).build();
		tip(resetButton, "Restore default settings.");
		addRenderableWidget(resetButton);
		Button resetAchButton = UiKit.NButton.create(Component.literal("Reset achievements"), btn ->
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
		int pct = MenuTheme.achievementPct();
		MenuTheme.Theme active = MenuTheme.current();
		for (MenuTheme.Theme th : MenuTheme.THEMES) {
			final MenuTheme.Theme theme = th;
			boolean open = MenuTheme.unlocked(th);
			String label = th.name() + (th == active ? "  \u2714" : open ? "" : "  \u00a78" + th.unlockPct() + "%");
			UiKit.NButton b = UiKit.NButton.create(Component.literal(label), btn -> {
				MenuTheme.select(theme);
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

		UiKit.NToggle seasonBox = UiKit.NToggle.builder(Component.literal("Seasonal effects"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.seasonalEffects)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.seasonalEffects = val;
				NucleusMod.CONFIG.save();
			}).build();
		MenuSeason.Season today = MenuSeason.today();
		StringBuilder seasonTip = new StringBuilder("Little extras on top of any theme, by date:");
		for (MenuSeason.Season se : MenuSeason.Season.values()) {
			if (se != MenuSeason.Season.NONE) {
				seasonTip.append("\n").append(se == today ? "\u00a7a\u25b6 " : "\u00a77  ").append(se.label)
					.append(": \u00a78").append(se.desc);
			}
		}
		seasonTip.append("\n\u00a7r").append(today == MenuSeason.Season.NONE ? "Nothing on right now."
			: "Now: " + today.label);
		tip(seasonBox, seasonTip.toString());
		addRenderableWidget(seasonBox);
		y += rowH + 6;

		UiKit.NToggle wheelFxBox = UiKit.NToggle.builder(Component.literal("Themed gambling visuals"), this.font)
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
		SoundPack.Pack activePack = SoundPack.current();
		for (SoundPack.Pack pk : SoundPack.PACKS) {
			final SoundPack.Pack pack = pk;
			boolean open = SoundPack.unlocked(pk);
			String label = pk.name() + (pk == activePack ? "  \u2714" : open ? "" : "  \u00a78" + pk.unlockPct() + "%");
			UiKit.NButton b = UiKit.NButton.create(Component.literal(label), btn -> {
				SoundPack.select(pack);
				SoundPack.preview(pack);
				rebuildWidgets();
			}).pos(cx - 150, y).size(300, 20).accent(SoundPack.accent(pk)).build();
			b.selected(pk == activePack);
			b.active = open;
			tip(b, pk.desc() + (open ? "\nClick to use it (plays a short preview)." : "\nUnlocks at " + pk.unlockPct()
				+ "% of achievements (you have " + MenuTheme.achievementPct() + "%)."));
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
