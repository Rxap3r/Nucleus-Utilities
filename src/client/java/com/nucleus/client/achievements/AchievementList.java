package com.nucleus.client.achievements;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import static com.nucleus.client.achievements.AchievementScanner.*;
import static com.nucleus.client.achievements.AchievementText.*;
import static com.nucleus.client.achievements.Achievements.*;

/**
 * The achievement catalogue: kinds, difficulty tiers with their colours, and
 * every achievement entry with its unlock threshold.
 */
public final class AchievementList {
	private AchievementList() {
	}

	public enum Kind {
		/** Unlocked by total completed runs reaching a threshold. */
		COUNT,
		/** Unlocked by best total run time at or under a threshold. */
		TIME,
		/** Unlocked by a one-off event. */
		EVENT
	}

	/** Decodes a Base64 string; keeps some entry texts out of plain sight in the source. */
	static String plain(String encoded) {
		return new String(java.util.Base64.getDecoder().decode(encoded), java.nio.charset.StandardCharsets.UTF_8);
	}

	public record Entry(String id, String name, String desc, int tier, Kind kind, long threshold) {
	}

	public static final int EASY = 0;
	public static final int MEDIUM = 1;
	public static final int CHALLENGING = 2;
	public static final int HARD = 3;
	public static final int VERY_HARD = 4;
	public static final int IMPOSSIBLE = 5;

	public static final String[] TIER_NAMES = {
		"Easy", "Medium", "Challenging", "Hard", "Very Hard", "Impossible"
	};
	public static final int[] TIER_COLORS = {
		0x5555FF, 0xFFFF55, 0xFFAA00, 0xFF5555, 0xFF55FF, 0x3A3A3A
	};
	/** Gradient end color per tier (start is TIER_COLORS). */
	public static final int[] TIER_GRADIENT_TO = {
		0x55FFFF, 0xFFD700, 0xFF5500, 0xFF0000, 0xAA55FF, 0x111111
	};

	public static final Entry[] ENTRIES = {
		new Entry("run1", "First Steps", "Complete your first Crystal Nucleus run",
			EASY, Kind.COUNT, 1),
		new Entry("run50", "Getting Warm", "Complete 50 Crystal Nucleus runs",
			MEDIUM, Kind.COUNT, 50),
		new Entry("run500", "Nucleus Regular", "Complete 500 Crystal Nucleus runs",
			CHALLENGING, Kind.COUNT, 500),
		new Entry("run1000", "Nucleus Veteran", "Complete 1,000 Crystal Nucleus runs",
			HARD, Kind.COUNT, 1000),
		new Entry("run10000", "Nucleus Legend", "Complete 10,000 Crystal Nucleus runs",
			VERY_HARD, Kind.COUNT, 10000),
		new Entry("run25000", "Nucleus Immortal", "Complete 25,000 Crystal Nucleus runs",
			IMPOSSIBLE, Kind.COUNT, 25000),
		new Entry("time600", "Sub Ten", "Finish a full run in under 10:00",
			EASY, Kind.TIME, 600_000),
		new Entry("time300", "Under Five", "Finish a full run in under 5:00",
			MEDIUM, Kind.TIME, 300_000),
		new Entry("time120", "Sub Two", "Finish a full run in under 2:00",
			CHALLENGING, Kind.TIME, 120_000),
		new Entry("time90", "Ninety Seconds", "Finish a full run in under 1:30",
			HARD, Kind.TIME, 90_000),
		new Entry("time60", "Sub Minute", "Finish a full run in under 1:00",
			VERY_HARD, Kind.TIME, 60_000),
		new Entry("g_fragment", "Divan Fragment", "Pull a Divan Fragment from a Nucleus bundle",
			EASY, Kind.EVENT, 0),
		new Entry("g_jaderald", "Jaderald", "Pull a Jaderald from a Nucleus bundle",
			MEDIUM, Kind.EVENT, 0),
		new Entry("g_claw", "Quick Claw", "Pull a Quick Claw from a Nucleus bundle",
			CHALLENGING, Kind.EVENT, 0),
		new Entry("g_alloy", "Divan's Alloy", "Pull a Divan's Alloy from a Nucleus bundle",
			HARD, Kind.EVENT, 0),
		new Entry("g_jade", "Jade Dye", "Pull a Jade Dye from a Nucleus bundle",
			IMPOSSIBLE, Kind.EVENT, 0),
		new Entry("dopamine", "Tool dye?", "1/25k chance on finding Divan treasure",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("slow", "Slow and steady", "Finish a crystal run slower than 1 hour",
			HARD, Kind.EVENT, 0),
		new Entry("why", "Why", "Give King Yolkar a Blue Goblin Egg",
			EASY, Kind.EVENT, 0),
		new Entry("terraria", "Is that a terraria reference?", "Obtain a Recall Potion",
			MEDIUM, Kind.EVENT, 0),
		new Entry("boomer", "Boomer", "Give Professor Robot a robot part",
			EASY, Kind.EVENT, 0),
		new Entry("shouldve", "It shouldve been me!", "Watch someone else drop Divan's Alloy",
			MEDIUM, Kind.EVENT, 0),
		new Entry("good", "Good session", "Drop 2 Divan's Alloys within 10 hours",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("rngmeter", "Um, theres an rng meter", "1000+ runs and still no alloy",
			HARD, Kind.EVENT, 0),
		new Entry("chestplate9", "Is that how you craft a Divan's chestplate?", "Drop 8 Divan's Alloys in total",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("sword2", "Sword of Divan", "Drop 2 Divan's Alloys in total",
			HARD, Kind.EVENT, 0),
		new Entry("cheater", "Cheater", "Finish a run in under 30 seconds (sus!)",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("cosmixi", "Is that... him?", "Share a lobby with Cosmixi",
			MEDIUM, Kind.EVENT, 0),
		new Entry("theguy", "the guy", "Share a lobby with XReap3r",
			MEDIUM, Kind.EVENT, 0),
		new Entry("lobby3", plain("VGhlIEJpZ2dlc3QgTm9vYg=="), plain("U2hhcmUgYSBsb2JieSB3aXRoIFplYWFsb3QsIHRoZSBiaWdnZXN0IG5vb2I="),
			MEDIUM, Kind.EVENT, 0),
		new Entry("double", "Double trouble!", "Pull 2 Jaderalds from one Nucleus bundle",
			HARD, Kind.EVENT, 0),
		new Entry("blimey", "Blimey!", "Find a Pickonimbus 2000 in a treasure chest",
			CHALLENGING, Kind.EVENT, 0),
		new Entry("rng_top1", "Mythic", "Roll a top 1% RNGdle roll",
			MEDIUM, Kind.EVENT, 0),
		new Entry("rng_avg", "Average", "Roll a perfectly average RNGdle roll",
			MEDIUM, Kind.EVENT, 0),
		new Entry("rng_trash", "Trash", "Roll a bottom 1% RNGdle roll",
			MEDIUM, Kind.EVENT, 0),
		new Entry("pow100", "Gigachad", "Roll 100 spin power on the gambling wheel",
			HARD, Kind.EVENT, 0),
		new Entry("pow0", "Soy", "Roll 0 spin power on the gambling wheel",
			HARD, Kind.EVENT, 0),
		new Entry("luck100", "Hope you got an alloy!", "Roll 100 luck on the gambling wheel",
			HARD, Kind.EVENT, 0),
		new Entry("luck0", "Try again!", "Roll 0 luck on the gambling wheel",
			HARD, Kind.EVENT, 0),
		new Entry("b2b_frag", "b2b Frag", "Roll a Divan Fragment 2 runs in a row",
			MEDIUM, Kind.EVENT, 0),
		new Entry("b2b2b_frag", "b2b2b Frag", "Roll a Divan Fragment 3 runs in a row",
			HARD, Kind.EVENT, 0),
		new Entry("b2b_jad", "b2b Jaderald", "Roll a Jaderald 2 runs in a row",
			CHALLENGING, Kind.EVENT, 0),
		new Entry("b2b2b_jad", "b2b2b Jaderald", "Roll a Jaderald 3 runs in a row",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("b2b_mix", "b2b Mixture", "Roll a Gemstone Mixture 2 runs in a row",
			CHALLENGING, Kind.EVENT, 0),
		new Entry("b2b2b_mix", "b2b2b Mixture", "Roll a Gemstone Mixture 3 runs in a row",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("b2b_flawless", "b2b Flawless Gemstone", "Roll a Flawless Gemstone 2 runs in a row",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("b2b_recall", "b2b Recall Potion", "Roll a Recall Potion 2 runs in a row",
			HARD, Kind.EVENT, 0),
		new Entry("b2b_pearl", "b2b Precious Pearl", "Roll a Precious Pearl 2 runs in a row",
			HARD, Kind.EVENT, 0),
		new Entry("b2b_alloy", "b2b Alloy", "Roll a Divan's Alloy 2 runs in a row",
			IMPOSSIBLE, Kind.EVENT, 0),
		new Entry("b2b_claw", "b2b Quick Claw", "Roll a Quick Claw 2 runs in a row",
			IMPOSSIBLE, Kind.EVENT, 0),
		new Entry("larper", "Larper", "Finish a Nucleus run while wearing a Royal Pigeon on your head",
			MEDIUM, Kind.EVENT, 0),
		new Entry("showoff", "Showoff", "Finish a Nucleus run while wearing any dye on your head",
			EASY, Kind.EVENT, 0),
		new Entry("luckier", "This will make me luckier!", "Finish a run while holding a Divan's Alloy in your hand",
			CHALLENGING, Kind.EVENT, 0),
		new Entry("nt", "nt", "Throw an Extremely Real Shuriken while in Khazad-dum",
			EASY, Kind.EVENT, 0),
		new Entry("bal_epic", "Was that bal... pregnant?", "Drop an Epic Bal pet",
			MEDIUM, Kind.EVENT, 0),
		new Entry("bal_leg", "Now i can kill bal twice as fast!", "Drop a Legendary Bal pet",
			CHALLENGING, Kind.EVENT, 0),
		new Entry("bal_epic100", "We Bal", "Drop 100 Epic Bal pets in total",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("bal_leg100", "Serious Dedication", "Drop 100 Legendary Bal pets in total",
			IMPOSSIBLE, Kind.EVENT, 0),
		new Entry("fistbal", "Pregnant Woman Puncher", "Drop any Bal pet with your fist (nothing in hand)",
			VERY_HARD, Kind.EVENT, 0),
		new Entry("bal_triple", "OHHH BABY A TRIPLE!", "Drop 3 Bal pets within 1 minute",
			IMPOSSIBLE, Kind.EVENT, 0),
		new Entry("logo10", "Curious", "Click the mod logo 10 times",
			EASY, Kind.EVENT, 10),
		new Entry("logo100", "Clicker", "Click the mod logo 100 times",
			MEDIUM, Kind.EVENT, 100),
		new Entry("logo1000", "Carpal Tunnel", "Click the mod logo 1,000 times",
			HARD, Kind.EVENT, 1000),
		new Entry("kaboom", "Kaboom", "Click the mod logo so fast it explodes",
			MEDIUM, Kind.EVENT, 0),
		new Entry("phoenix", "Phoenix", "Blow up the mod logo 10 times",
			HARD, Kind.EVENT, 10),
		new Entry("decorator", "Interior Decorator", "Switch menu themes 10 times",
			EASY, Kind.EVENT, 10),
		new Entry("seasons", "Seasonal Visitor", "Open the menu during 3 different seasons",
			MEDIUM, Kind.EVENT, 3),
		new Entry("nightshift", "Night Shift", "Finish a Nucleus run between 2 and 5 AM",
			MEDIUM, Kind.EVENT, 0),
		new Entry("ouch", "Ouch", "Have the gambling wheel land right next to Divan's Alloy",
			MEDIUM, Kind.EVENT, 0),
	};
}
