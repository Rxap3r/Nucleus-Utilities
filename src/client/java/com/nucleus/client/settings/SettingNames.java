package com.nucleus.client.settings;

/**
 * Names of the settings (and their choices) that show in more than one
 * menu: the settings pages, Quick setup and Run History. Each place takes
 * the name from here, so a setting is called the same everywhere.
 */
public final class SettingNames {
	private SettingNames() {
	}

	/** When you farm the Scavenged tools ({@code runToolTime}). */
	public static final String TOOL_FARMING = "Tool farming";
	public static final String BEFOREHAND = "Beforehand";
	public static final String DURING_RUN = "During the run";
	public static final String BEFOREHAND_TIP = "You farm tools before the run. Your time per\ntool set is added to the timer when you pick\nup the Jade Crystal.";
	public static final String DURING_RUN_TIP = "You farm tools while the timer runs, so\nnothing is added. Only when Jade is your\nfirst crystal does the timer start with your\ntime per tool set.";

	/** {@code toolSetSeconds}. */
	public static final String TOOL_SET_TIME = "Time per tool set";
	/** {@code runTimesWithTools}. */
	public static final String TIMES_WITH_TOOLS = "Times with tools";

	/** What Professor Robot gets ({@code nucleusUsesApparatus}). */
	public static final String ROBOT = "Robot hand-in";
	public static final String ROBOT_PARTS = "6 robot parts";
	public static final String APPARATUS = "Apparatus";
	public static final String ROBOT_PARTS_TIP = "You give Professor Robot the six parts\none by one. Run costs count all six.";
	public static final String APPARATUS_TIP = "You give Professor Robot one Precursor\nApparatus. Run costs count that instead\nof the six parts.";

	/** {@code costGoblinEgg}. */
	public static final String EGG = "Goblin Egg";
	public static final String EGG_OWN = "I get it myself";
	public static final String EGG_BUY = "I buy it";
	public static final String EGG_OWN_TIP = "From the Goblin Queen's Den.\nIt isn't counted as a run cost.";
	public static final String EGG_BUY_TIP = "The Goblin Egg's price is taken off\neach run's profit.";

	/** {@code costPriceMode}. */
	public static final String COST_PRICE = "Pay run costs at";
	public static final String INSTANT_BUY = "Instant-buy";
	public static final String BUY_ORDER = "Buy order";

	/** {@code lootPriceMode}. */
	public static final String LOOT_PRICE = "Value loot at";
	public static final String SELL_OFFER = "Sell offer";
	public static final String SELL_INSTANTLY = "Sell instantly";

	/** "Robot hand-in: Apparatus": a setting with its current choice. */
	public static String with(String name, String choice) {
		return name + ": " + choice;
	}

	public static String robot(boolean apparatus) {
		return with(ROBOT, apparatus ? APPARATUS : ROBOT_PARTS);
	}
}
