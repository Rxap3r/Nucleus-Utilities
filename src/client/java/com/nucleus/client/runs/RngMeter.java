package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.nucleus.NucleusLog;
import com.nucleus.NucleusMod;
import com.nucleus.client.ModChat;

/**
 * The Crystal Nucleus RNG meter: how much Nucleus XP is stored, the
 * selected drop, and how many runs are left until it's guaranteed.
 *
 * <p>Hypixel shows the meter only in its menu (SkyBlock Menu → Your Skills →
 * Mining → Heart of the Mountain → RNG Meter → Crystal Nucleus): no chat line
 * and no tab widget. So the mod reads that menu when the player opens it
 * (like its achievements sync), then counts on by itself: every finished
 * run adds 1,000 Nucleus XP, and getting the selected drop empties the
 * meter. Opening the menu again corrects any drift.
 *
 * <p>XP needed and the weight boost are from the SkyBlock wiki: the
 * selected item's weight is multiplied by {@code 1 + min(2 * stored /
 * required, 2)}, up to 3x, and it's guaranteed once the meter is full.
 */
public final class RngMeter {
	private RngMeter() {
	}

	/** Nucleus XP for one finished run. */
	public static final long XP_PER_RUN = 1000;

	/** Nucleus XP needed per selectable drop (item id -> XP). */
	static final Map<String, Long> REQUIRED = Map.ofEntries(
		Map.entry("PICKONIMBUS", 4_000L),
		Map.entry("PREHISTORIC_EGG", 8_000L),
		Map.entry("DIVAN_FRAGMENT", 8_000L),
		Map.entry("RUBY_CRYSTAL", 8_000L),
		Map.entry("JASPER_CRYSTAL", 10_000L),
		Map.entry("HELIX", 10_000L),
		Map.entry("ENCHANTMENT_LAPIDARY_1", 10_000L),
		Map.entry("DWARVEN_OS_GEMSTONE_GRAHAMS", 20_000L),
		Map.entry("JADERALD", 20_000L),
		Map.entry("ENCHANTMENT_FORTUNE_4", 35_000L),
		Map.entry("GEMSTONE_MIXTURE", 35_000L),
		Map.entry("PRECIOUS_PEARL", 50_000L),
		Map.entry("CLAW_FOSSIL", 50_000L),
		Map.entry("RECALL_POTION", 100_000L),
		Map.entry("PET_ITEM_QUICK_CLAW", 450_000L),
		Map.entry("DIVAN_ALLOY", 1_000_000L),
		Map.entry(BundleOdds.JADE_DYE, 2_500_000L));

	/** XP needed for a drop, or -1 if it isn't on the meter. */
	public static long required(String id) {
		Long r = id == null ? null : REQUIRED.get(id);
		return r == null ? -1 : r;
	}

	// ------------------------------------------------------------ status

	/**
	 * Where the meter stands. {@code xp} -1 = never synced; {@code target}
	 * null = no drop selected and no goal; {@code required} -1 = unknown
	 * drop. {@code selected}: the target is the drop picked in Hypixel's
	 * menu (only then are its odds boosted); false for a goal you're
	 * saving XP for without selecting it.
	 */
	public record Status(long xp, String target, long required, boolean selected, long perRun) {
		public Status(long xp, String target, long required) {
			this(xp, target, required, true, XP_PER_RUN);
		}

		public Status(long xp, String target, long required, boolean selected) {
			this(xp, target, required, selected, XP_PER_RUN);
		}

		public boolean synced() {
			return xp >= 0;
		}

		/** 0..1, or -1 without a target. */
		public double progress() {
			return required <= 0 || xp < 0 ? -1 : Math.min(1.0, xp / (double) required);
		}

		/** Runs until the drop is guaranteed (0 = next bundle), or -1. */
		public long runsLeft() {
			if (required <= 0 || xp < 0) {
				return -1;
			}
			long per = perRun > 0 ? perRun : XP_PER_RUN;
			long missing = Math.max(0, required - xp);
			return (missing + per - 1) / per;
		}

		/** Enough stored XP for the goal: selecting it would guarantee it. */
		public boolean ready() {
			return required > 0 && xp >= required;
		}

		/** How much likelier the drop is right now: 1x empty or not selected, 3x full. */
		public double boost() {
			if (required <= 0 || xp < 0 || !selected) {
				return 1;
			}
			return 1 + Math.min(2.0 * xp / required, 2.0);
		}
	}

	public static Status status() {
		var s = NucleusMod.SPEEDRUN;
		return status(s.rngXp, s.rngTarget, NucleusMod.CONFIG.rngGoal, xpPerRun());
	}

	static Status status(long xp, String selectedDrop, String goal) {
		return status(xp, selectedDrop, goal, XP_PER_RUN);
	}

	/** The goal (when set) wins over the selected drop. */
	static Status status(long xp, String selectedDrop, String goal, long perRun) {
		String g = goal == null || goal.isBlank() || required(goal) <= 0 ? null : goal;
		String target = g != null ? g : selectedDrop;
		return new Status(xp, target, required(target), target != null && target.equals(selectedDrop), perRun);
	}

	/** XP one run adds: measured from your menu syncs, else 1,000. */
	public static long xpPerRun() {
		long m = NucleusMod.SPEEDRUN.rngXpPerRun;
		return m > 0 ? m : XP_PER_RUN;
	}

	/**
	 * XP per run from two syncs {@code runs} runs apart, rounded to 10, or
	 * -1 when it can't be told (no runs, the meter emptied, or an odd value).
	 * A 10% faster meter (a shard) shows as 1,100.
	 */
	static long measurePerRun(long xpAtLastSync, long xpNow, int runs) {
		if (xpAtLastSync < 0 || runs <= 0 || xpNow <= xpAtLastSync) {
			return -1;
		}
		long per = Math.round((xpNow - xpAtLastSync) / (double) runs / 10.0) * 10;
		return per >= XP_PER_RUN && per <= 2 * XP_PER_RUN ? per : -1;
	}

	/** Goal choices for the settings button: "" (selected drop), then cheapest first. */
	public static List<String> goalChoices() {
		List<String> ids = new ArrayList<>(REQUIRED.keySet());
		ids.sort(java.util.Comparator.comparingLong((String id) -> REQUIRED.get(id)).thenComparing(BundleOdds::name));
		ids.add(0, "");
		return ids;
	}

	/** Short HUD line, e.g. "RNG: Divan's Alloy 31% • 688 runs". */
	public static String hudLine(Status st) {
		if (!st.synced()) {
			return "RNG meter: open it once to sync";
		}
		if (st.target() == null) {
			return "RNG meter: no drop selected";
		}
		String head = (st.selected() ? "RNG: " : "RNG goal: ") + BundleOdds.name(st.target()) + " ";
		if (st.required() <= 0) {
			return head + String.format(Locale.ROOT, "%,d XP", st.xp());
		}
		if (!st.selected() && st.ready()) {
			return head + "ready, select it";
		}
		long left = st.runsLeft();
		return head + Math.round(st.progress() * 100) + "% • "
			+ (left == 0 ? "guaranteed" : String.format(Locale.ROOT, "%,d run%s", left, left == 1 ? "" : "s"));
	}

	/**
	 * The chat line after a menu sync, e.g. "RNG goal: Divan's Alloy 17%
	 * stored • 751 runs left". Says what each number is: the percentage is
	 * stored XP, while the runs left also count an XP boost, so the two don't
	 * add up to 1,000 runs. The HUD keeps the short {@link #hudLine}.
	 */
	static String syncLine(Status st) {
		long left = st.runsLeft();
		if (left <= 0) {
			return hudLine(st);
		}
		return (st.selected() ? "RNG: " : "RNG goal: ") + BundleOdds.name(st.target()) + " "
			+ Math.round(st.progress() * 100) + "% stored • "
			+ String.format(Locale.ROOT, "%,d run%s left", left, left == 1 ? "" : "s");
	}

	/** Lines of the own RNG meter HUD. */
	public static String[] hudLines(Status st) {
		if (!st.synced()) {
			return new String[] { "RNG METER", "Open Hypixel's RNG Meter", "menu once to sync" };
		}
		if (st.target() == null) {
			return new String[] { "RNG METER", String.format(Locale.ROOT, "Stored: %,d XP", st.xp()),
				"No drop or goal set" };
		}
		String name = BundleOdds.name(st.target()) + (st.selected() ? "" : " (goal)");
		if (st.required() <= 0) {
			return new String[] { "RNG METER", name, String.format(Locale.ROOT, "%,d XP", st.xp()) };
		}
		String xpLine = String.format(Locale.ROOT, "%,d / %,d XP • %d%%", st.xp(), st.required(),
			Math.round(st.progress() * 100));
		String last;
		if (st.ready()) {
			last = st.selected() ? "Guaranteed next bundle" : "Ready: select it in the menu";
		} else {
			long left = st.runsLeft();
			double hours = hoursLeft(st, avgRunMs(NucleusMod.SPEEDRUN.runHistory)
				+ recentToolMs(NucleusMod.SPEEDRUN.runHistory));
			last = String.format(Locale.ROOT, "%,d run%s left", left, left == 1 ? "" : "s")
				+ (hours > 0 ? String.format(Locale.ROOT, " • ~%.0f h", Math.max(1, hours)) : "");
		}
		return new String[] { "RNG METER", name, xpLine, last };
	}

	/** Runs without a menu sync before the reminder, and again every this many. */
	public static final int REMIND_EVERY = 50;

	/** Whether this count of runs since the last sync gets the reminder (50, 100, 150...). */
	static boolean remindNow(int runsSinceSync) {
		return runsSinceSync > 0 && runsSinceSync % REMIND_EVERY == 0;
	}

	/**
	 * The Run History tile: {value, small note, shorter note for a narrow tile}. "31%" with
	 * "Divan's Alloy • 688 runs", "READY", or "--" before the first sync.
	 */
	public static String[] tile(Status st) {
		if (!st.synced()) {
			return new String[] { "--", "open the RNG Meter menu", "open the menu" };
		}
		String xp = RunProfit.coins(st.xp(), false) + " XP";
		if (st.target() == null) {
			return new String[] { xp, "no drop selected", "no drop" };
		}
		String name = BundleOdds.name(st.target());
		if (st.required() <= 0) {
			return new String[] { xp, name, name };
		}
		if (st.ready()) {
			return new String[] { "READY", name + (st.selected() ? " next bundle" : ": select it"),
				st.selected() ? "next bundle" : "select it" };
		}
		long left = st.runsLeft();
		String runs = String.format(Locale.ROOT, "%,d run%s", left, left == 1 ? "" : "s");
		return new String[] { Math.round(st.progress() * 100) + "%", name + " • " + runs, runs + " left" };
	}

	/** Tool farming time a run adds, going by the last 20 runs (like the average run time). */
	private static long recentToolMs(List<com.nucleus.SpeedrunStore.RunRecord> history) {
		return RunProfit.toolMsPerRun(history.subList(Math.max(0, history.size() - 20), history.size()));
	}

	/** Average time of your last 20 finished runs, or 0. */
	static long avgRunMs(List<com.nucleus.SpeedrunStore.RunRecord> history) {
		long sum = 0;
		int n = 0;
		for (int i = history.size() - 1; i >= 0 && n < 20; i--) {
			var r = history.get(i);
			if (!r.incomplete && r.totalMs > 0) {
				sum += r.totalMs;
				n++;
			}
		}
		return n == 0 ? 0 : sum / n;
	}

	/** Hours of running left at this average run time, or -1. */
	public static double hoursLeft(Status st, long avgRunMs) {
		long left = st.runsLeft();
		if (left < 0 || avgRunMs <= 0) {
			return -1;
		}
		return left * avgRunMs / 3_600_000.0;
	}

	// ------------------------------------------------------------ counting on

	/** A loot bundle appeared: the run that made it added 1,000 XP. */
	public static void onBundle() {
		var s = NucleusMod.SPEEDRUN;
		if (s.rngXp < 0) {
			return;
		}
		Status before = status();
		s.rngXp += xpPerRun();
		s.rngRunsSinceSync++;
		s.save();
		if (NucleusMod.CONFIG.rngSyncReminder && remindNow(s.rngRunsSinceSync)) {
			ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §7RNG meter not synced for §e"
				+ s.rngRunsSinceSync + " runs§7. Open Hypixel's RNG Meter menu once so its numbers stay exact."));
		}
		Status after = status();
		if (!after.selected() && after.ready() && !before.ready()) {
			ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §7You have enough Nucleus XP for §d"
				+ BundleOdds.name(after.target()) + "§7. Select it in the RNG Meter menu to get it from the next bundle."));
		}
	}

	/** One bundle loot line: getting the selected drop empties the meter. */
	public static void onLoot(String line) {
		var s = NucleusMod.SPEEDRUN;
		DropPrices.Line l = DropPrices.parse(line);
		if (l == null || s.rngTarget == null || s.rngXp < 0 || !s.rngTarget.equals(l.id())) {
			return;
		}
		s.rngXp = 0;
		s.save();
		ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §d" + BundleOdds.name(s.rngTarget)
			+ " §7dropped: your RNG meter starts again from 0. Open the RNG Meter menu to check it."));
	}

	// ------------------------------------------------------------ menu reading

	/** One menu item: its name and tooltip lines, colours removed. */
	public record MenuItem(String name, List<String> lore) {
	}

	/**
	 * What the menu showed: stored XP, the selected drop if its tooltip was
	 * visible, and whether the menu said outright that none is selected.
	 */
	public record MenuRead(long xp, String target, boolean noneSelected) {
	}

	private static final Pattern STORED = Pattern.compile("stored nucleus xp:\\s*([0-9][0-9,]*)");
	private static final Pattern ITEM_XP = Pattern.compile("nucleus xp:\\s*([0-9][0-9,]*)\\s*/\\s*([0-9][0-9,]*)");
	private static final Pattern SELECTED_DROP = Pattern.compile("selected (?:rng )?drop:\\s*(.+)");

	/**
	 * Reads the Crystal Nucleus RNG Meter menu, or null if these items
	 * aren't it (it must show Nucleus XP, so dungeon and slayer meters are
	 * never mixed up with it).
	 */
	public static MenuRead readMenu(List<MenuItem> items) {
		long stored = -1;
		long itemXp = -1;
		boolean noneSelected = false;
		String target = null;
		for (MenuItem it : items) {
			String name = clean(it.name());
			for (String raw : it.lore()) {
				String t = clean(raw);
				Matcher m = STORED.matcher(t);
				if (m.find()) {
					stored = Math.max(stored, num(m.group(1)));
					continue;
				}
				m = ITEM_XP.matcher(t);
				if (m.find()) {
					itemXp = Math.max(itemXp, num(m.group(1)));
				}
				if (t.contains("don't have an rng drop") || t.contains("dont have an rng drop")) {
					noneSelected = true;
				}
				m = SELECTED_DROP.matcher(t);
				if (m.find()) {
					String id = DropPrices.nameToId(m.group(1).trim());
					if (required(id) > 0) {
						target = id;
					}
				}
				// The selected drop's own tooltip: "SELECTED", "Click to deselect!".
				if (target == null && (t.equals("selected") || t.equals("selected!") || t.contains("click to deselect")
					|| t.contains("currently selected"))) {
					String id = DropPrices.nameToId(name);
					if (required(id) > 0) {
						target = id;
					}
				}
			}
		}
		long xp = stored >= 0 ? stored : itemXp;
		if (xp < 0) {
			return null;
		}
		return new MenuRead(xp, noneSelected ? null : target, noneSelected && target == null);
	}

	/** Lower case, no apostrophes or symbols, single spaces: matches {@link DropPrices#nameToId}. */
	static String clean(String s) {
		return s == null ? "" : s.toLowerCase(Locale.ROOT).replace("'", "").replace("’", "")
			.replaceAll("[^\\x20-\\x7e]", " ").replaceAll("\\s+", " ").trim();
	}

	private static long num(String s) {
		try {
			return Long.parseLong(s.replace(",", ""));
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private static int scanTick = 0;
	private static MenuRead lastAnnounced = null;

	/** Called every client tick: reads the RNG Meter menu while it's open. */
	public static void tick(Minecraft client) {
		if (++scanTick % 10 != 0 || client == null || client.player == null) {
			return;
		}
		if (!(client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> gs)) {
			lastAnnounced = null;
			return;
		}
		try {
			if (!clean(gs.getTitle().getString()).contains("rng meter")) {
				return;
			}
			List<MenuItem> items = new ArrayList<>();
			for (var slot : gs.getMenu().slots) {
				if (slot == null || !slot.hasItem()) {
					continue;
				}
				ItemStack stack = slot.getItem();
				var lore = stack.get(net.minecraft.core.component.DataComponents.LORE);
				List<String> lines = new ArrayList<>();
				if (lore != null) {
					for (Component c : lore.lines()) {
						lines.add(c.getString());
					}
				}
				items.add(new MenuItem(stack.getHoverName().getString(), lines));
			}
			MenuRead read = readMenu(items);
			if (read == null) {
				return;
			}
			apply(client, read);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/**
	 * Takes a menu reading. The overview menu doesn't show the selected
	 * drop's tooltip, so a reading without one keeps the known target
	 * unless the menu says none is selected.
	 */
	static void apply(Minecraft client, MenuRead read) {
		var s = NucleusMod.SPEEDRUN;
		String target = read.target();
		if (target == null && !read.noneSelected()) {
			target = s.rngTarget;
		}
		boolean changed = s.rngXp != read.xp() || !java.util.Objects.equals(s.rngTarget, target);
		long per = measurePerRun(s.rngXpAtSync, read.xp(), s.rngRunsSinceSync);
		if (per > 0 && per != s.rngXpPerRun) {
			s.rngXpPerRun = per;
			changed = true;
			if (per != XP_PER_RUN) {
				ModChat.chat(client, Component.literal(String.format(Locale.ROOT,
					"§b[NUT] §7Your RNG meter gains §d%,d XP §7per run (measured from the menu).", per)));
			}
		}
		if (s.rngXpAtSync != read.xp()) {
			s.rngXpAtSync = read.xp();
			changed = true;
		}
		s.rngXp = read.xp();
		s.rngTarget = target;
		s.rngSyncedAt = System.currentTimeMillis();
		s.rngRunsSinceSync = 0;
		if (changed) {
			s.save();
		}
		MenuRead shown = new MenuRead(s.rngXp, s.rngTarget, s.rngTarget == null);
		if (!shown.equals(lastAnnounced)) {
			lastAnnounced = shown;
			ModChat.chat(client, Component.literal("§b[NUT] §7RNG meter synced: §d" + syncLine(status())));
		}
	}

	/** Full readout for /nut rng. */
	public static List<String> describe() {
		Status st = status();
		List<String> out = new ArrayList<>();
		if (!st.synced()) {
			out.add("§7Open Hypixel's RNG Meter menu once (Heart of the Mountain → RNG Meter →");
			out.add("§7Crystal Nucleus) and the mod reads it; after that it counts each run.");
			return out;
		}
		if (st.target() == null) {
			out.add("§7Stored: §d" + String.format(Locale.ROOT, "%,d", st.xp()) + " Nucleus XP§7, no drop selected.");
			out.add("§8Set a goal drop in the settings (Run, HUD) to track one without selecting it.");
			return out;
		}
		out.add(st.selected() ? "§7Selected: §d" + BundleOdds.name(st.target())
			: "§7Goal: §d" + BundleOdds.name(st.target()) + " §8(not selected in the menu)");
		if (st.required() > 0) {
			out.add("§7Nucleus XP: §d" + String.format(Locale.ROOT, "%,d / %,d", st.xp(), st.required()) + " §7("
				+ Math.round(st.progress() * 100) + "%)");
			long left = st.runsLeft();
			double hours = hoursLeft(st, avgRunMs(NucleusMod.SPEEDRUN.runHistory) + recentToolMs(NucleusMod.SPEEDRUN.runHistory));
			out.add("§7Runs left: §e" + (left == 0 ? (st.selected() ? "none, the next bundle has it" : "none") : String.format(Locale.ROOT, "%,d", left))
				+ (hours > 0 && left > 0 ? String.format(Locale.ROOT, " §8(about %.0f h of runs)", Math.max(1, hours)) : ""));
			if (st.selected()) {
				out.add("§7Odds right now: §a" + String.format(Locale.ROOT, "%.2fx", st.boost()) + " §7normal");
			} else if (st.ready()) {
				out.add("§aEnough XP: select it in the RNG Meter menu to get it from the next bundle.");
			} else {
				out.add("§8Not selected, so normal odds for now; your XP keeps adding up.");
			}
		} else {
			out.add("§7Nucleus XP: §d" + String.format(Locale.ROOT, "%,d", st.xp()));
		}
		long per = xpPerRun();
		out.add("§7XP per run: §d" + String.format(Locale.ROOT, "%,d", per)
			+ (NucleusMod.SPEEDRUN.rngXpPerRun > 0 ? " §8(measured from your menu)"
				: " §8(not measured yet: open the menu again after a run)"));
		int since = NucleusMod.SPEEDRUN.rngRunsSinceSync;
		if (since > 0) {
			out.add("§8Counted on for " + since + " run" + (since == 1 ? "" : "s")
				+ " since the menu was last opened.");
		}
		return out;
	}
}
