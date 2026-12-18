package com.nucleus.client.jackpot;

import com.nucleus.NucleusLog;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.nucleus.NucleusMod;
import static com.nucleus.client.jackpot.JackpotSounds.*;
import static com.nucleus.client.jackpot.JackpotWheel.*;
import static com.nucleus.client.jackpot.JackpotAnimation.*;
import static com.nucleus.client.jackpot.JackpotGeometry.*;
import static com.nucleus.client.jackpot.JackpotPreview.*;
import static com.nucleus.client.jackpot.JackpotView.*;
import com.nucleus.client.divan.DyeCelebration;

/**
 * Item icons shown on the wheel and in the reveal: each drop's ItemStack,
 * built once and cached (flawless gems follow the gem in the loot line).
 */
public final class JackpotItems {
	private JackpotItems() {
	}

	static ItemStack alloyStack;
	static ItemStack clawStack;
	static ItemStack jadeStack;
	static ItemStack jaderaldStack;
	static ItemStack fragmentStack;
	static ItemStack mixtureStack;
	static ItemStack flawlessStack;
	static ItemStack pearlStack;

	static ItemStack pearlStack() {
		synchronized (JackpotAnimation.class) {
			if (pearlStack == null) {
				// NEU PRECIOUS_PEARL: paper base wearing Hypixel's own pearl
				// model (real look with the server pack on).
				ItemStack s = new ItemStack(Items.PAPER);
				s.set(DataComponents.CUSTOM_NAME, Component.literal("§5Precious Pearl"));
				try {
					s.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath(
						"hypixel_skyblock", "item/power_stones/precious_pearl"));
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				pearlStack = s;
			}
			return pearlStack;
		}
	}

	/** Specific gem for the flawless totem (parsed from the loot line). */
	static String flawlessName = "Flawless Gemstone";
	static String flawlessGem = "ruby";

	public static void setFlawless(String name, String gemId) {
		if (name != null && !name.isBlank()) {
			flawlessName = name;
		}
		if (gemId != null && gemId.matches("[a-z]+")) {
			flawlessGem = gemId;
		}
	}

	static ItemStack alloyStack() {
		synchronized (JackpotAnimation.class) {
			if (alloyStack == null) {
				// NEU DIVAN_ALLOY: paper base wearing Hypixel's own alloy
				// model. With the server pack on Hypixel this renders as the
				// actual Divan's Alloy; without it, plain paper (same as the
				// real item behaves).
				ItemStack s = new ItemStack(Items.PAPER);
				s.set(DataComponents.CUSTOM_NAME, Component.literal("§6Divan's Alloy"));
				try {
					s.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath(
						"hypixel_skyblock", "item/uncategorized/divans_alloy"));
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				alloyStack = s;
			}
			return alloyStack;
		}
	}

	static ItemStack clawStack() {
		synchronized (JackpotAnimation.class) {
			if (clawStack == null) {
				// NEU PET_ITEM_QUICK_CLAW, skull, no slim metadata on its skin.
				clawStack = DyeCelebration.head(
					"6312a5a12ecb24d6852db388e6a34721cc67f522ccde7e824b9f75e95036ac93",
					"490f6025-7f41-322a-9c7a-9d1cf91ee0ae", "§6Quick Claw", false);
			}
			return clawStack;
		}
	}

	static ItemStack jadeStack() {
		synchronized (JackpotAnimation.class) {
			if (jadeStack == null) {
				// NEU DYE_JADE, skull with slim skin metadata.
				jadeStack = DyeCelebration.head(
					"8b215ff671f111e98d17a473fda8e5e9d0425ccd6e79426654ccb55f3f0cc652",
					"166f868f-8eee-3af1-8a93-9b94b06ec041", "§2Jade Dye", true);
			}
			return jadeStack;
		}
	}

	static ItemStack jaderaldStack() {
		synchronized (JackpotAnimation.class) {
			if (jaderaldStack == null) {
				// NEU JADERALD: paper base wearing Hypixel's own jaderald
				// model (real look with the server pack on).
				ItemStack s = new ItemStack(Items.PAPER);
				s.set(DataComponents.CUSTOM_NAME, Component.literal("§9Jaderald"));
				try {
					s.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath(
						"hypixel_skyblock", "item/reforge_stones/jaderald"));
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				jaderaldStack = s;
			}
			return jaderaldStack;
		}
	}

	static ItemStack fragmentStack() {
		synchronized (JackpotAnimation.class) {
			if (fragmentStack == null) {
				// NEU DIVAN_FRAGMENT: paper base wearing Hypixel's own
				// fragment model (real look with the server pack on).
				ItemStack s = new ItemStack(Items.PAPER);
				s.set(DataComponents.CUSTOM_NAME, Component.literal("§5Divan Fragment"));
				try {
					s.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath(
						"hypixel_skyblock", "item/uncategorized/divan_fragment"));
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				fragmentStack = s;
			}
			return fragmentStack;
		}
	}

	static ItemStack mixtureStack() {
		synchronized (JackpotAnimation.class) {
			if (mixtureStack == null) {
				// NEU GEMSTONE_MIXTURE: paper base wearing Hypixel's own
				// mixture model (real look with the server pack on).
				ItemStack s = new ItemStack(Items.PAPER);
				s.set(DataComponents.CUSTOM_NAME, Component.literal("§9Gemstone Mixture"));
				try {
					s.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath(
						"hypixel_skyblock", "item/uncategorized/gemstone_mixture"));
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				mixtureStack = s;
			}
			return mixtureStack;
		}
	}

	static ItemStack flawlessStack() {
		String name;
		String gem;
		synchronized (JackpotAnimation.class) {
			name = flawlessName;
			gem = flawlessGem;
		}
		// NEU FLAWLESS_<GEM>_GEM form: paper base wearing Hypixel's own
		// per-gem model (real look with the server pack on).
		ItemStack s = new ItemStack(Items.PAPER);
		s.set(DataComponents.CUSTOM_NAME, Component.literal("§5" + name + " Gemstone"));
		try {
			s.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath(
				"hypixel_skyblock", "item/collections/gemstone/" + gem + "/flawless_" + gem + "_gem"));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return s;
	}
}
