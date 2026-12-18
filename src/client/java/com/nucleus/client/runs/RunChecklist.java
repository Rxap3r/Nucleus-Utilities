package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import com.nucleus.NucleusLog;
import com.nucleus.NucleusMod;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.hollows.PetAlert;

/**
 * Pre-run checklist: what a Nucleus run needs, checked against the items
 * in your inventory (sacks and storage aren't visible to the mod) and the
 * pet the mod last saw. {@link #evaluate} is plain logic for the tests;
 * {@link #current} reads the game.
 */
public final class RunChecklist {
	private RunChecklist() {
	}

	/** The six parts Professor Robot takes (or one Precursor Apparatus). */
	static final String[] ROBOT_PARTS = {
		"control switch", "electron transmitter", "ftx 3070", "robotron reflector", "superlite motor", "synthetic heart"
	};

	enum State { OK, MISSING, UNKNOWN, OPTIONAL_OFF }

	/** One checklist line: what it is, whether you have it, and a short detail. */
	record Check(String label, State state, String detail) {
	}

	/**
	 * The checklist for these item names (lower case, as shown on the items),
	 * and the current pet name (null when unknown).
	 */
	static List<Check> evaluate(List<String> itemNames, String pet) {
		List<Check> out = new ArrayList<>();
		out.add(has(itemNames, "goblin egg")
			? new Check("Goblin Egg", State.OK, "for King Yolkar")
			: new Check("Goblin Egg", State.MISSING, "King Yolkar needs one for the Amber Crystal"));

		if (has(itemNames, "precursor apparatus")) {
			out.add(new Check("Robot parts", State.OK, "Precursor Apparatus"));
		} else {
			List<String> missing = new ArrayList<>();
			for (String p : ROBOT_PARTS) {
				if (!has(itemNames, p)) {
					missing.add(title(p));
				}
			}
			int have = ROBOT_PARTS.length - missing.size();
			out.add(missing.isEmpty()
				? new Check("Robot parts", State.OK, "6/6 for Professor Robot")
				: new Check("Robot parts", State.MISSING, missing.size() <= 3
					? have + "/6, missing: " + String.join(", ", missing) + " (or a Precursor Apparatus)"
					: have + "/6 (bring a Precursor Apparatus or all six parts)"));
		}

		out.add(has(itemNames, "jungle key")
			? new Check("Jungle Key", State.OK, "opens the Jungle Temple")
			: new Check("Jungle Key", State.MISSING, "the Door Guardian needs one for the Amethyst Crystal"));

		out.add(has(itemNames, "metal detector")
			? new Check("Metal Detector", State.OK, "finds the Mines of Divan chests")
			: new Check("Metal Detector", State.OPTIONAL_OFF, "any Keeper in the Mines of Divan gives you one"));

		if (pet == null || pet.isBlank()) {
			out.add(new Check("Mole pet", State.UNKNOWN, "pet not seen yet (open the tab list or summon it)"));
		} else if (pet.toLowerCase(Locale.ROOT).contains("mole")) {
			out.add(new Check("Mole pet", State.OK, pet));
		} else {
			out.add(new Check("Mole pet", State.MISSING, "current pet: " + pet));
		}
		return out;
	}

	/**
	 * Recommended gear: never blocks a run, but each one saves time. Item
	 * names include worn armor. The guide explains why each one helps.
	 */
	static List<Check> gear(List<String> itemNames) {
		List<Check> out = new ArrayList<>();
		out.add(optional("Wither Cloak", has(itemNames, "wither cloak sword")));
		out.add(optional("Terminator", has(itemNames, "terminator")));
		int terror = count(itemNames, "terror");
		out.add(new Check("Terror armor", terror >= 4 ? State.OK : State.OPTIONAL_OFF, terror + "/4"));
		out.add(optional("Aspect of the Void", has(itemNames, "aspect of the void") || has(itemNames, "aspect of the end")));
		out.add(optional("Mining tool", has(itemNames, "drill") || has(itemNames, "pickaxe") || has(itemNames, "gauntlet")));
		out.add(optional("Wishing Compass", has(itemNames, "wishing compass")));
		return out;
	}

	private static Check optional(String label, boolean have) {
		return new Check(label, have ? State.OK : State.OPTIONAL_OFF, "");
	}

	/** True when no line is MISSING (an unknown pet or a missing Metal Detector doesn't block). */
	static boolean ready(List<Check> checks) {
		for (Check c : checks) {
			if (c.state() == State.MISSING) {
				return false;
			}
		}
		return true;
	}

	/** The checklist for the player right now. */
	static List<Check> current() {
		return evaluate(inventoryNames(), PetAlert.currentPet());
	}

	/** The recommended gear for the player right now. */
	static List<Check> currentGear() {
		return gear(inventoryNames());
	}

	/** Item names in the inventory, offhand and armor slots, lower case. */
	private static List<String> inventoryNames() {
		List<String> names = new ArrayList<>();
		Minecraft client = Minecraft.getInstance();
		try {
			if (client.player != null) {
				for (ItemStack stack : client.player.getInventory().getNonEquipmentItems()) {
					addName(names, stack);
				}
				addName(names, client.player.getOffhandItem());
				for (EquipmentSlot slot : new EquipmentSlot[] {
					EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
					addName(names, client.player.getItemBySlot(slot));
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return names;
	}

	private static void addName(List<String> names, ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return;
		}
		try {
			names.add(HollowsDetector.stripFormatting(stack.getHoverName().getString()).toLowerCase(Locale.ROOT));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	private static boolean has(List<String> names, String what) {
		for (String n : names) {
			if (n.contains(what)) {
				return true;
			}
		}
		return false;
	}

	private static int count(List<String> names, String what) {
		int n = 0;
		for (String name : names) {
			if (name.contains(what)) {
				n++;
			}
		}
		return n;
	}

	/** "ftx 3070" -> "FTX 3070", "control switch" -> "Control Switch". */
	static String title(String s) {
		StringBuilder b = new StringBuilder();
		for (String w : s.split(" ")) {
			if (!b.isEmpty()) {
				b.append(' ');
			}
			b.append(w.equals("ftx") ? "FTX" : Character.toUpperCase(w.charAt(0)) + w.substring(1));
		}
		return b.toString();
	}
}
