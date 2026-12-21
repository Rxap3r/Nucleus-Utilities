package com.nucleus.client.settings;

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
import com.nucleus.client.achievements.Achievements;
import com.nucleus.client.ui.MenuTitle;
import com.nucleus.client.ModKeybinds;
import com.nucleus.client.runs.ConfirmResetScreen;
import com.nucleus.client.runs.RunHistoryScreen;
import com.nucleus.client.ui.IntSlider;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTheme;
import com.nucleus.client.ui.UiKit;

/**
 * Config GUI for NUT (Nucleus Utilities).
 * Tabbed: "Temple waypoints" first, "More" second. Add more Tab enum
 * values to add more tabs in the future.
 */
public class SettingsScreen extends SoundsTab {

	public static final String MOD_NAME = "NUT";










	/** Reopens the section used last (sub-screens like Reset come back here). */
	public SettingsScreen() {
		this(lastTab);
	}

	public SettingsScreen(Tab tab) {
		super(Component.literal(MOD_NAME + " - Nucleus Utilities"));
		this.currentTab = tab == null ? Tab.RUN : tab;
		this.currentSection = this.currentTab == lastTab ? lastSection : 0;
		MenuTitle.onTitleScreenOpened();
		Achievements.onMenuOpened();
		// A new tip each time the menu is opened (not when moving between its own screens).
		var prev = Minecraft.getInstance().gui.screen();
		if (prev instanceof SettingsScreen || prev instanceof RunHistoryScreen || prev instanceof MoveHudScreen
			|| prev instanceof ConfirmResetScreen) {
			tipLine = lastTipLine;
		} else {
			tipLine = SettingsTips.next();
			lastTipLine = tipLine;
		}
	}

	/** The tip shown under the menu (see {@link SettingsTips}). */
	String tipLine;
	final long tipShownAt = System.currentTimeMillis();
	static String lastTipLine = null;

	public static void open() {
		open(Tab.RUN);
	}

	public static void open(Tab tab) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new SettingsScreen(tab)));
	}

	/** Opens the settings straight on one sidebar section (shortcut commands). */
	public static void open(Tab tab, int section) {
		open(tab, section, -1);
	}

	/** Same, and on the Crystals page opens one crystal's tab (-1 keeps the last one). */
	public static void open(Tab tab, int section, int crystal) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> {
			if (crystal >= 0 && crystal <= GENERAL) {
				crystalTab = crystal;
			}
			lastTab = tab;
			lastSection = section;
			client.gui.setScreen(new SettingsScreen(tab));
		});
	}

	/** Small label above an odds box (gambling tab). */
	void oddsLabel(GuiGraphicsExtractor gfx, EditBox box, String text) {
		if (box != null && box.visible) {
			gfx.text(this.font, text, box.getX(), box.getY() - 12, 0xFFFFFFFF, true);
		}
	}















	// ------------------------------------------------------------ sections

	/** One sidebar entry: a section of a tab (tabs with one section map 1:1). */
	record Section(Tab tab, int index, String title, String desc, net.minecraft.world.item.Item icon) {
	}

	/** Sidebar order. Indexes follow the section headers' order inside each tab builder. */
	/** Sidebar entry that opens the Run History screen instead of a page. */
	static final Section RUN_HISTORY = new Section(Tab.RUN, 31, "Run History",
		"Every run you've finished: times, splits, loot and profit.", net.minecraft.world.item.Items.WRITABLE_BOOK);

	/**
	 * Sidebar order, grouped by tab (each tab has its own colour). Indexes
	 * follow the section headers' order in the tab's builder (see
	 * {@link #sectionHeaders}); Run History opens its own screen.
	 */
	static final Section[] SECTIONS = {
		new Section(Tab.RUN, 0, "Run timer", "The run timer, its splits and the run sounds.",
			net.minecraft.world.item.Items.CLOCK),
		RUN_HISTORY,
		new Section(Tab.RUN, 1, "HUD", "Lobby age, bad lobby and wrong pet alerts, profit, RNG meter.",
			net.minecraft.world.item.Items.ITEM_FRAME),
		new Section(Tab.RUN, 2, "Run settings", "Leaving a lobby, SAFE MODE and run costs.",
			net.minecraft.world.item.Items.ENDER_PEARL),
		new Section(Tab.HOLLOWS, 0, "Crystals", "General (quest NPCs), then one tab per crystal.",
			net.minecraft.world.item.Items.AMETHYST_SHARD),
		new Section(Tab.HOLLOWS, 1, "Waypoints", "Your own per-lobby waypoints and how all waypoints look.",
			net.minecraft.world.item.Items.MAP),
		new Section(Tab.WHEEL, 0, "Jackpot wheel", "The wheel for rare drops: speeds, odds, test spins, sounds.",
			net.minecraft.world.item.Items.GOLD_INGOT),
		new Section(Tab.LOOK, 0, "Themes", "Menu themes and holiday effects.",
			net.minecraft.world.item.Items.PAINTING),
		new Section(Tab.LOOK, 1, "Extras", "Master switch, chat lines, tips, lucky roll, mod sounds, resets.",
			net.minecraft.world.item.Items.COMPARATOR),
		new Section(Tab.ACHIEVEMENTS, 0, "Achievements", "Every achievement and your progress.",
			net.minecraft.world.item.Items.NETHER_STAR),
	};

	static Tab lastTab = Tab.RUN;
	static int lastSection = 0;

	Section currentSectionInfo() {
		for (Section sec : SECTIONS) {
			if (sec.tab() == currentTab && sec.index() == currentSection) {
				return sec;
			}
		}
		for (Section sec : SECTIONS) {
			if (sec.tab() == currentTab) {
				return sec;
			}
		}
		return SECTIONS[0];
	}



	void setSection(Section sec) {
		if (sec == RUN_HISTORY) {
			if (scrollable(currentTab)) {
				scrollMemory.put(sectionKey(), moreScroll);
			}
			RunHistoryScreen.open(this);
			return;
		}
		if (sec == null || (sec.tab() == currentTab && sec.index() == currentSection)) {
			return;
		}
		if (scrollable(currentTab)) {
			scrollMemory.put(sectionKey(), moreScroll);
		}
		currentTab = sec.tab();
		currentSection = sec.index();
		lastTab = currentTab;
		lastSection = currentSection;
		listeningForKey = false;
		listeningForCustomKey = false;
		listeningForRemoveLastKey = false;
		rebuildWidgets();
	}

	// ------------------------------------------------------------ layout



	// ------------------------------------------------------------ content zoom





	double toVirtualX(double sx) {
		int ox = contentCx();
		return ox + (sx - ox) / zoomNow();
	}

	double toVirtualY(double sy) {
		return contentTop + (sy - contentTop) / zoomNow();
	}


	boolean inViewport(double sx, double sy) {
		return sx >= contentX1 && sx < contentX2 && sy >= contentTop && sy < screenViewportBottom();
	}

	boolean isContent(Object o) {
		return o instanceof AbstractWidget w && moreBaseY.containsKey(w);
	}

	net.minecraft.client.input.MouseButtonEvent toVirtual(net.minecraft.client.input.MouseButtonEvent e) {
		return new net.minecraft.client.input.MouseButtonEvent(toVirtualX(e.x()), toVirtualY(e.y()), e.buttonInfo());
	}

	/** Runs {@code body} with the zoomed content hidden from vanilla's screen-space handling. */
	<T> T withContentHidden(java.util.function.Supplier<T> body) {
		if (!zoomed() || moreBaseY.isEmpty()) {
			return body.get();
		}
		java.util.Map<AbstractWidget, Boolean> was = new java.util.IdentityHashMap<>();
		for (AbstractWidget w : moreBaseY.keySet()) {
			was.put(w, w.visible);
			w.visible = false;
		}
		try {
			return body.get();
		} finally {
			for (var e : was.entrySet()) {
				e.getKey().visible = e.getValue();
			}
		}
	}

	/** The big animated header: the full name, since NUT alone says little. */
	static final String TITLE_TEXT = "NUCLEUS UTILITIES";
	static final float TITLE_Y = 11f;

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
		if (event.button() == 0) {
			int[] tb = MenuTitle.titleBounds(this.font, TITLE_TEXT, SIDE_X + 2, TITLE_Y);
			if (event.x() >= tb[0] && event.x() < tb[2] && event.y() >= tb[1] && event.y() < tb[3]) {
				int result = MenuTitle.titleClicked();
				if (result >= 0) {
					Achievements.onLogoClick(result == 1);
				}
				return true;
			}
		}
		if (currentTab == Tab.ACHIEVEMENTS && event.button() == 0 && achClick(event.x(), event.y())) {
			return true;
		}
		if (currentTab == Tab.ACHIEVEMENTS && event.button() == 1 && achRightClick(event.x(), event.y())) {
			return true;
		}
		if (zoomed() && inViewport(event.x(), event.y())) {
			var ve = toVirtual(event);
			for (var child : this.children()) {
				if (isContent(child) && child.isMouseOver(ve.x(), ve.y())) {
					if (child.mouseClicked(ve, doubled)) {
						if (child.shouldTakeFocusAfterInteraction()) {
							setFocused(child);
						}
						if (event.button() == 0) {
							setDragging(true);
						}
						return true;
					}
					break;
				}
			}
		}
		return withContentHidden(() -> super.mouseClicked(event, doubled));
	}

	@Override
	public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
		var focused = getFocused();
		if (zoomed() && isContent(focused)) {
			if (event.button() == 0) {
				setDragging(false);
			}
			return focused.mouseReleased(toVirtual(event));
		}
		return withContentHidden(() -> super.mouseReleased(event));
	}

	@Override
	public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
		var focused = getFocused();
		if (zoomed() && isContent(focused)) {
			if (isDragging() && event.button() == 0) {
				float z = zoomNow();
				return focused.mouseDragged(toVirtual(event), dx / z, dy / z);
			}
			return false;
		}
		return withContentHidden(() -> super.mouseDragged(event, dx, dy));
	}



	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		MenuBackdrop.backdrop(gfx, this.width, this.height, this.minecraft != null && this.minecraft.level != null);
		int accent = tabAccent(currentTab);
		if (sidebar) {
			UiKit.panel(gfx, SIDE_X - 2, panelTop - 4, SIDE_X + SIDE_W + 2, this.height - 46, 0xB8B8C8);
		}
		UiKit.panel(gfx, contentX1, panelTop, contentX2, this.height - 46, accent);
	}

	@Override
	protected void init() {
		// Clear per-tab references so stale widgets can't be touched after a tab switch.
		keybindButton = null;
		outlineBox = null;
		color1Button = null;
		color2Button = null;
		color3Button = null;
		customKeybindButton = null;
		removeLastKeybindButton = null;
		quickSpinKeyButton = null;
		listeningForQuickSpinKey = false;
		customColorButton = null;
		divanChestColorButton = null;
		oddsJaderaldBox = null;
		oddsFragmentBox = null;
		oddsMixtureBox = null;
		oddsFlawlessBox = null;
		oddsPearlBox = null;
		soundIdBox = null;
		customPathBox = null;
		catBalY = -1;
		catGamblingY = -1;
		catCrystalsY = -1;
		catAlertsY = -1;
		catMiscY = -1;
		catThemesY = -1;
		themesLabelY = -1;
		runGoalCostY = -1;
		soundPacksLabelY = -1;
		catWaypointsCustomY = -1;
		catRunY = -1;
		subLabels.clear();
		boxLabels.clear();
		themeSwatches.clear();
		color1Button = null;
		color2Button = null;
		color3Button = null;
		moreBaseY.clear();
		tips.clear();

		layout();
		int cx = contentCx();

		// --- Sidebar: one tab per section, evenly spaced (top row when narrow) ---
		lastTab = currentTab;
		lastSection = currentSection;
		int n = SECTIONS.length;
		if (sidebar) {
			// Same step for every tab, filling the sidebar panel top to bottom.
			int room = this.height - 48 - panelTop;
			int step = Math.max(13, room / n);
			int tabH = Math.min(22, step - 2);
			int pad = (step - tabH) / 2;
			boolean icons = tabH >= 16;
			int y = panelTop + pad;
			for (int i = 0; i < n; i++) {
				final Section sec = SECTIONS[i];
				var builder = UiKit.NButton.create(Component.literal(sec.title()), btn -> setSection(sec))
					.pos(SIDE_X, y).size(SIDE_W, tabH).accent(tabAccent(sec.tab()));
				if (icons) {
					builder = builder.icon(new net.minecraft.world.item.ItemStack(sec.icon()));
				}
				UiKit.NButton b = builder.build();
				b.selected(sec.tab() == currentTab && sec.index() == currentSection);
				tip(b, sec.desc());
				addRenderableWidget(b);
				y += step;
			}
		} else {
			int tabGap = 1;
			int tabW = Math.max(20, (this.width - 12 - (n - 1) * tabGap) / n);
			int tabX = 6;
			for (Section sec : SECTIONS) {
				UiKit.NButton b = UiKit.NButton.create(Component.literal(sec.title()), btn -> setSection(sec))
					.pos(tabX, 29).size(tabW, 20).accent(tabAccent(sec.tab()))
					.icon(new net.minecraft.world.item.ItemStack(sec.icon())).build();
				b.selected(sec.tab() == currentTab && sec.index() == currentSection);
				tip(b, sec.title() + ": " + sec.desc());
				addRenderableWidget(b);
				tabX += tabW + tabGap;
			}
		}

		int contentY = contentTop;
		// Each tab builds all its sections top to bottom; finishScrollable
		// then keeps only the open one (see sectionHeaders).
		int y = contentY;
		switch (currentTab) {
			case RUN -> {
				y = buildRunTimerSection(cx, y);
				y = buildRunSoundRows(cx, y);
				y = buildHudSection(cx, y);
				y = buildAlertsSection(cx, y);
			}
			case HOLLOWS -> {
				y = buildCrystalsSection(cx, y);
				y = buildCustomWaypointsSection(cx, y);
			}
			case WHEEL -> {
				y = buildWheelSection(cx, y);
			}
			case LOOK -> {
				y = buildThemesSection(cx, y);
				y = buildExtrasSection(cx, y);
			}
			case ACHIEVEMENTS -> buildAchievementsTab(cx, y);
		}
		if (currentTab != Tab.ACHIEVEMENTS) {
			finishScrollable(currentTab, cx, y);
		}
		// Sliders wear the tab's color, like the rest of the page.
		int accent = tabAccent(currentTab);
		for (var child : children()) {
			if (child instanceof IntSlider slider) {
				slider.accent = accent;
			}
		}
	}





	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (scrollable(currentTab) && inViewport(mouseX, mouseY) && moreMaxScroll > 0) {
			moreScroll = Math.min(moreMaxScroll, Math.max(0, moreScroll - (int) Math.round(scrollY * 12)));
			scrollMemory.put(sectionKey(), moreScroll);
			setFocused(null);
			applyMoreScroll();
			return true;
		}
		if (currentTab == Tab.ACHIEVEMENTS && achMaxScroll() > 0) {
			achScroll = Math.min(achMaxScroll(), Math.max(0, achScroll - (int) Math.round(scrollY * 12)));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	int achMaxScroll() {
		AchLayout l = achLayout();
		return Math.max(0, l.contentH() - (l.viewBottom() - l.viewTop()));
	}






	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listeningForQuickSpinKey) {
			if (event.key() != InputConstants.KEY_ESCAPE) {
				var key = InputConstants.getKey(event);
				if (key != null && ModKeybinds.QUICK_SPIN != null) {
					ModKeybinds.QUICK_SPIN.setKey(key);
					net.minecraft.client.KeyMapping.resetMapping();
					Minecraft.getInstance().options.save();
				}
			}
			listeningForQuickSpinKey = false;
			if (quickSpinKeyButton != null) {
				quickSpinKeyButton.setMessage(quickSpinKeyLabel());
			}
			return true;
		}
		if (listeningForKey) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				listeningForKey = false;
				if (keybindButton != null) {
					keybindButton.setMessage(keybindLabel());
				}
				return true;
			}
			var key = InputConstants.getKey(event);
			if (key != null && ModKeybinds.SET_WAYPOINTS != null) {
				ModKeybinds.SET_WAYPOINTS.setKey(key);
				net.minecraft.client.KeyMapping.resetMapping();
				Minecraft.getInstance().options.save();
			}
			listeningForKey = false;
			if (keybindButton != null) {
				keybindButton.setMessage(keybindLabel());
			}
			return true;
		}
		if (listeningForCustomKey) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				listeningForCustomKey = false;
				if (customKeybindButton != null) {
					customKeybindButton.setMessage(customKeybindLabel());
				}
				return true;
			}
			var key = InputConstants.getKey(event);
			if (key != null && ModKeybinds.SET_CUSTOM != null) {
				ModKeybinds.SET_CUSTOM.setKey(key);
				net.minecraft.client.KeyMapping.resetMapping();
				Minecraft.getInstance().options.save();
			}
			listeningForCustomKey = false;
			if (customKeybindButton != null) {
				customKeybindButton.setMessage(customKeybindLabel());
			}
			return true;
		}
		if (listeningForRemoveLastKey) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				listeningForRemoveLastKey = false;
				if (removeLastKeybindButton != null) {
					removeLastKeybindButton.setMessage(removeLastKeybindLabel());
				}
				return true;
			}
			var key = InputConstants.getKey(event);
			if (key != null && ModKeybinds.REMOVE_LAST_CUSTOM != null) {
				ModKeybinds.REMOVE_LAST_CUSTOM.setKey(key);
				net.minecraft.client.KeyMapping.resetMapping();
				Minecraft.getInstance().options.save();
			}
			listeningForRemoveLastKey = false;
			if (removeLastKeybindButton != null) {
				removeLastKeybindButton.setMessage(removeLastKeybindLabel());
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		// Vanilla draws the fixed widgets (tabs, Done row); the zoomed
		// content is drawn below with its own transform and clip.
		withContentHidden(() -> {
			super.extractRenderState(gfx, mouseX, mouseY, partialTick);
			return null;
		});
		MenuTitle.title(gfx, this.font, TITLE_TEXT, SIDE_X + 2, TITLE_Y, 1.5f);
		Section sec = currentSectionInfo();
		if (sidebar) {
			gfx.centeredText(this.font, "§7" + sec.title() + " §8• §7" + sec.desc(),
				contentCx(), panelTop - 11, 0xFFFFFFFF);
		} else {
			// The top row has room for icons only: name the open section under it.
			gfx.centeredText(this.font, "§f" + sec.title(), contentCx(), panelTop - 10, 0xFFFFFFFF);
		}
		if (zoomed()) {
			drawZoomedContent(gfx, mouseX, mouseY, partialTick);
		} else if (currentTab == Tab.ACHIEVEMENTS) {
			drawAchievementsTab(gfx, mouseX, mouseY);
		}
		if (NucleusMod.CONFIG.showTips && tipLine != null) {
			int room = Math.max(40, contentX2 - contentX1 - 8);
			String line = "§eTip: §7" + tipLine;
			int w = this.font.width(line);
			if (w <= room) {
				gfx.centeredText(this.font, line, contentCx(), this.height - 13, 0xFFFFFFFF);
			} else {
				// Too long for one line: scroll it (pause, slide to the end, pause, repeat).
				int over = w - room;
				long slide = over * 1000L / 30; // 30 px per second
				long cycle = 2500 + slide + 2500;
				long t = (System.currentTimeMillis() - tipShownAt) % cycle;
				int off = t < 2500 ? 0 : t < 2500 + slide ? (int) ((t - 2500) * 30 / 1000) : over;
				int x0 = contentCx() - room / 2;
				gfx.enableScissor(x0, this.height - 15, x0 + room, this.height - 3);
				gfx.text(this.font, line, x0 - off, this.height - 13, 0xFFFFFFFF, true);
				gfx.disableScissor();
			}
		}
		drawTips(gfx, mouseX, mouseY);
	}

	/** Scrolling content: magnified about the content's top centre and clipped to the viewport. */
	void drawZoomedContent(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		float z = zoomNow();
		int ox = contentCx();
		boolean in = inViewport(mouseX, mouseY);
		int vmx = in ? (int) Math.floor(toVirtualX(mouseX)) : -10000;
		int vmy = in ? (int) Math.floor(toVirtualY(mouseY)) : -10000;
		gfx.enableScissor(contentX1 + 1, contentTop, contentX2 - 1, screenViewportBottom());
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(ox, contentTop);
			pose.scale(z, z);
			pose.translate(-ox, -contentTop);
			for (var child : this.children()) {
				if (isContent(child) && child instanceof AbstractWidget w && w.visible) {
					w.extractRenderState(gfx, vmx, vmy, partialTick);
				}
			}
			drawTabOverlay(gfx);
		} finally {
			pose.popMatrix();
			gfx.disableScissor();
		}
	}

	static boolean inRect(AbstractWidget w, double x, double y) {
		return x >= w.getX() && x < w.getX() + w.getWidth() && y >= w.getY() && y < w.getY() + w.getHeight();
	}

	/** Hover hint for whatever widget is under the mouse (zoom-aware). */
	void drawTips(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
		boolean in = zoomed() && inViewport(mouseX, mouseY);
		double vx = toVirtualX(mouseX);
		double vy = toVirtualY(mouseY);
		for (var child : this.children()) {
			if (!(child instanceof AbstractWidget w) || !w.visible) {
				continue;
			}
			Component tip = tips.get(w);
			if (tip == null) {
				continue;
			}
			// Plain bounds (not isMouseOver), so disabled widgets like locked
			// themes still explain themselves.
			boolean over = isContent(w) ? in && inRect(w, vx, vy) : inRect(w, mouseX, mouseY);
			if (!over) {
				continue;
			}
			java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
			if (tip.getSiblings().isEmpty()) {
				for (String line : tip.getString().split("\n")) {
					lines.addAll(this.font.split(Component.literal(line).withStyle(tip.getStyle()), 220));
				}
			} else {
				lines.addAll(this.font.split(tip, 220));
			}
			gfx.setTooltipForNextFrame(this.font, lines, mouseX, mouseY);
			return;
		}
	}

	/** Per-tab labels, headers and colour swatches drawn over the (zoomed) content. */
	void drawTabOverlay(GuiGraphicsExtractor gfx) {
		// Section headers are the sidebar tabs now; only the labels and
		// colour swatches that belong to widgets of the shown section draw.
		for (SubLabel l : subLabels) {
			if (l.y() >= sectionStart && l.y() < sectionEnd) {
				gfx.text(this.font, l.text(), contentCx() - 150, l.y() - sectionShift - moreScroll,
					0xFF000000 | UiKit.lighten(tabAccent(currentTab), 0.25f), true);
			}
		}
		{
			if (outlineBox != null && outlineBox.visible) {
				gfx.text(this.font, "Outline thickness", outlineBox.getX(), outlineBox.getY() - 12, 0xFFFFFFFF, true);
			}
			drawButtonPreview(gfx, color1Button, NucleusMod.CONFIG.waypoint1Color);
			drawButtonPreview(gfx, color2Button, NucleusMod.CONFIG.waypoint2Color);
			drawButtonPreview(gfx, color3Button, NucleusMod.CONFIG.waypoint3Color);
			drawButtonPreview(gfx, customColorButton, NucleusMod.CONFIG.customWaypointColor);
		}
		{
			drawButtonPreview(gfx, divanChestColorButton, NucleusMod.CONFIG.divanChestColor);
			if (runGoalCostY >= sectionStart && runGoalCostY < sectionEnd) {
				String line = com.nucleus.client.runs.CostOfRuns.goalLine(NucleusMod.CONFIG.runGoal);
				gfx.text(this.font, line == null ? "\u00a78Cost: prices not loaded yet"
					: "\u00a77" + line + " \u00a78(/nut cost)", contentCx() - 150,
					runGoalCostY - sectionShift - moreScroll, 0xFFE8E8F0, true);
			}
			if (themesLabelY >= sectionStart && themesLabelY < sectionEnd) {
				int ly = themesLabelY - sectionShift - moreScroll;
				int pct = MenuTheme.achievementPct();
				gfx.text(this.font, "Themes \u00a78\u2022 \u00a77" + pct + "% of achievements unlocked",
					contentCx() - 150, ly, 0xFFE8E8F0, true);
			}
			if (soundPacksLabelY >= sectionStart && soundPacksLabelY < sectionEnd) {
				int ly = soundPacksLabelY - sectionShift - moreScroll;
				gfx.text(this.font, "Gambling sound packs \u00a78\u2022 \u00a77wheel clicks and roll sounds",
					contentCx() - 150, ly, 0xFFE8E8F0, true);
			}
			for (var entry : themeSwatches.entrySet()) {
				Button b = entry.getKey();
				if (!b.visible) {
					continue;
				}
				// Three little colour chips: the theme's light bands.
				int[] bands = entry.getValue().bands();
				int sx = b.getX() + b.getWidth() - 6 - 3 * 7;
				for (int k = 0; k < 3; k++) {
					int c = bands[k % bands.length];
					int x1 = sx + k * 7;
					gfx.fill(x1, b.getY() + 6, x1 + 6, b.getY() + 14, (b.active ? 0xFF000000 : 0x60000000) | c);
				}
			}
		}
		{
			oddsLabel(gfx, oddsJaderaldBox, "Jaderald 1 in");
			oddsLabel(gfx, oddsFragmentBox, "Fragment 1 in");
			oddsLabel(gfx, oddsMixtureBox, "Mixture 1 in");
			oddsLabel(gfx, oddsFlawlessBox, "Flawless 1 in");
			oddsLabel(gfx, oddsPearlBox, "Precious Pearl 1 in");
			for (BoxLabel l : boxLabels) {
				if (l.box().visible) {
					gfx.text(this.font, l.text(), contentCx() - 150, l.box().getY() + 5, 0xFFFFFFFF, true);
				}
			}
		}
	}

	// ------------------------------------------------------------ achievements tab





	void drawButtonPreview(GuiGraphicsExtractor gfx, Button button, int color) {
		if (button == null || !button.visible) {
			return;
		}
		int x2 = button.getX() + button.getWidth() - 3;
		int x1 = x2 - 16;
		int y1 = button.getY() + 3;
		int y2 = y1 + 14;
		gfx.fill(x1, y1, x2, y2, color);
	}



	@Override
	public void onClose() {
		saveAndClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
