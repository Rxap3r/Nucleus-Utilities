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
import com.nucleus.client.achievements.AchievementList;
import com.nucleus.client.achievements.AchievementText;
import com.nucleus.client.achievements.Achievements;
import com.nucleus.client.divan.DyeCelebration;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.ui.UiKit;

/**
 * Achievements tab of the config menu: category grid, cards with icons,
 * progress, hints and tooltips, and click handling. Base layer of
 * {@link SettingsScreen}.
 */
public abstract class AchievementsTab extends Screen {
	protected AchievementsTab(Component title) {
		super(title);
	}

	static final java.util.Map<String, net.minecraft.world.item.ItemStack> ACH_ICONS = new java.util.HashMap<>();

	record AchChip(int x1, int y1, int x2, int y2, int filter, String label, int rgb) {
	}

	record AchSection(int cat, int y, int done, int total) {
	}

	/** Card rect in content space (y before scrolling). */
	record AchCard(AchievementList.Entry e, int x1, int y1, int x2, int y2) {
	}

	record AchLayout(java.util.List<AchChip> chips, int barX1, int barX2, int barY, int viewTop,
		int viewBottom, int gridX1, int gridX2, java.util.List<AchSection> sections, java.util.List<AchCard> cards,
		int contentH) {
	}

	/** The "Reset all" chip's filter id (it isn't a filter: it relocks everything). */
	static final int ACH_RESET = -99;
	static final String ACH_RESET_LABEL = "Reset all";
	static final String ACH_RESET_CONFIRM = "Sure? Click again";
	/** Until when the "Reset all" chip waits for its confirming click. */
	static long achResetArmedUntil = 0L;
	/** The achievement waiting for a second right-click to be locked again, and until when. */
	static String achRelockArmed = null;
	static long achRelockArmedUntil = 0L;

	static boolean achResetArmed() {
		return System.currentTimeMillis() < achResetArmedUntil;
	}

	static boolean achRelockArmed(AchievementList.Entry e) {
		return e.id().equals(achRelockArmed) && System.currentTimeMillis() < achRelockArmedUntil;
	}

	static final int ACH_CARD_H = 29;
	static final int ACH_GAP = 4;
	static final int ACH_SECTION_H = 18;

	/** Section order on the tab; {@link #achCategory} sorts every entry into one. */
	static final String[] ACH_TIER_SHORT = { "Easy", "Medium", "Chall.", "Hard", "V.Hard", "Imposs." };

	public enum Tab {
		RUN("Run"),
		HOLLOWS("Hollows"),
		WHEEL("Jackpot wheel"),
		LOOK("Look & Extras"),
		ACHIEVEMENTS("Achievements");

		public final String title;

		Tab(String title) {
			this.title = title;
		}
	}

	/** -1 = All, -2 = Unlocked, -3 = Locked, else a tier index. */
	static int achFilter = -1;
	int achScroll = 0;
	int contentX1 = 0;
	int contentX2 = 0;
	Tab currentTab;

	/** Room the centred content needs (widgets span cx-155..cx+155). */
	static final int CONTENT_MIN_W = 330;
	static final int SIDE_W = 116;
	static final int SIDE_X = 6;

	/**
	 * Scale for the scrolling tabs' content. Widgets are laid out at
	 * the normal size and drawn magnified about (contentCx, contentTop),
	 * so the panel stays the same while its contents fill it more: a
	 * gentle 1.25x, only when the panel has room for it.
	 */
	float contentZoom = 1f;
	boolean sidebar = true;

	/**
	 * Top of the content panel and of its scrolling content (screen and
	 * virtual space share it). The top tab row gets a line under it for
	 * the open section's name, so the panel starts lower there.
	 */
	int panelTop = 46;
	int contentTop = 52;
	static final float ZOOM = 1.25f;

	/** Virtual viewport height the zoom must leave (keeps a few rows on screen). */
	static final int ZOOM_NEED_H = 150;

	/** Width the content column needs in virtual space (widgets span cx-155..cx+155). */
	static final int ZOOM_NEED_W = 322;

	static int achCategory(AchievementList.Entry e) {
		String id = e.id();
		if (e.kind() == AchievementList.Kind.COUNT) {
			return 0;
		}
		if (e.kind() == AchievementList.Kind.TIME || id.equals("slow") || id.equals("cheater")) {
			return 1;
		}
		if (id.equals("nightshift")) {
			return 0;
		}
		if (id.equals("ouch")) {
			return 3;
		}
		if (id.startsWith("g_") || id.equals("double") || id.equals("shouldve") || id.equals("good")
			|| id.equals("rngmeter") || id.equals("chestplate9") || id.equals("sword2")) {
			return 2;
		}
		if (id.startsWith("pow") || id.startsWith("luck")) {
			return 3;
		}
		if (id.startsWith("b2b")) {
			return 4;
		}
		if (id.startsWith("bal_") || id.equals("fistbal")) {
			return 5;
		}
		if (id.startsWith("rng_")) {
			return 6;
		}
		if (id.equals("dopamine") || id.equals("blimey")) {
			return 7;
		}
		return 8;
	}

	// ------------------------------------------------------------ achievement icons

	static net.minecraft.world.item.ItemStack vanilla(net.minecraft.world.item.Item item) {
		return ACH_ICONS.computeIfAbsent("v:" + item, k -> new net.minecraft.world.item.ItemStack(item));
	}

	/** Paper wearing a Hypixel pack model (the real SkyBlock look while the server pack is loaded). */
	static net.minecraft.world.item.ItemStack packItem(String model) {
		return ACH_ICONS.computeIfAbsent("m:" + model, k -> {
			net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(
				net.minecraft.world.item.Items.PAPER);
			st.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,
				net.minecraft.resources.Identifier.fromNamespaceAndPath("hypixel_skyblock", model));
			return st;
		});
	}

	/** A SkyBlock head (skin hash from the NEU item repo). */
	static net.minecraft.world.item.ItemStack skyHead(String key, String hash, String uuid, boolean slim) {
		return ACH_ICONS.computeIfAbsent("h:" + key, k -> DyeCelebration.head(hash, uuid, key, slim));
	}

	/**
	 * The pack-model item when Hypixel's resource pack is loaded, else a
	 * vanilla look-alike (a missing model would draw the purple cube).
	 */
	static net.minecraft.world.item.ItemStack packOr(String model, net.minecraft.world.item.Item fallback) {
		net.minecraft.world.item.ItemStack st = packItem(model);
		try {
			var id = st.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
			if (id != null && !(Minecraft.getInstance().getModelManager().getItemModel(id)
				instanceof net.minecraft.client.renderer.item.MissingItemModel)) {
				return st;
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return vanilla(fallback);
	}

	static net.minecraft.world.item.ItemStack alloyIcon() {
		return packOr("item/uncategorized/divans_alloy", net.minecraft.world.item.Items.NETHERITE_INGOT);
	}

	static net.minecraft.world.item.ItemStack balIcon() {
		// NEU BAL;3 (Epic Bal pet).
		return skyHead("Bal", "c469ba2047122e0a2de3c7437ad3dd5d31f1ac2d27abde9f8841e1d92a8c5b75",
			"704396fb-e7f0-3a33-bb57-d9bd34d6c7c9", true);
	}

	static net.minecraft.world.item.ItemStack recallIcon() {
		// NEU RECALL_POTION.
		return skyHead("Recall Potion", "1af8151deb39553292b9a69674832dda8001780ca98180a06eaf9b368930b5bb",
			"e995fdbd-7819-36bc-a5e4-271e3f4eddcc", false);
	}

	/** Icon for one achievement: the actual item it is about wherever there is one. */
	static net.minecraft.world.item.ItemStack achIcon(AchievementList.Entry e) {
		String id = e.id();
		if (e.kind() == AchievementList.Kind.COUNT) {
			return vanilla(net.minecraft.world.item.Items.GOLDEN_BOOTS);
		}
		if (e.kind() == AchievementList.Kind.TIME) {
			return vanilla(net.minecraft.world.item.Items.CLOCK);
		}
		return switch (id) {
			case "slow" -> vanilla(net.minecraft.world.item.Items.COBWEB);
			case "cheater" -> vanilla(net.minecraft.world.item.Items.BARRIER);
			case "g_fragment", "b2b_frag", "b2b2b_frag" ->
				packOr("item/uncategorized/divan_fragment", net.minecraft.world.item.Items.PRISMARINE_SHARD);
			case "g_jaderald", "double", "b2b_jad", "b2b2b_jad" ->
				packOr("item/reforge_stones/jaderald", net.minecraft.world.item.Items.EMERALD);
			case "b2b_mix", "b2b2b_mix" ->
				packOr("item/uncategorized/gemstone_mixture", net.minecraft.world.item.Items.AMETHYST_SHARD);
			case "b2b_flawless" -> packOr("item/collections/gemstone/jade/flawless_jade_gem",
				net.minecraft.world.item.Items.EMERALD);
			case "b2b_pearl" ->
				packOr("item/power_stones/precious_pearl", net.minecraft.world.item.Items.ENDER_PEARL);
			case "g_claw", "b2b_claw" -> JackpotAnimation.DropType.QUICK_CLAW.stack();
			case "g_jade", "showoff" -> JackpotAnimation.DropType.JADE_DYE.stack();
			case "b2b_recall", "terraria" -> recallIcon();
			case "pow100", "pow0" -> vanilla(net.minecraft.world.item.Items.BLAZE_POWDER);
			case "luck100", "luck0" -> vanilla(net.minecraft.world.item.Items.RABBIT_FOOT);
			case "dopamine" -> DyeCelebration.fakeDye();
			case "blimey" -> vanilla(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
			case "why" -> vanilla(net.minecraft.world.item.Items.BLUE_EGG);
			case "boomer" -> vanilla(net.minecraft.world.item.Items.COMPARATOR);
			case "cosmixi", "theguy", "lobby3" -> vanilla(net.minecraft.world.item.Items.PLAYER_HEAD);
			case "larper" -> skyHead("Royal Pigeon", "c429253b8ed84abcbbd39049cba928cefc3f08b7280d249987402dc7ab2f0a25",
				"abd5bd6b-e321-3d53-b935-4e8c13e23c2d", true);
			case "nt" -> vanilla(net.minecraft.world.item.Items.NETHER_STAR);
			case "logo10", "logo100", "logo1000" -> vanilla(net.minecraft.world.item.Items.STONE_BUTTON);
			case "kaboom" -> vanilla(net.minecraft.world.item.Items.TNT);
			case "phoenix" -> vanilla(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
			case "decorator" -> vanilla(net.minecraft.world.item.Items.PAINTING);
			case "seasons" -> vanilla(net.minecraft.world.item.Items.SNOWBALL);
			case "nightshift" -> vanilla(net.minecraft.world.item.Items.BED.black());
			case "ouch" -> alloyIcon();
			case "rng_top1", "rng_avg", "rng_trash" -> vanilla(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE);
			default -> {
				if (id.startsWith("bal_") || id.equals("fistbal")) {
					yield balIcon();
				}
				if (id.startsWith("g_") || id.equals("shouldve") || id.equals("good") || id.equals("rngmeter")
					|| id.equals("chestplate9") || id.equals("sword2") || id.equals("luckier")
					|| id.equals("b2b_alloy")) {
					yield alloyIcon();
				}
				yield achCatIcon(achCategory(e));
			}
		};
	}

	/** Section header icon. */
	static net.minecraft.world.item.ItemStack achCatIcon(int cat) {
		return switch (cat) {
			case 0 -> vanilla(net.minecraft.world.item.Items.GOLDEN_BOOTS);
			case 1 -> vanilla(net.minecraft.world.item.Items.CLOCK);
			case 2 -> alloyIcon();
			case 3 -> vanilla(net.minecraft.world.item.Items.NETHER_STAR);
			case 4 -> vanilla(net.minecraft.world.item.Items.FIRE_CHARGE);
			case 5 -> balIcon();
			case 6 -> vanilla(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE);
			case 7 -> vanilla(net.minecraft.world.item.Items.GOLDEN_PICKAXE);
			default -> vanilla(net.minecraft.world.item.Items.NAME_TAG);
		};
	}

	static boolean achDone(AchievementList.Entry e) {
		return NucleusMod.SPEEDRUN.unlockedFun.contains(e.id());
	}

	/** Event achievements stay a mystery until unlocked or hinted; run/time ones show their goal. */
	static boolean achHidden(AchievementList.Entry e) {
		return e.kind() == AchievementList.Kind.EVENT && !Achievements.isLogoEntry(e) && !achDone(e)
			&& !NucleusMod.SPEEDRUN.revealedHints.contains(e.id());
	}

	static boolean achPasses(AchievementList.Entry e) {
		boolean done = achDone(e);
		return switch (achFilter) {
			case -1 -> true;
			case -2 -> done;
			case -3 -> !done;
			default -> e.tier() == achFilter;
		};
	}

	/** 0..1 progress for run-count / best-time goals (-1 for one-off events). */
	static float achProgress(AchievementList.Entry e) {
		if (achDone(e)) {
			return 1f;
		}
		long counter = Achievements.counterValue(e);
		if (counter >= 0) {
			return Math.min(1f, counter / (float) Math.max(1L, e.threshold()));
		}
		if (e.kind() == AchievementList.Kind.COUNT) {
			return Math.min(1f, NucleusMod.SPEEDRUN.completedRuns / (float) Math.max(1L, e.threshold()));
		}
		if (e.kind() == AchievementList.Kind.TIME) {
			long best = NucleusMod.SPEEDRUN.bestTotalMs;
			if (best <= 0L) {
				return 0f;
			}
			return Math.min(1f, e.threshold() / (float) best);
		}
		return -1f;
	}

	/** One layout pass shared by drawing, scrolling and clicking. */
	AchLayout achLayout() {
		int cx = contentCx();
		int avail = Math.max(160, contentX2 - contentX1 - 20);
		int cols = avail >= 2 * 200 + ACH_GAP ? 2 : 1;
		int cardW = Math.min(cols == 2 ? 250 : 380, (avail - (cols - 1) * ACH_GAP) / cols);
		int gridW = cols * cardW + (cols - 1) * ACH_GAP;
		int gridX1 = cx - gridW / 2;
		int gridX2 = gridX1 + gridW;

		// Filter chips (wrap onto more rows when the panel is narrow).
		java.util.List<AchChip> chips = new java.util.ArrayList<>();
		int[] filters = { -1, -2, -3, 0, 1, 2, 3, 4, 5 };
		java.util.List<String> labels = new java.util.ArrayList<>();
		java.util.List<Integer> colors = new java.util.ArrayList<>();
		int fullW = this.font.width(ACH_RESET_CONFIRM) + 6 + 8;
		for (int f : filters) {
			String label;
			int rgb;
			if (f == -1) {
				label = "All";
				rgb = tabAccent(Tab.ACHIEVEMENTS);
			} else if (f == -2) {
				label = "Unlocked";
				rgb = 0x62E06A;
			} else if (f == -3) {
				label = "Locked";
				rgb = 0xB0B0C0;
			} else {
				label = ACH_TIER_SHORT[f];
				rgb = f == AchievementList.IMPOSSIBLE ? 0x9A9AAA : AchievementList.TIER_COLORS[f] & 0xFFFFFF;
			}
			labels.add(label);
			colors.add(rgb);
			fullW += this.font.width(label) + 6 + 2;
		}
		int ax1 = cx - avail / 2;
		int ax2 = ax1 + avail;
		int x = ax1 + Math.max(0, (avail - fullW + 2) / 2);
		int y = contentTop + 24;
		for (int i = 0; i < filters.length; i++) {
			int w = this.font.width(labels.get(i)) + 6;
			if (x + w > ax2 && x > ax1) {
				x = ax1;
				y += 15;
			}
			chips.add(new AchChip(x, y, x + w, y + 12, filters[i], labels.get(i), colors.get(i)));
			x += w + 2;
		}
		// "Reset all", set apart from the filters; as wide as its confirm text so nothing jumps.
		int rw = this.font.width(ACH_RESET_CONFIRM) + 6;
		x += 8;
		if (x + rw > ax2 && x > ax1) {
			x = ax1 + Math.max(0, (avail - rw) / 2);
			y += 15;
		}
		chips.add(new AchChip(x, y, x + rw, y + 12, ACH_RESET,
			achResetArmed() ? ACH_RESET_CONFIRM : ACH_RESET_LABEL, 0xFF5A5A));
		int viewTop = y + 12 + 7;
		int viewBottom = this.height - 50;

		// Sections in a fixed order, cards easiest tier first.
		java.util.List<AchSection> sections = new java.util.ArrayList<>();
		java.util.List<AchCard> cards = new java.util.ArrayList<>();
		int cy = 0;
		for (int cat = 0; cat < ACH_CATS.length; cat++) {
			java.util.List<AchievementList.Entry> in = new java.util.ArrayList<>();
			int done = 0;
			int total = 0;
			for (AchievementList.Entry e : AchievementList.ENTRIES) {
				if (achCategory(e) != cat || !Achievements.shown(e)) {
					continue;
				}
				total++;
				if (achDone(e)) {
					done++;
				}
				if (achPasses(e)) {
					in.add(e);
				}
			}
			if (in.isEmpty()) {
				continue;
			}
			in.sort(java.util.Comparator.comparingInt(AchievementList.Entry::tier));
			sections.add(new AchSection(cat, cy, done, total));
			cy += ACH_SECTION_H;
			for (int i = 0; i < in.size(); i++) {
				int col = i % cols;
				int row = i / cols;
				int x1 = gridX1 + col * (cardW + ACH_GAP);
				int y1 = cy + row * (ACH_CARD_H + ACH_GAP);
				cards.add(new AchCard(in.get(i), x1, y1, x1 + cardW, y1 + ACH_CARD_H));
			}
			int rows = (in.size() + cols - 1) / cols;
			cy += rows * (ACH_CARD_H + ACH_GAP) + 6;
		}
		return new AchLayout(chips, gridX1, gridX2, contentTop + 17, viewTop, viewBottom, gridX1, gridX2, sections, cards, cy);
	}

	static long hintTodayUtc() {
		return System.currentTimeMillis() / 86400000L;
	}

	static boolean hintAvailable() {
		return NucleusMod.SPEEDRUN.hintDay != hintTodayUtc();
	}

	/** Achievements tab: overall bar, filter chips, then sections of two-column cards. */
	void drawAchievementsTab(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
		AchLayout l = achLayout();
		int accent = tabAccent(currentTab);
		int cx = contentCx();
		int total = Achievements.shownCount();
		int doneCount = 0;
		for (AchievementList.Entry e : AchievementList.ENTRIES) {
			if (achDone(e) && Achievements.shown(e)) {
				doneCount++;
			}
		}
		UiKit.header(gfx, this.font, "ACHIEVEMENTS  " + doneCount + "/" + total, cx, contentTop + 4,
			(l.gridX2() - l.gridX1()) / 2, accent);

		// Overall progress bar.
		int bx1 = l.barX1();
		int bx2 = l.barX2();
		int by = l.barY();
		gfx.fill(bx1, by, bx2, by + 3, 0xFF22222E);
		int fillX = bx1 + Math.round((bx2 - bx1) * (doneCount / (float) Math.max(1, total)));
		gfx.fillGradient(bx1, by, fillX, by + 3, 0xFF000000 | UiKit.lighten(accent, 0.2f),
			0xFF000000 | UiKit.darken(accent, 0.6f));

		// Filter chips.
		for (AchChip c : l.chips()) {
			if (c.filter() == ACH_RESET) {
				boolean hov = mouseX >= c.x1() && mouseX < c.x2() && mouseY >= c.y1() && mouseY < c.y2();
				boolean armed = achResetArmed();
				gfx.fill(c.x1(), c.y1(), c.x2(), c.y2(), armed ? 0xE05A1616 : hov ? 0xC0361C1C : 0xA0201416);
				gfx.fill(c.x1(), c.y2() - 1, c.x2(), c.y2(), armed || hov ? 0xFFFF5A5A : 0x60FF5A5A);
				gfx.centeredText(this.font, c.label(), (c.x1() + c.x2()) / 2, c.y1() + 2,
					armed ? 0xFFFFFFFF : hov ? 0xFFFFB0B0 : 0xFFC07878);
				if (hov) {
					gfx.setComponentTooltipForNextFrame(this.font, java.util.List.of(
						Component.literal("Reset all achievements").withColor(0xFF7070),
						Component.literal("Locks every achievement again; hidden ones").withColor(0xB0B0C0),
						Component.literal("go back to hidden. Run history and best").withColor(0xB0B0C0),
						Component.literal("times are kept, so best-time ones your").withColor(0xB0B0C0),
						Component.literal("best still earns come straight back.").withColor(0xB0B0C0),
						Component.literal(armed ? "Click again to reset." : "Click twice to reset.").withColor(0xFFE27A)),
						mouseX, mouseY);
				}
				continue;
			}
			boolean sel = c.filter() == achFilter;
			boolean hov = mouseX >= c.x1() && mouseX < c.x2() && mouseY >= c.y1() && mouseY < c.y2();
			int bg = sel ? 0xE0000000 | UiKit.darken(c.rgb(), 0.35f) : hov ? 0xC0262636 : 0xA0161622;
			gfx.fill(c.x1(), c.y1(), c.x2(), c.y2(), bg);
			int edge = sel ? 0xFF000000 | c.rgb() : hov ? 0x80FFFFFF : 0x30FFFFFF;
			gfx.fill(c.x1(), c.y2() - 1, c.x2(), c.y2(), edge);
			int tc = sel ? 0xFFFFFFFF : UiKit.mix(0xFF000000 | UiKit.darken(c.rgb(), 0.75f), 0xFFFFFFFF, hov ? 0.4f : 0f);
			gfx.text(this.font, c.label(), c.x1() + 3, c.y1() + 2, tc, true);
		}

		for (AchChip c : l.chips()) {
			if (c.filter() >= 0 && mouseX >= c.x1() && mouseX < c.x2() && mouseY >= c.y1() && mouseY < c.y2()) {
				int all = 0;
				int got = 0;
				for (AchievementList.Entry e : AchievementList.ENTRIES) {
					if (e.tier() == c.filter() && Achievements.shown(e)) {
						all++;
						got += achDone(e) ? 1 : 0;
					}
				}
				gfx.setTooltipForNextFrame(this.font, Component.literal(AchievementList.TIER_NAMES[c.filter()] + ": "
					+ got + "/" + all + " unlocked").withColor(c.rgb()), mouseX, mouseY);
			}
		}

		int scroll = Math.min(achScroll, Math.max(0, l.contentH() - (l.viewBottom() - l.viewTop())));
		achScroll = scroll;
		int top = l.viewTop() - scroll;
		boolean inView = mouseY >= l.viewTop() && mouseY < l.viewBottom();
		AchCard hovered = null;
		gfx.enableScissor(contentX1, l.viewTop(), contentX2, l.viewBottom());
		try {
			if (l.cards().isEmpty()) {
				gfx.centeredText(this.font, "Nothing here yet.", cx, l.viewTop() + 20, 0xFF777788);
			}
			for (AchSection s : l.sections()) {
				int sy = top + s.y();
				if (sy > l.viewBottom() || sy + ACH_SECTION_H < l.viewTop()) {
					continue;
				}
				drawAchSection(gfx, s, l.gridX1(), l.gridX2(), sy, accent);
			}
			for (AchCard c : l.cards()) {
				int y1 = top + c.y1();
				int y2 = top + c.y2();
				if (y1 > l.viewBottom() || y2 < l.viewTop()) {
					continue;
				}
				boolean hov = inView && mouseX >= c.x1() && mouseX < c.x2() && mouseY >= y1 && mouseY < y2;
				if (hov) {
					hovered = c;
				}
				drawAchCard(gfx, c.e(), c.x1(), y1, c.x2(), y2, hov, mouseX, mouseY);
			}
		} finally {
			gfx.disableScissor();
		}
		if (scroll < l.contentH() - (l.viewBottom() - l.viewTop())) {
			drawScrollHint(gfx);
		}
		if (hovered != null) {
			gfx.setComponentTooltipForNextFrame(this.font, achTooltip(hovered.e()), mouseX, mouseY);
		}
	}

	void drawAchSection(GuiGraphicsExtractor gfx, AchSection s, int x1, int x2, int y, int accent) {
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			float is = com.nucleus.client.ui.PixelScale.nearest(0.75f);
			pose.translate(x1, y + 2);
			pose.scale(is, is);
			gfx.item(achCatIcon(s.cat()), 0, 0);
		} finally {
			pose.popMatrix();
		}
		String title = ACH_CATS[s.cat()].toUpperCase(java.util.Locale.ROOT);
		int tx = x1 + 16;
		gfx.text(this.font, title, tx, y + 4, 0xFF000000 | UiKit.lighten(accent, 0.35f), true);
		String count = s.done() + "/" + s.total();
		int cx = tx + this.font.width(title) + 5;
		boolean all = s.done() == s.total();
		gfx.text(this.font, count, cx, y + 4, all ? 0xFF62E06A : 0xFF8A8AA0, true);
		int lx = cx + this.font.width(count) + 6;
		if (lx < x2) {
			gfx.fill(lx, y + 8, x2, y + 9, 0x50000000 | accent);
		}
	}

	/**
	 * Achievement name in its tier gradient, one glyph at a time with a
	 * plain ARGB colour each (a multi-part styled Component could come out
	 * with an odd letter here and there).
	 */
	void drawGradientName(GuiGraphicsExtractor gfx, AchievementList.Entry e, boolean done, int x, int y) {
		String text = e.name();
		int[] cols = AchievementText.nameColors(e, done);
		boolean edges = done && AchievementText.hasGlitchEdges(e);
		int edgeCol = 0xFF000000 | (AchievementList.TIER_COLORS[e.tier()] & 0xFFFFFF);
		Component glitch = Component.literal("#").withStyle(net.minecraft.ChatFormatting.OBFUSCATED);
		int px = x;
		if (edges) {
			gfx.text(this.font, glitch, px, y, edgeCol, true);
			px += this.font.width("# ");
		}
		for (int i = 0; i < text.length(); i++) {
			String ch = String.valueOf(text.charAt(i));
			gfx.text(this.font, ch, px, y, 0xFF000000 | cols[i], true);
			px += this.font.width(ch);
		}
		if (edges) {
			px += this.font.width(" ");
			gfx.text(this.font, glitch, px, y, edgeCol, true);
		}
	}

	void drawAchCard(GuiGraphicsExtractor gfx, AchievementList.Entry e, int x1, int y1, int x2, int y2,
		boolean hover, int mouseX, int mouseY) {
		boolean done = achDone(e);
		boolean hidden = achHidden(e);
		int tier = e.tier();
		int tierRgb = tier == AchievementList.IMPOSSIBLE ? 0xB070FF : AchievementList.TIER_COLORS[tier] & 0xFFFFFF;

		// Card body: tier-tinted glass when unlocked, flat dark when locked.
		if (done) {
			gfx.fillGradient(x1, y1, x2, y2, 0xD0000000 | UiKit.darken(tierRgb, 0.22f), 0xD0101018);
		} else {
			gfx.fill(x1, y1, x2, y2, 0xC0101018);
		}
		int edge = hover ? (done ? 0xFF000000 | tierRgb : 0x90FFFFFF) : (done ? 0x90000000 | tierRgb : 0x28FFFFFF);
		gfx.fill(x1, y1, x2, y1 + 1, edge);
		gfx.fill(x1, y2 - 1, x2, y2, done ? 0x50000000 | tierRgb : 0x18FFFFFF);
		gfx.fill(x1, y1, x1 + 1, y2, edge);
		gfx.fill(x2 - 1, y1, x2, y2, edge);
		gfx.fill(x1 + 1, y1 + 1, x1 + 3, y2 - 1, 0xFF000000 | (done ? tierRgb : UiKit.darken(tierRgb, 0.35f)));

		// Icon: the section's item once unlocked, a padlock until then.
		int ix = x1 + 7;
		int iy = y1 + (y2 - y1 - 16) / 2;
		if (done) {
			gfx.item(achIcon(e), ix, iy);
		} else {
			drawPadlock(gfx, ix, iy, hover ? 0xFF9A9AAE : 0xFF6A6A7C);
		}

		int tx = x1 + 28;
		int right = x2 - 6;

		// Tier tag, top right.
		String tag = AchievementList.TIER_NAMES[tier].toUpperCase(java.util.Locale.ROOT);
		int tagW = this.font.width(tag);
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			float ts = com.nucleus.client.ui.PixelScale.nearest(0.75f);
			pose.translate(com.nucleus.client.ui.PixelScale.snap(right - tagW * ts), y1 + 4);
			pose.scale(ts, ts);
			gfx.text(this.font, tag, 0, 0, 0xFF000000 | (done ? tierRgb : UiKit.darken(tierRgb, 0.55f)), false);
		} finally {
			pose.popMatrix();
		}
		int nameMax = right - (int) (tagW * 0.75f) - 6 - tx;

		// Name: tier gradient when unlocked, dim when locked; plain text if it won't fit.
		Component name = done ? AchievementText.titleComponent(e, false) : AchievementText.lockedTitleComponent(e);
		if (this.font.width(name) <= nameMax) {
			drawGradientName(gfx, e, done, tx, y1 + 4);
		} else {
			int nc = done ? 0xFF000000 | UiKit.lighten(tierRgb, 0.2f) : 0xFF8A8A9A;
			gfx.text(this.font, UiKit.ellipsize(this.font, e.name(), nameMax), tx, y1 + 4, nc, true);
		}

		// Second line: progress, description, or the daily hint button.
		float prog = achProgress(e);
		if (!done && prog >= 0f) {
			String p = Achievements.progressText(e);
			gfx.text(this.font, UiKit.ellipsize(this.font, p, right - tx), tx, y1 + 15, 0xFFB0B0C0, true);
			gfx.fill(tx, y1 + 24, right, y1 + 26, 0xFF22222E);
			gfx.fill(tx, y1 + 24, tx + Math.round((right - tx) * prog), y1 + 26, 0xFF000000 | tierRgb);
		} else if (hidden) {
			gfx.text(this.font, "???", tx, y1 + 16, 0xFF55556A, true);
			int[] r = achHintRect(x2, y1);
			boolean avail = hintAvailable();
			boolean hov = avail && mouseX >= r[0] && mouseX < r[2] && mouseY >= r[1] && mouseY < r[3];
			String label = avail ? "Reveal hint" : "Hint in " + hintCountdown();
			int lw = this.font.width(label);
			int bx1 = r[2] - lw - 8;
			gfx.fill(bx1, r[1], r[2], r[3], avail ? (hov ? 0xFF4A4420 : 0xFF2E2A16) : 0xFF1A1A22);
			gfx.fill(bx1, r[3] - 1, r[2], r[3], avail ? 0xFFFFD34A : 0x30FFFFFF);
			gfx.text(this.font, label, bx1 + 4, r[1] + 2, avail ? 0xFFFFE27A : 0xFF6A6A7C, false);
		} else if (done && achRelockArmed(e)) {
			gfx.text(this.font, UiKit.ellipsize(this.font, "Right-click again to lock it", right - tx - 12),
				tx, y1 + 16, 0xFFFF7070, false);
		} else {
			int dc = done ? 0xFFB8B8C8 : 0xFF8A8A9A;
			int descMax = right - tx - (done ? 12 : 0);
			gfx.text(this.font, UiKit.ellipsize(this.font, e.desc(), descMax), tx, y1 + 16, dc, false);
		}
		if (done) {
			String check = "✔";
			gfx.text(this.font, check, right - this.font.width(check), y1 + 16, 0xFF62E06A, true);
		}
	}

	/** Hint button rect {x1, y1, x2, y2} for a card whose right edge is x2 (button grows left to fit). */
	int[] achHintRect(int cardX2, int cardY1) {
		String label = hintAvailable() ? "Reveal hint" : "Hint in " + hintCountdown();
		int x2 = cardX2 - 6;
		return new int[] { x2 - this.font.width(label) - 8, cardY1 + 14, x2, cardY1 + 25 };
	}

	static void drawPadlock(GuiGraphicsExtractor gfx, int x, int y, int color) {
		gfx.fill(x + 5, y + 2, x + 11, y + 3, color);
		gfx.fill(x + 4, y + 3, x + 5, y + 8, color);
		gfx.fill(x + 11, y + 3, x + 12, y + 8, color);
		gfx.fill(x + 3, y + 8, x + 13, y + 15, color);
		gfx.fill(x + 7, y + 10, x + 9, y + 13, 0xFF101018);
	}

	java.util.List<Component> achTooltip(AchievementList.Entry e) {
		java.util.List<Component> out = new java.util.ArrayList<>();
		boolean done = achDone(e);
		out.add(done ? AchievementText.titleComponent(e, false) : Component.literal(e.name()).withColor(0xC0C0D0));
		int tierRgb = e.tier() == AchievementList.IMPOSSIBLE ? 0xB070FF : AchievementList.TIER_COLORS[e.tier()] & 0xFFFFFF;
		out.add(Component.literal(AchievementList.TIER_NAMES[e.tier()]).withColor(tierRgb)
			.append(Component.literal("  ·  " + ACH_CATS[achCategory(e)]).withColor(0x8A8AA0)));
		if (achHidden(e)) {
			out.add(Component.literal("Hidden until you unlock it or reveal a hint.").withColor(0x8A8AA0));
			out.add(Component.literal(hintAvailable() ? "You have a hint available today."
				: "Next hint in " + hintCountdown() + ".").withColor(0xFFE27A));
		} else {
			out.add(Component.literal(e.desc()).withColor(0xD0D0E0));
		}
		if (e.kind() != AchievementList.Kind.EVENT || Achievements.counterValue(e) >= 0) {
			out.add(Component.literal(Achievements.progressText(e)).withColor(0xA0A0B4));
		}
		out.add(done ? Component.literal("✔ Unlocked").withColor(0x62E06A)
			: Component.literal("Locked").withColor(0x8A8AA0));
		if (done) {
			out.add(Component.literal(achRelockArmed(e) ? "Right-click again to lock it."
				: "Right-click twice to lock it again.").withColor(0x6A6A80));
		}
		return out;
	}

	/** Chip and hint clicks for the achievements tab. */
	boolean achClick(double mx, double my) {
		AchLayout l = achLayout();
		for (AchChip c : l.chips()) {
			if (mx >= c.x1() && mx < c.x2() && my >= c.y1() && my < c.y2()) {
				if (c.filter() == ACH_RESET) {
					playClick();
					if (achResetArmed()) {
						achResetArmedUntil = 0L;
						NucleusMod.SPEEDRUN.resetAchievements();
						Achievements.recheck(false);
						com.nucleus.client.ModChat.chat(Minecraft.getInstance(),
							Component.literal("§b[NUT] §7All achievements reset."));
					} else {
						achResetArmedUntil = System.currentTimeMillis() + 4000L;
					}
					return true;
				}
				if (achFilter != c.filter()) {
					achFilter = c.filter();
					achScroll = 0;
					playClick();
				}
				return true;
			}
		}
		if (my < l.viewTop() || my >= l.viewBottom()) {
			return false;
		}
		int top = l.viewTop() - achScroll;
		for (AchCard c : l.cards()) {
			if (!achHidden(c.e())) {
				continue;
			}
			int[] r = achHintRect(c.x2(), top + c.y1());
			if (mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3]) {
				if (hintAvailable()) {
					NucleusMod.SPEEDRUN.revealedHints.add(c.e().id());
					NucleusMod.SPEEDRUN.hintDay = hintTodayUtc();
					NucleusMod.SPEEDRUN.save();
					playClick();
				}
				return true;
			}
		}
		return false;
	}

	/** Right-click on an unlocked card: arms it, a second right-click locks it again. */
	boolean achRightClick(double mx, double my) {
		AchLayout l = achLayout();
		if (my < l.viewTop() || my >= l.viewBottom()) {
			return false;
		}
		int top = l.viewTop() - achScroll;
		for (AchCard c : l.cards()) {
			if (mx < c.x1() || mx >= c.x2() || my < top + c.y1() || my >= top + c.y2()) {
				continue;
			}
			if (!achDone(c.e())) {
				return true;
			}
			playClick();
			if (!achRelockArmed(c.e())) {
				achRelockArmed = c.e().id();
				achRelockArmedUntil = System.currentTimeMillis() + 4000L;
				return true;
			}
			achRelockArmed = null;
			boolean locked = Achievements.relock(c.e().id());
			com.nucleus.client.ModChat.chat(Minecraft.getInstance(), Component.literal(locked
				? "§b[NUT] §7Locked again: §f" + c.e().name()
				: "§b[NUT] §f" + c.e().name() + " §7is still earned by your current stats, so it stays unlocked."));
			return true;
		}
		return false;
	}

	void playClick() {
		try {
			Minecraft.getInstance().getSoundManager().play(
				net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
					net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}
	/** Centre of the content panel (everything on a tab is laid out around it). */
	int contentCx() {
		if (contentX2 <= contentX1) {
			layout();
		}
		return (contentX1 + contentX2) / 2;
	}

	/** "More below": a dark fade over the viewport's bottom edge and a pulsing arrow in the panel corner. */
	void drawScrollHint(GuiGraphicsExtractor gfx) {
		int bottom = this.height - 47;
		gfx.fillGradient(contentX1 + 1, bottom - 12, contentX2 - 1, bottom, 0x00000000, 0xC00C0C16);
		float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 220.0));
		int a = (int) (0x70 + 0x8F * pulse);
		gfx.text(this.font, "▼", contentX2 - 12, bottom - 10 + (int) (pulse * 2), (a << 24) | tabAccent(currentTab), true);
	}

	/** Countdown to the next UTC midnight, when the daily hint refreshes. */
	/** Time left until the next hint, e.g. "5h 3m" (callers add the "Hint in" wording). */
	static String hintCountdown() {
		long ms = 86400000L - (System.currentTimeMillis() % 86400000L);
		long h = ms / 3600000L;
		long m = (ms % 3600000L) / 60000L;
		if (h > 0) {
			return h + "h " + m + "m";
		}
		if (m > 0) {
			return m + "m";
		}
		return Math.max(1L, ms / 1000L) + "s";
	}

	static final String[] ACH_CATS = {
		"Runs", "Speed", "Loot", "Wheel", "Streaks", "Bal", "RNGdle", "Mines", "Secrets"
	};

	/** Sidebar when there is room for it next to the content, else a top tab row. */
	void layout() {
		sidebar = this.width >= SIDE_X + SIDE_W + 6 + CONTENT_MIN_W + 6;
		contentX1 = sidebar ? SIDE_X + SIDE_W + 6 : 6;
		contentX2 = this.width - 6;
		panelTop = sidebar ? 46 : 61;
		contentTop = panelTop + 6;
		contentZoom = pickZoom();
	}

	static int tabAccent(Tab t) {
		return switch (t) {
			case RUN -> 0x62E06A;
			case HOLLOWS -> 0x4FD6C8;
			case WHEEL -> 0xFFD34A;
			case LOOK -> 0xC77DFF;
			case ACHIEVEMENTS -> 0xFF66CC;
		};
	}

	float pickZoom() {
		int contentW = contentX2 - contentX1;
		float max = Math.min((contentW - 8) / (float) ZOOM_NEED_W,
			(this.height - 48 - contentTop) / (float) ZOOM_NEED_H);
		// Only zooms that land on whole screen pixels, or every letter in
		// the settings goes uneven (GUI scale 4: 1.25x; 3: 1.33x; 2: none).
		float z = com.nucleus.client.ui.PixelScale.floor(Math.min(ZOOM + 0.1f, max));
		return z < 1.05f ? 1f : z;
	}

}
