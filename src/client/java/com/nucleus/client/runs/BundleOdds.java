package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;

import com.nucleus.SpeedrunStore;

/**
 * The Crystal Nucleus loot bundle's official odds, and how lucky your own
 * bundles were against them. No UI, so it can be tested.
 *
 * <p>Source: the Hypixel SkyBlock wiki's "Crystal Nucleus Drop Chances"
 * table (total weight 307,212). Each bundle makes 14-20 random rolls (17 on
 * average), more with Miner's Blessing, High Roller, the Mole and the box
 * attributes (17-23 plus a bonus, 20.65 on average at most). Each roll picks
 * one entry by weight; 1 roll in 100,000 is a Jade Dye instead. On top come
 * one of each Fine Ruby, Amethyst, Jade, Amber, Sapphire and Topaz.
 *
 * <p>Chat shows each item once with the amount added up, so rolls can only
 * be counted for items with one stack size per roll. Flawed gems, Treasurite
 * and the guaranteed Fine gems can't be split back into rolls: they count
 * for the bundle's value but get no luck row.
 */
public final class BundleOdds {
	private BundleOdds() {
	}

	public static final int TOTAL_WEIGHT = 307_212;
	/** Chance per roll that it's replaced by a Jade Dye. */
	public static final double JADE_DYE_PER_ROLL = 0.00001;
	/** Rolls per bundle without any perks (14 + 0..6). */
	public static final double BASE_ROLLS = 17.0;
	/** Bundles needed before the measured roll count is used. */
	public static final int MIN_BUNDLES_TO_MEASURE = 20;
	/** Used until enough bundles were seen: Miner's Blessing, High Roller and a level 100 Mole. */
	public static final double DEFAULT_ROLLS = 20.0;

	/** One table entry: item id, amount per roll, weight. */
	record Entry(String id, int amount, int weight) {
	}

	static final List<Entry> TABLE = List.of(
		new Entry("FLAWLESS_JASPER_GEM", 1, 5),
		new Entry("FLAWLESS_RUBY_GEM", 1, 15),
		new Entry("FLAWLESS_AMETHYST_GEM", 1, 15),
		new Entry("FLAWLESS_JADE_GEM", 1, 15),
		new Entry("FLAWLESS_AMBER_GEM", 1, 15),
		new Entry("FLAWLESS_SAPPHIRE_GEM", 1, 15),
		new Entry("FLAWLESS_TOPAZ_GEM", 1, 15),
		new Entry("DIVAN_ALLOY", 1, 17),
		new Entry("PET_ITEM_QUICK_CLAW", 1, 50),
		new Entry("FINE_JASPER_GEM", 1, 200),
		new Entry("TREASURITE", 10, 200),
		new Entry("RECALL_POTION", 1, 250),
		new Entry("WISHING_COMPASS", 3, 500),
		new Entry("PRECIOUS_PEARL", 1, 500),
		new Entry("CLAW_FOSSIL", 1, 500),
		new Entry("FLAWED_JASPER_GEM", 32, 700),
		new Entry("GEMSTONE_MIXTURE", 1, 700),
		new Entry("ENCHANTMENT_FORTUNE_4", 1, 700),
		new Entry("ESSENCE_GOLD", 10, 750),
		new Entry("ESSENCE_DIAMOND", 10, 750),
		new Entry("FINE_RUBY_GEM", 1, 900),
		new Entry("FINE_AMETHYST_GEM", 1, 900),
		new Entry("FINE_JADE_GEM", 1, 900),
		new Entry("FINE_AMBER_GEM", 1, 900),
		new Entry("FINE_SAPPHIRE_GEM", 1, 900),
		new Entry("FINE_TOPAZ_GEM", 1, 900),
		new Entry("JADERALD", 1, 1450),
		new Entry("DWARVEN_OS_GEMSTONE_GRAHAMS", 1, 1450),
		new Entry("FLAWED_RUBY_GEM", 40, 2000),
		new Entry("FLAWED_AMETHYST_GEM", 40, 2000),
		new Entry("FLAWED_JADE_GEM", 40, 2000),
		new Entry("FLAWED_AMBER_GEM", 40, 2000),
		new Entry("FLAWED_SAPPHIRE_GEM", 40, 2000),
		new Entry("FLAWED_TOPAZ_GEM", 40, 2000),
		new Entry("FLAWED_JASPER_GEM", 24, 2000),
		new Entry("TREASURITE", 5, 2000),
		new Entry("RUBY_CRYSTAL", 1, 2500),
		new Entry("JASPER_CRYSTAL", 1, 2500),
		new Entry("HELIX", 1, 4000),
		new Entry("ENCHANTMENT_LAPIDARY_1", 1, 4000),
		new Entry("FLAWED_RUBY_GEM", 24, 5000),
		new Entry("FLAWED_AMETHYST_GEM", 24, 5000),
		new Entry("FLAWED_JADE_GEM", 24, 5000),
		new Entry("FLAWED_AMBER_GEM", 24, 5000),
		new Entry("FLAWED_SAPPHIRE_GEM", 24, 5000),
		new Entry("FLAWED_TOPAZ_GEM", 24, 5000),
		new Entry("FLAWED_JASPER_GEM", 12, 5000),
		new Entry("PREHISTORIC_EGG", 1, 5000),
		new Entry("DIVAN_FRAGMENT", 1, 6000),
		new Entry("OIL_BARREL", 1, 8000),
		new Entry("FLAWED_RUBY_GEM", 12, 10000),
		new Entry("FLAWED_AMETHYST_GEM", 12, 10000),
		new Entry("FLAWED_JADE_GEM", 12, 10000),
		new Entry("FLAWED_AMBER_GEM", 12, 10000),
		new Entry("FLAWED_SAPPHIRE_GEM", 12, 10000),
		new Entry("FLAWED_TOPAZ_GEM", 12, 10000),
		new Entry("FLAWED_JASPER_GEM", 6, 10000),
		new Entry("PICKONIMBUS", 1, 10000),
		new Entry("BOB_OMB", 20, 10000),
		new Entry("FLAWED_RUBY_GEM", 6, 20000),
		new Entry("FLAWED_AMETHYST_GEM", 6, 20000),
		new Entry("FLAWED_JADE_GEM", 6, 20000),
		new Entry("FLAWED_AMBER_GEM", 6, 20000),
		new Entry("FLAWED_SAPPHIRE_GEM", 6, 20000),
		new Entry("FLAWED_TOPAZ_GEM", 6, 20000));

	/** One of each of these comes with every bundle, on top of the rolls. */
	static final List<String> GUARANTEED = List.of(
		"FINE_RUBY_GEM", "FINE_AMETHYST_GEM", "FINE_JADE_GEM", "FINE_AMBER_GEM", "FINE_SAPPHIRE_GEM", "FINE_TOPAZ_GEM");

	public static final String JADE_DYE = "DYE_JADE";

	/** Names for items you haven't got yet (got ones use the name from chat). */
	private static final Map<String, String> NAMES = Map.ofEntries(
		Map.entry("FLAWLESS_JASPER_GEM", "Flawless Jasper Gemstone"),
		Map.entry("FLAWLESS_RUBY_GEM", "Flawless Ruby Gemstone"),
		Map.entry("FLAWLESS_AMETHYST_GEM", "Flawless Amethyst Gemstone"),
		Map.entry("FLAWLESS_JADE_GEM", "Flawless Jade Gemstone"),
		Map.entry("FLAWLESS_AMBER_GEM", "Flawless Amber Gemstone"),
		Map.entry("FLAWLESS_SAPPHIRE_GEM", "Flawless Sapphire Gemstone"),
		Map.entry("FLAWLESS_TOPAZ_GEM", "Flawless Topaz Gemstone"),
		Map.entry("DIVAN_ALLOY", "Divan's Alloy"),
		Map.entry("PET_ITEM_QUICK_CLAW", "Quick Claw"),
		Map.entry("FINE_JASPER_GEM", "Fine Jasper Gemstone"),
		Map.entry("RECALL_POTION", "Recall Potion"),
		Map.entry("WISHING_COMPASS", "Wishing Compass"),
		Map.entry("PRECIOUS_PEARL", "Precious Pearl"),
		Map.entry("CLAW_FOSSIL", "Claw Fossil"),
		Map.entry("GEMSTONE_MIXTURE", "Gemstone Mixture"),
		Map.entry("ENCHANTMENT_FORTUNE_4", "Enchanted Book (Fortune IV)"),
		Map.entry("ESSENCE_GOLD", "Gold Essence"),
		Map.entry("ESSENCE_DIAMOND", "Diamond Essence"),
		Map.entry("JADERALD", "Jaderald"),
		Map.entry("DWARVEN_OS_GEMSTONE_GRAHAMS", "Dwarven O's Gemstone Grahams"),
		Map.entry("RUBY_CRYSTAL", "Ruby Crystal"),
		Map.entry("JASPER_CRYSTAL", "Jasper Crystal"),
		Map.entry("HELIX", "Helix Fossil"),
		Map.entry("ENCHANTMENT_LAPIDARY_1", "Enchanted Book (Lapidary I)"),
		Map.entry("PREHISTORIC_EGG", "Prehistoric Egg"),
		Map.entry("DIVAN_FRAGMENT", "Divan Fragment"),
		Map.entry("OIL_BARREL", "Oil Barrel"),
		Map.entry("PICKONIMBUS", "Pickonimbus 2000"),
		Map.entry("BOB_OMB", "Bob-omb"),
		Map.entry(JADE_DYE, "Jade Dye"));

	/** Display name for an item id. */
	public static String name(String id) {
		return NAMES.getOrDefault(id, id);
	}

	/** Items whose rolls can be counted from chat: id -> amount per roll. Jade Dye included. */
	private static final Map<String, Integer> COUNTABLE = new LinkedHashMap<>();
	/** Weight per countable item (Jade Dye has none: see {@link #perRoll}). */
	private static final Map<String, Integer> WEIGHT = new HashMap<>();

	static {
		Map<String, Integer> entries = new HashMap<>();
		for (Entry e : TABLE) {
			entries.merge(e.id(), 1, Integer::sum);
			WEIGHT.merge(e.id(), e.weight(), Integer::sum);
		}
		for (Entry e : TABLE) {
			if (entries.get(e.id()) == 1 && !GUARANTEED.contains(e.id())) {
				COUNTABLE.put(e.id(), e.amount());
			}
		}
		COUNTABLE.put(JADE_DYE, 1);
	}

	/** True if this item gets a luck row (its rolls can be counted). */
	public static boolean countable(String id) {
		return COUNTABLE.containsKey(id);
	}

	/** Every item with a luck row, in table order (rarest first). */
	public static List<String> countableIds() {
		return new ArrayList<>(COUNTABLE.keySet());
	}

	/** Chance that one roll is this item (all its table entries together). */
	public static double perRoll(String id) {
		if (JADE_DYE.equals(id)) {
			return JADE_DYE_PER_ROLL;
		}
		Integer w = WEIGHT.get(id);
		return w == null ? 0 : (1 - JADE_DYE_PER_ROLL) * w / TOTAL_WEIGHT;
	}

	/** How many rolls a total amount stands for (0 for items that can't be counted). */
	public static long rollsOf(String id, long amount) {
		Integer per = COUNTABLE.get(id);
		return per == null || per <= 0 ? 0 : amount / per;
	}

	/**
	 * Rolls per bundle worked out from your own bundles: the countable items
	 * you got, divided by the share of rolls they make up. {@code -1} with
	 * fewer than {@link #MIN_BUNDLES_TO_MEASURE} bundles.
	 */
	public static double measuredRolls(List<SpeedrunStore.RunRecord> history) {
		int bundles = 0;
		long rolls = 0;
		for (SpeedrunStore.RunRecord r : history) {
			if (r.loot == null || r.loot.isEmpty()) {
				continue;
			}
			bundles++;
			for (String line : r.loot) {
				DropPrices.Line l = DropPrices.parse(line);
				if (l != null && !JADE_DYE.equals(l.id())) {
					rolls += rollsOf(l.id(), l.amount());
				}
			}
		}
		if (bundles < MIN_BUNDLES_TO_MEASURE) {
			return -1;
		}
		double share = 0;
		for (String id : COUNTABLE.keySet()) {
			if (!JADE_DYE.equals(id)) {
				share += perRoll(id);
			}
		}
		return rolls / (share * bundles);
	}

	/**
	 * Rolls per bundle to use: the player's choice in hundredths (1700 =
	 * 17), or for 0 (Auto) the measured value, else {@link #DEFAULT_ROLLS}.
	 */
	public static double rollsToUse(int settingHundredths, double measured) {
		if (settingHundredths > 0) {
			return settingHundredths / 100.0;
		}
		return measured > 0 ? measured : DEFAULT_ROLLS;
	}

	/** Coins an average bundle is worth at these rolls: every entry by its chance, plus the guaranteed gems. */
	public static double expectedBundleValue(double rolls, ToLongFunction<String> unitPrice) {
		double v = 0;
		for (Entry e : TABLE) {
			v += rolls * (1 - JADE_DYE_PER_ROLL) * e.weight() / TOTAL_WEIGHT * e.amount() * unitPrice.applyAsLong(e.id());
		}
		v += rolls * JADE_DYE_PER_ROLL * unitPrice.applyAsLong(JADE_DYE);
		for (String id : GUARANTEED) {
			v += unitPrice.applyAsLong(id);
		}
		return v;
	}

	/**
	 * One luck row: rolls you got, rolls expected over the same bundles,
	 * and bundles per drop at these rolls ("1 in N runs").
	 */
	public record Row(String id, long got, double expected, double runsPerDrop) {
		/** Got divided by expected; -1 when there's nothing to compare yet. */
		public double luck() {
			if (expected <= 0 || (got == 0 && expected < 1)) {
				return -1;
			}
			return got / expected;
		}
	}

	/** Luck rows for every countable item over these bundles, rarest first. */
	public static List<Row> rows(DropTotals.Result result, double rolls) {
		Map<String, Long> got = new HashMap<>();
		for (DropTotals.Row r : result.rows()) {
			got.put(r.id(), r.count());
		}
		List<Row> out = new ArrayList<>();
		for (String id : COUNTABLE.keySet()) {
			double p = perRoll(id);
			double perBundle = 1 - Math.pow(1 - p, rolls);
			out.add(new Row(id, rollsOf(id, got.getOrDefault(id, 0L)), result.runs() * rolls * p,
				perBundle > 0 ? 1 / perBundle : 0));
		}
		out.sort((a, b) -> Double.compare(perRoll(a.id()), perRoll(b.id())));
		return out;
	}
}
