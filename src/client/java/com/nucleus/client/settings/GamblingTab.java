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
import com.nucleus.NucleusConfig;
import com.nucleus.NucleusMod;
import com.nucleus.client.ModChat;
import com.nucleus.client.ModKeybinds;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.jackpot.JackpotPreview;
import com.nucleus.client.jackpot.WheelStatsScreen;
import com.nucleus.client.ui.IntSlider;
import com.nucleus.client.ui.UiKit;

/**
 * Section builder for the Jackpot wheel. One layer of the {@link SettingsScreen}
 * chain: SettingsTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- SettingsScreen (navigation, input, saving).
 */
public abstract class GamblingTab extends FeaturesTab {
	boolean listeningForQuickSpinKey = false;
	Button quickSpinKeyButton;

	protected GamblingTab(Component title) {
		super(title);
	}

	/** Jackpot wheel tab, "Jackpot wheel" (its sounds and sound packs too). */
	int buildWheelSection(int cx, int y) {
		int rowH = 22;

		// --- Gambling ---
		catGamblingY = y;
		y += 14;

		UiKit.NToggle gamblingBox = UiKit.NToggle.builder(Component.literal("Jackpot wheel"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.jackpotEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.jackpotEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(gamblingBox, "When a run's loot has a rare drop, a casino\nwheel spins and lands on it, then shows\nits price. Just a show: the loot is the same.");
		addRenderableWidget(gamblingBox);
		y += rowH;

		quickSpinKeyButton = UiKit.NButton.create(quickSpinKeyLabel(), btn -> {
			listeningForKey = false;
			listeningForCustomKey = false;
			listeningForRemoveLastKey = false;
			listeningForQuickSpinKey = true;
			btn.setMessage(quickSpinKeyLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(quickSpinKeyButton, "Press while the wheel is spinning to jump it\nto its last second. Esc cancels rebinding.");
		addRenderableWidget(quickSpinKeyButton);
		y += rowH;

		IntSlider speedEarlySlider = new IntSlider(cx - 150, y, 300, "Intro speed",
			50, 200, NucleusMod.CONFIG.jackpotSpeedEarlyPct, "%", v -> NucleusMod.CONFIG.jackpotSpeedEarlyPct = v);
		tip(speedEarlySlider, "Speed of the feature text, spin-power\nand luck stages. Higher is faster.\n100% is normal speed.");
		addRenderableWidget(speedEarlySlider);
		y += rowH;

		IntSlider speedWheelSlider = new IntSlider(cx - 150, y, 300, "Wheel spin speed",
			50, 200, NucleusMod.CONFIG.jackpotSpeedWheelPct, "%", v -> NucleusMod.CONFIG.jackpotSpeedWheelPct = v);
		tip(speedWheelSlider, "Speed of the wheel spin.\nHigher is faster.\n100% is normal speed.");
		addRenderableWidget(speedWheelSlider);
		y += rowH;

		IntSlider speedCelebSlider = new IntSlider(cx - 150, y, 300, "Celebration speed",
			50, 200, NucleusMod.CONFIG.jackpotSpeedCelebPct, "%", v -> NucleusMod.CONFIG.jackpotSpeedCelebPct = v);
		tip(speedCelebSlider, "Speed of the celebration screen.\nHigher is faster.\n100% is normal speed.");
		addRenderableWidget(speedCelebSlider);
		y += rowH;

		UiKit.NToggle shortRevealBox = UiKit.NToggle.builder(Component.literal("Short reveal"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.jackpotShortReveal)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.jackpotShortReveal = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(shortRevealBox, "Ends the celebration about a second after\nthe coin counter locks, for back-to-back runs.\nThe quick-spin hotkey also skips the reveal.");
		addRenderableWidget(shortRevealBox);
		y += rowH;

		dropdownButton(cx - 150, y, 300, "testDrop", Component.literal(
			"Test spin drop: " + JackpotPreview.previewLabel(NucleusMod.CONFIG.jackpotPreview)),
			"Which drop the test animation shows.\nRandom gambles like the real thing.");
		y += rowH;
		java.util.List<Choice> drops = new java.util.ArrayList<>();
		for (String id : JackpotPreview.PREVIEW_OPTIONS) {
			drops.add(new Choice(id, JackpotPreview.previewLabel(id)));
		}
		y = dropdownList(cx, y, "testDrop", drops, NucleusMod.CONFIG.jackpotPreview, v -> NucleusMod.CONFIG.jackpotPreview = v);

		Button testButton = UiKit.NButton.create(Component.literal("Test spin"), btn -> {
			// Out of the config first so the stage has the full screen.
			Minecraft.getInstance().gui.setScreen(null);
			JackpotAnimation.DropType shown =
				JackpotPreview.startPreview(NucleusMod.CONFIG.jackpotPreview);
			ModChat.chat(Minecraft.getInstance(), Component.literal(
				"§b[NUT] §7Spinning the wheel (" + shown.displayName + ")..."));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(testButton, "Spin the wheel once to try it.\nTest spins don't count in Wheel stats.");
		addRenderableWidget(testButton);
		y += rowH;

		Button statsButton = UiKit.NButton.create(Component.literal("Wheel stats..."),
			btn -> WheelStatsScreen.open(this)).pos(cx - 150, y).size(300, 20).build();
		tip(statsButton, "Every real spin: totals, biggest win,\nspins per drop and the latest spins.\nAlso: /nut wheelstats");
		addRenderableWidget(statsButton);
		y += rowH;

		// Odds presets: fill the five 1-in-N fields below in one click.
		int pw = 96;
		addPreset(cx - 150, y, pw, "Default odds", "The odds the mod ships with:\nJaderald 1/3, Fragment 1/8, Mixture 1/3,\nFlawless and Pearl every time.",
			new NucleusConfig());
		addPreset(cx - 150 + pw + 6, y, pw, "Rare drops only", "Only Divan's Alloy, Quick Claw and Jade Dye\nspin the wheel (common loot: 1 in 1,000,000).",
			1_000_000);
		addPreset(cx - 150 + 2 * (pw + 6), y, pw, "Every drop", "Every Jaderald, Fragment, Mixture, Flawless\ngem and Pearl spins the wheel.", 1);
		y += rowH;

		y += 16; // room for the odds labels above the fields (label sits 12px above box)
		oddsJaderaldBox = oddsBox(cx - 150, y, NucleusMod.CONFIG.jackpotOddsJaderald, "How often a Jaderald spins the wheel:\n1 in N of them (1 = every time).");
		oddsFragmentBox = oddsBox(cx + 5, y, NucleusMod.CONFIG.jackpotOddsFragment, "How often a Divan Fragment spins the wheel:\n1 in N of them (1 = every time).");
		y += rowH;
		y += 16; // labels for the second row sit clear of the first boxes
		oddsMixtureBox = oddsBox(cx - 150, y, NucleusMod.CONFIG.jackpotOddsMixture, "How often a Gemstone Mixture spins the wheel:\n1 in N of them (1 = every time).");
		oddsFlawlessBox = oddsBox(cx + 5, y, NucleusMod.CONFIG.jackpotOddsFlawless, "How often a Flawless Gemstone spins the wheel:\n1 in N of them (1 = every time).");
		y += rowH;
		y += 16;
		oddsPearlBox = oddsBox(cx - 150, y, NucleusMod.CONFIG.jackpotOddsPearl,
			"How often a Precious Pearl spins the wheel:\n1 in N of them (1 = every time, the default).");
		y += rowH;

		IntSlider zoomSlider = new IntSlider(cx - 150, y, 300, "Landing zoom",
			0, 100, NucleusMod.CONFIG.jackpotZoomPct, "%", v -> NucleusMod.CONFIG.jackpotZoomPct = v);
		tip(zoomSlider, "How hard the camera pushes in at the landing.\n0% turns the zoom off.");
		addRenderableWidget(zoomSlider);
		y += rowH;

		UiKit.NToggle hideBundleBox = UiKit.NToggle.builder(Component.literal("Cover the loot bundle"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideBundle)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideBundle = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(hideBundleBox, "Puts a black box over the loot bundle at the\nNucleus while the wheel spins, so the result\nstays a surprise until the reveal.");
		addRenderableWidget(hideBundleBox);
		y += rowH;
		y = buildBalPetRow(cx, y);

		subLabel(y, "Look");
		y += 13;
		y = buildWheelThemeRows(cx, y);

		subLabel(y, "Sound");
		y += 13;
		IntSlider gamblingVolumeSlider = new IntSlider(cx - 150, y, 300, "Jackpot wheel volume", 0, 200,
			NucleusMod.CONFIG.jackpotVolume, "%", v -> NucleusMod.CONFIG.jackpotVolume = v);
		tip(gamblingVolumeSlider, "How loud the wheel's sounds play.\nWith \"Ignore Minecraft volume sliders\" ON\n(Look, Extras), MC sliders are ignored.");
		addRenderableWidget(gamblingVolumeSlider);
		y += rowH + 4;
		y = buildSoundPackRows(cx, y);
		return y + 4;
	}

	/** One odds preset button: sets all five common-loot odds to {@code oneIn}. */
	void addPreset(int x, int y, int w, String label, String tipText, int oneIn) {
		addPreset(x, y, w, label, tipText, new int[] { oneIn, oneIn, oneIn, oneIn, oneIn });
	}

	/** One odds preset button with the default odds of {@code defaults}. */
	void addPreset(int x, int y, int w, String label, String tipText, NucleusConfig defaults) {
		addPreset(x, y, w, label, tipText, new int[] { defaults.jackpotOddsJaderald, defaults.jackpotOddsFragment,
			defaults.jackpotOddsMixture, defaults.jackpotOddsFlawless, defaults.jackpotOddsPearl });
	}

	/** Odds order: Jaderald, Fragment, Mixture, Flawless, Pearl. */
	void addPreset(int x, int y, int w, String label, String tipText, int[] odds) {
		Button b = UiKit.NButton.create(Component.literal(label), btn -> {
			NucleusMod.CONFIG.jackpotOddsJaderald = odds[0];
			NucleusMod.CONFIG.jackpotOddsFragment = odds[1];
			NucleusMod.CONFIG.jackpotOddsMixture = odds[2];
			NucleusMod.CONFIG.jackpotOddsFlawless = odds[3];
			NucleusMod.CONFIG.jackpotOddsPearl = odds[4];
			NucleusMod.CONFIG.save();
			EditBox[] boxes = { oddsJaderaldBox, oddsFragmentBox, oddsMixtureBox, oddsFlawlessBox, oddsPearlBox };
			for (int i = 0; i < boxes.length; i++) {
				if (boxes[i] != null) {
					boxes[i].setValue(String.valueOf(odds[i]));
				}
			}
		}).pos(x, y).size(w, 20).build();
		tip(b, tipText);
		addRenderableWidget(b);
	}

	/** Numeric 1-in-N field for one consolation lottery. */
	EditBox oddsBox(int x, int y, int initial, String tipText) {
		EditBox box = new UiKit.NEditBox(this.font, x, y, 145, 18, Component.literal("1 in N"));
		box.setMaxLength(7);
		box.setValue(String.valueOf(initial));
		box.setHint(Component.literal("e.g. 13"));
		tip(box, tipText);
		addRenderableWidget(box);
		return box;
	}

	Component quickSpinKeyLabel() {
		if (listeningForQuickSpinKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Quick-spin hotkey: ").append(ModKeybinds.quickSpinBoundKeyLabel());
	}


	/**
	 * The wheel's own theme (rim, pegs and glow): the menu theme by
	 * default, or any unlocked theme. Locked ones show their unlock share.
	 */
	int buildWheelThemeRows(int cx, int y) {
		String cur = NucleusMod.CONFIG.wheelTheme == null ? "" : NucleusMod.CONFIG.wheelTheme;
		com.nucleus.client.ui.MenuTheme.Theme shown = com.nucleus.client.ui.MenuTheme.wheelTheme();
		String label = cur.isEmpty() ? "Wheel theme: same as menu (" + shown.name() + ")" : "Wheel theme: " + shown.name();
		dropdownButton(cx - 150, y, 300, "wheelTheme", Component.literal(label),
			"The wheel's rim, pegs, glow and background in a theme's colours. The slices keep theirs, so every drop still reads the same. Same as menu follows the theme picked on the Themes page.");
		y += 22;
		java.util.List<Choice> choices = new java.util.ArrayList<>();
		choices.add(new Choice("", Component.literal("Same as menu"), "Follow the menu theme."));
		int pct = com.nucleus.client.ui.MenuTheme.achievementPct();
		for (com.nucleus.client.ui.MenuTheme.Theme th : com.nucleus.client.ui.MenuTheme.THEMES) {
			boolean open = com.nucleus.client.ui.MenuTheme.unlocked(th);
			Component name = open ? Component.literal(th.name())
				: Component.literal(th.name() + " (" + th.unlockPct() + "%)").withColor(0x777777);
			choices.add(new Choice(th.id(), name, open ? th.desc()
				: "Unlocks at " + th.unlockPct() + "% of achievements (you have " + pct + "%)."));
		}
		y = dropdownList(cx, y, "wheelTheme", choices, cur, v -> {
			for (com.nucleus.client.ui.MenuTheme.Theme th : com.nucleus.client.ui.MenuTheme.THEMES) {
				if (th.id().equals(v) && !com.nucleus.client.ui.MenuTheme.unlocked(th)) {
					return; // locked: keep the old choice
				}
			}
			NucleusMod.CONFIG.wheelTheme = v;
			com.nucleus.client.jackpot.WheelSkin.prepare();
		});
		return y + 4;
	}
}
