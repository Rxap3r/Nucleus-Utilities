package com.nucleus.client.settings;


import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.nucleus.NucleusLog;
import com.nucleus.NucleusConfig;
import com.nucleus.NucleusMod;
import com.nucleus.client.ui.UiKit;

/**
 * Shared base of the config menu tabs: state the tabs and the screen share
 * (section anchors, colour palette, scroll and zoom), tooltips, and saving.
 * Each tab is its own layer above this one: Speedrun &lt;- Waypoints &lt;-
 * Features &lt;- Gambling &lt;- Sounds &lt;- {@link SettingsScreen} (navigation,
 * input). The Achievements tab sits below, in {@link AchievementsTab}.
 */
public abstract class SettingsTabs extends AchievementsTab {
	/** The hotkey waiting for a key press, or null. */
	KeyMapping listeningFor = null;
	int catWaypointsCustomY = -1;
	int catThemesY = -1;
	int catMiscY = -1;
	int catGamblingY = -1;
	int catBalY = -1;
	int catAlertsY = -1;
	int catRunY = -1;
	int catCrystalsY = -1;

	/** The five crystal tabs on the Crystals page, in run order. */
	static final String[] CRYSTAL_NAMES = { "Jade", "Amber", "Amethyst", "Sapphire", "Topaz" };
	static final String[] CRYSTAL_AREAS = { "Mines of Divan", "Goblin Holdout: King Yolkar",
		"Jungle Temple", "Precursor City: Professor Robot", "Khazad-d\u00fbm: Bal" };
	static final int[] CRYSTAL_COLORS = { 0x55FF55, 0xFFAA00, 0xAA55FF, 0x55AAFF, 0xFFFF55 };
	static final int JADE = 0;
	static final int AMETHYST = 2;
	/** The Crystals page's first tab: settings for all crystals (quest NPCs). */
	static final int GENERAL = 5;
	static final int GENERAL_COLOR = 0xE8E8F0;
	/** The open crystal tab, kept while the game runs. */
	static int crystalTab = JADE;

	/** A small label over a group of settings inside a section (base Y in the tab, text). */
	record SubLabel(int y, String text) {
	}

	/** This build's sub-labels, drawn by the screen over the content. */
	final java.util.List<SubLabel> subLabels = new java.util.ArrayList<>();

	void subLabel(int y, String text) {
		subLabels.add(new SubLabel(y, text));
	}

	/** A text label left of a box on the same row (drawn by the screen). */
	record BoxLabel(EditBox box, String text) {
	}

	final java.util.List<BoxLabel> boxLabels = new java.util.ArrayList<>();
	EditBox oddsFlawlessBox;
	EditBox oddsFragmentBox;
	EditBox oddsJaderaldBox;
	EditBox oddsMixtureBox;
	EditBox oddsPearlBox;
	EditBox outlineBox;
	EditBox soundIdBox;
	/**
	 * Hover hints, drawn by the screen itself (see drawTips) rather than
	 * vanilla's widget tooltips, which would land in the wrong place for
	 * zoomed content.
	 */
	final java.util.Map<AbstractWidget, Component> tips = new java.util.IdentityHashMap<>();
	static final int[] PALETTE = {
		0xFF55FFFF, // Aqua
		0xFF55FF55, // Green
		0xFFFFAA00, // Orange
		0xFFFF5555, // Red
		0xFFFFFF55, // Yellow
		0xFFFF55FF, // Pink
		0xFF5555FF, // Blue
		0xFFAA55FF, // Purple
		0xFFFFFFFF, // White
		0xFF00AAAA // Teal
	};
	static final String[] PALETTE_NAMES = {
		"Aqua", "Green", "Orange", "Red", "Yellow", "Pink", "Blue", "Purple", "White", "Teal"
	};
	Button color1Button;
	Button color2Button;
	Button color3Button;
	int currentSection = 0;
	Button customColorButton;
	Button divanChestColorButton;
	final java.util.Map<AbstractWidget, Integer> moreBaseY = new java.util.HashMap<>();
	int moreMaxScroll = 0;
	// Scroll state for the long tabs: content widgets keep base Y positions
	// and are shifted by moreScroll. They are drawn zoomed (see contentZoom)
	// inside a scissored viewport, so a row half past the edge is clipped
	// at the edge instead of vanishing. Offsets persist per tab.
	int moreScroll = 0;
	/** Scroll offset per section (key = sectionKey()). */
	final java.util.Map<Integer, Integer> scrollMemory = new java.util.HashMap<>();
	int sectionEnd = Integer.MAX_VALUE;
	int sectionShift = 0;
	/** Base-Y range of the shown section inside its tab, and how far it was lifted to the top. */
	int sectionStart = Integer.MIN_VALUE;

	protected SettingsTabs(Component title) {
		super(title);
	}

	/** Bottom row on every tab: the HUD mover, Quick setup and Done. */
	void addDoneRow(int cx, int y) {
		Button moveButton = UiKit.NButton.create(Component.literal("Move GUI elements"), btn -> MoveHudScreen.open(this))
			.pos(cx - 155, y).size(104, 20).build();
		tip(moveButton, "Move and resize every HUD element.");
		addRenderableWidget(moveButton);
		Button setupButton = UiKit.NButton.create(Component.literal("Quick setup"), btn -> QuickSetupScreen.open(this))
			.pos(cx - 46, y).size(98, 20).build();
		tip(setupButton, "The core settings in one window: when you farm\ntools, robot parts or apparatus, and prices.\nAlso: /nut setup");
		addRenderableWidget(setupButton);
		addRenderableWidget(UiKit.NButton.create(Component.literal("Done"), btn -> saveAndClose())
			.pos(cx + 57, y).size(98, 20).build());
	}

	void buildAchievementsTab(int cx, int startY) {
		// Filter chips, section headers and cards are drawn in
		// extractRenderState (scissored viewport) and hit-tested in
		// mouseClicked off the same layout, so they can never drift apart.
		addDoneRow(cx, this.height - 40);
	}

	void saveAndClose() {
		try {
			if (outlineBox != null) {
				float w = Float.parseFloat(outlineBox.getValue().trim());
				if (w >= 0.5f && w <= 10.0f) {
					NucleusMod.CONFIG.waypointOutlineWidth = w;
				}
			}
		} catch (NumberFormatException ex) {
			NucleusLog.ignored(ex);
		}
		try {
			if (oddsJaderaldBox != null) {
				NucleusMod.CONFIG.jackpotOddsJaderald = parseOdds(oddsJaderaldBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsJaderald);
			}
			if (oddsFragmentBox != null) {
				NucleusMod.CONFIG.jackpotOddsFragment = parseOdds(oddsFragmentBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsFragment);
			}
			if (oddsMixtureBox != null) {
				NucleusMod.CONFIG.jackpotOddsMixture = parseOdds(oddsMixtureBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsMixture);
			}
			if (oddsFlawlessBox != null) {
				NucleusMod.CONFIG.jackpotOddsFlawless = parseOdds(oddsFlawlessBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsFlawless);
			}
			if (oddsPearlBox != null) {
				NucleusMod.CONFIG.jackpotOddsPearl = parseOdds(oddsPearlBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsPearl);
			}
		} catch (NumberFormatException ex) {
			NucleusLog.ignored(ex);
		}
		if (soundIdBox != null) {
			String id = soundIdBox.getValue().trim();
			if (!id.isEmpty() && id.length() <= 80) {
				NucleusMod.CONFIG.objectiveSoundId = id;
			}
		}
		NucleusMod.CONFIG.save();
		Minecraft.getInstance().gui.setScreen(null);
	}

	/** Short hover hint for a config widget. */
	void tip(AbstractWidget w, String text) {
		tip(w, Component.literal(text));
	}

	void tip(AbstractWidget w, Component text) {
		if (w != null && text != null) {
			tips.put(w, text);
		}
	}

	/**
	 * A hotkey button with a Clear button next to it; returns the next row's y.
	 * The name is the one in Minecraft's Controls (lang file), so both match.
	 */
	int keyRow(int cx, int y, KeyMapping mapping, String tipText) {
		boolean listening = mapping != null && listeningFor == mapping;
		Component label = listening ? Component.literal("> press a key <")
			: Component.empty().append(mapping == null ? Component.literal("Hotkey") : Component.translatable(mapping.getName()))
				.append(": ").append(mapping == null || mapping.isUnbound()
				? Component.literal("not set") : mapping.getTranslatedKeyMessage());
		UiKit.NButton keyButton = UiKit.NButton.create(label, btn -> {
			listeningFor = listening ? null : mapping;
			rebuildKeepingScroll();
		}).pos(cx - 150, y).size(245, 20).build();
		keyButton.selected(listening);
		tip(keyButton, tipText + "\nClick, then press a key. Esc cancels.");
		addRenderableWidget(keyButton);
		UiKit.NButton clearButton = UiKit.NButton.create(Component.literal("Clear"), btn -> setHotkey(mapping, InputConstants.UNKNOWN))
			.pos(cx + 100, y).size(50, 20).build();
		clearButton.active = mapping != null && !mapping.isUnbound();
		tip(clearButton, "Remove this hotkey, so no key does this.");
		addRenderableWidget(clearButton);
		return y + 22;
	}

	/** Saves a hotkey (UNKNOWN: none) and stops waiting for one. */
	void setHotkey(KeyMapping mapping, InputConstants.Key key) {
		listeningFor = null;
		if (mapping != null) {
			mapping.setKey(key);
			KeyMapping.resetMapping();
			Minecraft.getInstance().options.save();
		}
		rebuildKeepingScroll();
	}

	void rebuildKeepingScroll() {
		scrollMemory.put(sectionKey(), moreScroll);
		rebuildWidgets();
	}

	/** Parses a 1-in-N odds field, falling back on bad input. */
	static int parseOdds(String raw, int fallback) {
		try {
			int v = Integer.parseInt(raw.trim());
			if (v >= 1 && v <= 1000000) {
				return v;
			}
		} catch (NumberFormatException ex) {
			NucleusLog.ignored(ex);
		}
		return fallback;
	}

	static Component toggleLabel(boolean on) {
		return on ? Component.literal("ON").withColor(0x55FF55)
			: Component.literal("OFF").withColor(0xFF5555);
	}

	/**
	 * Snapshot scrollable content (tab bar sits above contentTop, Done stays
	 * pinned below the viewport). Restores this tab's last scroll offset.
	 */
	void finishScrollable(Tab tab, int cx, int y) {
		int contentTop = this.contentTop;
		// Each sidebar tab is one section of this tab: drop the widgets of
		// the other sections and lift this one to the top (its header is
		// the sidebar tab itself, so the in-page header is skipped).
		int[] hdrs = sectionHeaders(tab);
		sectionStart = Integer.MIN_VALUE;
		sectionEnd = Integer.MAX_VALUE;
		sectionShift = 0;
		if (hdrs.length > 0) {
			int idx = Math.max(0, Math.min(hdrs.length - 1, currentSection));
			currentSection = idx;
			sectionStart = hdrs[idx];
			sectionEnd = idx + 1 < hdrs.length ? hdrs[idx + 1] : Integer.MAX_VALUE;
			sectionShift = sectionStart + 14 - (contentTop + 4);
			for (var child : new java.util.ArrayList<>(this.children())) {
				if (child instanceof AbstractWidget aw && aw.getY() >= contentTop && aw.getX() >= contentX1
					&& (aw.getY() < sectionStart || aw.getY() >= sectionEnd)) {
					aw.visible = false;
					removeWidget(aw);
				}
			}
			if (sectionEnd != Integer.MAX_VALUE) {
				y = sectionEnd;
			}
		}
		moreScroll = scrollMemory.getOrDefault(sectionKey(), 0);
		int viewportBottom = moreViewportBottom();
		int contentBottom = y - sectionShift;
		for (var child : new java.util.ArrayList<>(this.children())) {
			// Only the content column scrolls: the sidebar tabs sit left of
			// the panel (and the top tab row above it) and never move.
			if (child instanceof AbstractWidget aw && aw.getY() >= contentTop && aw.getX() >= contentX1) {
				int base = aw.getY() - sectionShift;
				moreBaseY.put(aw, base);
				contentBottom = Math.max(contentBottom, base + aw.getHeight());
			}
		}
		moreMaxScroll = Math.max(0, contentBottom - viewportBottom);
		moreScroll = Math.min(Math.max(0, moreScroll), moreMaxScroll);

		addDoneRow(cx, this.height - 40);
		applyMoreScroll();
	}

	static String colorName(int argb) {
		for (int i = 0; i < PALETTE.length; i++) {
			if (PALETTE[i] == argb) {
				return PALETTE_NAMES[i];
			}
		}
		return "Custom";
	}

	void applyMoreScroll() {
		int viewportBottom = moreViewportBottom();
		for (var entry : moreBaseY.entrySet()) {
			AbstractWidget w = entry.getKey();
			int y = entry.getValue() - moreScroll;
			w.setY(y);
			// Anything touching the viewport stays live; the scissor clips
			// the part that hangs over the edge.
			w.visible = y + w.getHeight() > contentTop && y < viewportBottom;
		}
	}

	static Component colorButtonLabel(int index, int color) {
		String name = colorName(color);
		int rgb = color & 0xFFFFFF;
		return Component.literal("Waypoint " + index + ": ")
			.append(Component.literal(name).withColor(rgb));
	}

	static Component customColorLabel(int color) {
		String name = colorName(color);
		int rgb = color & 0xFFFFFF;
		return Component.literal("Custom color: ")
			.append(Component.literal(name).withColor(rgb));
	}

	static Component divanChestColorLabel(int color) {
		String name = colorName(color);
		int rgb = color & 0xFFFFFF;
		return Component.literal("Chest color: ")
			.append(Component.literal(name).withColor(rgb));
	}

	/** Viewport bottom in content (virtual) space: the zoom shows less content per screen. */
	int moreViewportBottom() {
		return contentTop + (int) Math.floor((screenViewportBottom() - contentTop) / zoomNow());
	}

	/** Section header Ys of a tab, in sidebar order (filled while the tab builds). */
	int[] sectionHeaders(Tab tab) {
		return switch (tab) {
			case RUN -> new int[] { catRunY, catBalY, catAlertsY };
			case HOLLOWS -> new int[] { catCrystalsY, catWaypointsCustomY };
			case WHEEL -> new int[] { catGamblingY };
			case LOOK -> new int[] { catThemesY, catMiscY };
			default -> new int[0];
		};
	}

	int sectionKey() {
		// The Crystals page remembers its scroll per crystal (keys 20-24 of the tab).
		if (currentTab == Tab.HOLLOWS && currentSection == 0) {
			return currentTab.ordinal() * 32 + 20 + crystalTab;
		}
		return currentTab.ordinal() * 32 + currentSection;
	}

	/** Screen-space bottom of the scrolling viewport. */
	int screenViewportBottom() {
		return this.height - 48;
	}

	float zoomNow() {
		return zoomed() ? contentZoom : 1f;
	}

	boolean zoomed() {
		return scrollable(currentTab);
	}

	static boolean scrollable(Tab tab) {
		return tab != Tab.ACHIEVEMENTS;
	}

	// ------------------------------------------------------------ drop-downs

	/** The drop-down that is open (one at a time), by its key, or null. */
	static String openDropdown = null;

	/** One drop-down choice: the value it saves, its label and hover text. */
	record Choice(String value, Component label, String tip) {
		Choice(String value, String label) {
			this(value, Component.literal(label), null);
		}
	}

	/**
	 * A drop-down's button: shows the current choice and an arrow, and
	 * opens or closes its list (built by {@link #dropdownList} below the row).
	 */
	UiKit.NButton dropdownButton(int x, int y, int w, String key, Component label, String tipText) {
		boolean open = key.equals(openDropdown);
		Component shown = Component.empty().append(label).append(Component.literal(open ? "  \u25B2" : "  \u25BC")
			.withColor(0xAAAAAA));
		UiKit.NButton b = UiKit.NButton.create(shown, btn -> {
			scrollMemory.put(sectionKey(), moreScroll);
			openDropdown = open ? null : key;
			rebuildWidgets();
		}).pos(x, y).size(w, 20).build();
		b.selected(open);
		tip(b, tipText);
		addRenderableWidget(b);
		return b;
	}

	/**
	 * The open list of a drop-down, one button per choice (two columns when
	 * there are many). Picking one saves it through {@code pick} and closes
	 * the list. Returns the next y; nothing is added while it's closed.
	 */
	int dropdownList(int cx, int y, String key, java.util.List<Choice> choices, String current,
		java.util.function.Consumer<String> pick) {
		if (!key.equals(openDropdown)) {
			return y;
		}
		boolean twoCols = choices.size() > 4;
		int w = twoCols ? 148 : 300;
		for (int i = 0; i < choices.size(); i++) {
			Choice c = choices.get(i);
			int col = twoCols ? i % 2 : 0;
			int x = cx - 150 + col * (w + 4);
			boolean isCurrent = java.util.Objects.equals(c.value(), current);
			Component label = isCurrent
				? Component.empty().append(c.label()).append(Component.literal(" \u2714").withColor(0x62E06A))
				: c.label();
			UiKit.NButton b = UiKit.NButton.create(label, btn -> {
				pick.accept(c.value());
				NucleusMod.CONFIG.save();
				scrollMemory.put(sectionKey(), moreScroll);
				openDropdown = null;
				rebuildWidgets();
			}).pos(x, y).size(w, 20).build();
			b.selected(isCurrent);
			if (c.tip() != null) {
				tip(b, c.tip());
			}
			addRenderableWidget(b);
			if (!twoCols || col == 1 || i == choices.size() - 1) {
				y += 22;
			}
		}
		return y + 4;
	}

	/**
	 * A custom sound file row: the file's path in a box, or, once a sounds
	 * folder is set (Extras), a drop-down of the .wav files in it. Browse...
	 * next to it picks any single file either way. {@code onPicked} runs
	 * after a file is picked (turns the custom file on). Returns the next y.
	 */
	int soundFileRow(int cx, int x, int y, int boxW, int browseX, int browseW, int rowStep, String key,
		java.util.function.Supplier<String> get, java.util.function.Consumer<String> set, Runnable onPicked) {
		String folder = NucleusMod.CONFIG.soundsFolder;
		boolean useFolder = com.nucleus.client.runs.SoundFolder.usable(folder) != null;
		if (useFolder) {
			String current = get.get();
			String name = com.nucleus.client.runs.SoundFolder.name(current);
			boolean outside = !current.isBlank() && !com.nucleus.client.runs.SoundFolder.inFolder(current, folder);
			String text = name.isEmpty() ? "Pick a sound" : this.font.plainSubstrByWidth(name, boxW - 26);
			Component label = name.isEmpty() || outside
				? Component.literal(text).withColor(0xAAAAAA) : Component.literal(text);
			dropdownButton(x, y, boxW, key, label, "Pick one of the .wav files in your sounds folder\n(Look & Extras, Sounds of the whole mod)."
				+ (outside ? "\nNow: " + current : ""));
		} else {
			EditBox pathBox = new UiKit.NEditBox(this.font, x, y + 1, boxW, 18, Component.literal("Sound file"));
			pathBox.setMaxLength(260);
			pathBox.setValue(get.get());
			pathBox.setHint(Component.literal("C:\\...\\sound.wav"));
			pathBox.setResponder(text -> {
				set.accept(text.trim());
				NucleusMod.CONFIG.save();
			});
			tip(pathBox, "Path to your .wav file. Set a sounds folder in\nLook & Extras to pick from a list instead.");
			addRenderableWidget(pathBox);
		}
		Button browse = UiKit.NButton.create(Component.literal("Browse..."), btn ->
			com.nucleus.client.runs.ObjectiveSounds.browseWavAsync(picked -> {
				set.accept(picked);
				onPicked.run();
				NucleusMod.CONFIG.save();
				if (Minecraft.getInstance().gui.screen() == this) {
					scrollMemory.put(sectionKey(), moreScroll);
					rebuildWidgets();
				}
			})).pos(browseX, y).size(browseW, 20).build();
		tip(browse, "Pick a .wav file from your computer. The picker opens in its own window; the game keeps running.");
		addRenderableWidget(browse);
		y += rowStep;
		if (useFolder) {
			java.util.List<Choice> choices = new java.util.ArrayList<>();
			for (java.nio.file.Path f : com.nucleus.client.runs.SoundFolder.list(folder)) {
				String n = com.nucleus.client.runs.SoundFolder.name(f.toString());
				choices.add(new Choice(f.toString(), Component.literal(this.font.plainSubstrByWidth(n, 132)),
					f.getFileName().toString()));
			}
			if (choices.isEmpty()) {
				choices.add(new Choice("", Component.literal("No .wav files in the folder").withColor(0xAAAAAA),
					folder));
			}
			y = dropdownList(cx, y, key, choices, get.get(), v -> {
				if (!v.isEmpty()) {
					set.accept(v);
					onPicked.run();
				}
			});
		}
		return y;
	}

	/** The colour palette as drop-down choices, each name in its colour. */
	static java.util.List<Choice> colorChoices() {
		java.util.List<Choice> out = new java.util.ArrayList<>();
		for (int i = 0; i < PALETTE.length; i++) {
			out.add(new Choice(String.valueOf(PALETTE[i]),
				Component.literal(PALETTE_NAMES[i]).withColor(PALETTE[i] & 0xFFFFFF), null));
		}
		return out;
	}

	/** The run step whose own-sound rows are open (one at a time), or null. */
	static String openTriggerSound = null;

	/**
	 * One sound trigger row: a switch for the run step, a "Sound" button at
	 * the right that opens its own sound settings below it.
	 */
	int addTriggerRow(int cx, int y, String label, String id,
		boolean initial, String tipText) {
		UiKit.NToggle box = UiKit.NToggle.builder(Component.literal(label), this.font)
			.pos(cx - 150, y).selected(initial).maxWidth(218)
			.onValueChange((b, val) -> {
				writeTrigger(id, val);
				NucleusMod.CONFIG.save();
			}).build();
		tip(box, tipText);
		addRenderableWidget(box);
		boolean open = id.equals(openTriggerSound);
		NucleusConfig.TriggerSound ts = NucleusMod.CONFIG.triggerSounds == null ? null
			: NucleusMod.CONFIG.triggerSounds.get(id);
		boolean hasOwn = ts != null && ts.own;
		UiKit.NButton soundBtn = UiKit.NButton.create(Component.literal(hasOwn ? "Own sound" : "Sound"), btn -> {
			scrollMemory.put(sectionKey(), moreScroll);
			openTriggerSound = open ? null : id;
			rebuildWidgets();
		}).pos(cx + 72, y).size(78, 20).build();
		soundBtn.selected(open);
		tip(soundBtn, "This step's own sound: which sound,\nyour own .wav file and its volume.\nWithout one it plays the run sound\n(Run, Run timer).");
		addRenderableWidget(soundBtn);
		y += 22;
		if (open) {
			y = addTriggerSoundRows(cx, y, id);
		}
		return y;
	}

	/** The open step's own sound: switch, sound id, .wav file, volume. */
	private int addTriggerSoundRows(int cx, int y, String id) {
		NucleusConfig.TriggerSound ts = NucleusMod.CONFIG.triggerSound(id);
		int x = cx - 140;
		UiKit.NToggle ownBox = UiKit.NToggle.builder(Component.literal("Own sound for this step"), this.font)
			.pos(x, y).selected(ts.own)
			.onValueChange((b, val) -> {
				ts.own = val;
				NucleusMod.CONFIG.save();
				scrollMemory.put(sectionKey(), moreScroll);
				rebuildWidgets();
			}).build();
		tip(ownBox, "On: this step plays the sound below.\nOff: it plays the run sound\n(Run, Run timer).");
		addRenderableWidget(ownBox);
		Button preview = UiKit.NButton.create(Component.literal("Preview"), btn ->
			com.nucleus.client.runs.ObjectiveSounds.previewTrigger(id))
			.pos(cx + 72, y).size(78, 20).build();
		tip(preview, "Hear this step's sound right now.");
		addRenderableWidget(preview);
		y += 22;
		if (!ts.own) {
			return y + 4;
		}
		EditBox idBox = new UiKit.NEditBox(this.font, x, y + 1, 290, 18, Component.literal("Step sound"));
		idBox.setMaxLength(80);
		idBox.setValue(ts.soundId);
		idBox.setHint(Component.literal("minecraft:block.bone_block.place"));
		idBox.setResponder(text -> {
			String v = text.trim();
			ts.soundId = v.isEmpty() ? NucleusMod.CONFIG.objectiveSoundId : v;
			NucleusMod.CONFIG.save();
		});
		tip(idBox, "Which Minecraft sound plays, by its id,\nfor example minecraft:entity.player.levelup.");
		addRenderableWidget(idBox);
		y += 22;
		UiKit.NToggle fileBox = UiKit.NToggle.builder(Component.literal("Custom sound file"), this.font)
			.pos(x, y).selected(ts.customFile)
			.onValueChange((b, val) -> {
				ts.customFile = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(fileBox, "Play your own .wav file instead of\nthe Minecraft sound above.");
		addRenderableWidget(fileBox);
		y += 22;
		y = soundFileRow(cx, x, y, 208, cx + 72, 78, 22, "soundFile_" + id, () -> ts.filePath,
			v -> ts.filePath = v, () -> ts.customFile = true);
		com.nucleus.client.ui.IntSlider vol = new com.nucleus.client.ui.IntSlider(x, y, 290, "Volume", 0, 200,
			ts.volume, "%", v -> ts.volume = v);
		tip(vol, "How loud this step's sound plays.\n0% silences it.");
		addRenderableWidget(vol);
		return y + 26;
	}

	static void writeTrigger(String id, boolean value) {
		switch (id) {
			case "yolkar" -> NucleusMod.CONFIG.soundYolkar = value;
			case "crystal" -> NucleusMod.CONFIG.soundCrystal = value;
			case "apparatus" -> NucleusMod.CONFIG.soundApparatus = value;
			case "tool" -> NucleusMod.CONFIG.soundTool = value;
			case "key" -> NucleusMod.CONFIG.soundKey = value;
			case "bal" -> NucleusMod.CONFIG.soundBal = value;
			case "place" -> NucleusMod.CONFIG.soundPlace = value;
			default -> NucleusMod.CONFIG.soundChest = value;
		}
	}

}
