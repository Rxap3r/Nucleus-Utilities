package com.nucleus.client.rngdle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import com.nucleus.NucleusMod;
import static com.nucleus.client.rngdle.RngdleAnalyzer.*;
import static com.nucleus.client.rngdle.RngdlePatterns.*;
import static com.nucleus.client.rngdle.RngdleGame.*;

/**
 * RNGdle badge table: every badge with its family and EP, the card and badge
 * tier cutoffs, and the short descriptions shown on hover.
 */
public final class RngdleBadges {
	private RngdleBadges() {
	}

	public record Badge(String id, String name, String family, int ep) {
	}

	public record Hit(Badge badge) {
		public String label() {
			return badge.name() + "  +" + fmtEp(badge.ep());
		}
	}

	// ------------------------------------------------------------------
	// Exact badge table: 233 entries, same id/label(no emoji)/EP as BADGES.
	// family = real family name or "solo:"+id for the 65 standalone badges.
	// Order matches BADGES definition order (matters for tie-breaking).
	// ------------------------------------------------------------------
	static final Badge B_NICE_EXACT = new Badge("NICE_EXACT", "Exact Nice", "NICE", 100000100);
	static final Badge B_JACKPOT_EXACT = new Badge("JACKPOT_EXACT", "Exact Jackpot", "JACKPOT", 100000100);
	static final Badge B_JACKPOT_SIX = new Badge("JACKPOT_SIX", "Jackpot Six", "JACKPOT", 100000100);
	static final Badge B_BOTANIST_EXACT = new Badge("BOTANIST_EXACT", "Exact Botanist", "BOTANIST", 100000100);
	static final Badge B_DEVIL_EXACT = new Badge("DEVIL_EXACT", "Exact Devil", "DEVIL", 100000100);
	static final Badge B_LEET_EXACT = new Badge("LEET_EXACT", "Exact Leet", "LEET", 100000100);
	static final Badge B_EXACT_HELL = new Badge("EXACT_HELL", "Exact Hell", "HELL", 100000100);
	static final Badge B_EXACT_BOOB_80085 = new Badge("EXACT_BOOB_80085", "Exact 80085", "BOOB", 100000100);
	static final Badge B_MEANING_EXACT = new Badge("MEANING_EXACT", "Exact Meaning", "BOTANIST", 100000100);
	static final Badge B_EMERGENCY_EXACT = new Badge("EMERGENCY_EXACT", "Exact Emergency", "EMERGENCY", 100000100);
	static final Badge B_VERY_VERY_NICE = new Badge("VERY_VERY_NICE", "Very Very Nice", "NICE", 100000100);
	static final Badge B_HOTBOX = new Badge("HOTBOX", "Hotbox", "BOTANIST", 100000100);
	static final Badge B_MAYDAY = new Badge("MAYDAY", "Mayday", "EMERGENCY", 100000100);
	static final Badge B_UNIVERSAL_ANSWER = new Badge("UNIVERSAL_ANSWER", "Universal Answer", "MEANING", 100000100);
	static final Badge B_BIG_BROTHER_EXACT = new Badge("BIG_BROTHER_EXACT", "Orwellian", "BIG_BROTHER", 100000100);
	static final Badge B_DIGIT_ZERO = new Badge("DIGIT_ZERO", "Zero", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_ONE = new Badge("DIGIT_ONE", "One", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_TWO = new Badge("DIGIT_TWO", "Two", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_THREE = new Badge("DIGIT_THREE", "Three", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_FOUR = new Badge("DIGIT_FOUR", "Four", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_FIVE = new Badge("DIGIT_FIVE", "Five", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_SIX = new Badge("DIGIT_SIX", "Six", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_SEVEN = new Badge("DIGIT_SEVEN", "Seven", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_EIGHT = new Badge("DIGIT_EIGHT", "Eight", "SINGLE_DIGIT", 100000100);
	static final Badge B_DIGIT_NINE = new Badge("DIGIT_NINE", "Nine", "SINGLE_DIGIT", 100000100);
	static final Badge B_SIXTY_SEVEN_EXACT = new Badge("SIXTY_SEVEN_EXACT", "Exact Six-Seven", "SIXTY_SEVEN", 100000100);
	static final Badge B_EIGHTY_SIX_EXACT = new Badge("EIGHTY_SIX_EXACT", "Exact Eighty-Six", "EIGHTY_SIX", 100000100);
	static final Badge B_ORIENTATION_EXACT = new Badge("ORIENTATION_EXACT", "Exact Orientation", "ORIENTATION", 100000100);
	static final Badge B_CALENDAR_EXACT = new Badge("CALENDAR_EXACT", "Exact Calendar", "CALENDAR", 100000100);
	static final Badge B_BRAINROT = new Badge("BRAINROT", "Brainrot", "SIXTY_SEVEN", 100000100);
	static final Badge B_GROUNDHOG_DAY = new Badge("GROUNDHOG_DAY", "Groundhog Day", "CALENDAR", 100000100);
	static final Badge B_ONE_MILLION = new Badge("ONE_MILLION", "One Million", "solo:ONE_MILLION", 100000100);
	static final Badge B_ERROR_EXACT = new Badge("ERROR_EXACT", "Not Found", "ERROR", 100000100);
	static final Badge B_FULL_DAY = new Badge("FULL_DAY", "Full Day", "solo:FULL_DAY", 100000100);
	static final Badge B_FOOTBALL_17776 = new Badge("FOOTBALL_17776", "17776", "solo:FOOTBALL_17776", 100000100);
	static final Badge B_INFERNAL = new Badge("INFERNAL", "Infernal", "DEVIL", 100000100);
	static final Badge B_ALWAYS = new Badge("ALWAYS", "Always", "CALENDAR", 50000050);
	static final Badge B_ULTIMEME_EXACT = new Badge("ULTIMEME_EXACT", "Funny Number", "ULTIMEME", 50000050);
	static final Badge B_EXACT_BOOB = new Badge("EXACT_BOOB", "Exact Boob", "BOOB", 50000050);
	static final Badge B_THIRTEENTH_POWER = new Badge("THIRTEENTH_POWER", "13th Power", "POWER", 33333367);
	static final Badge B_SEVENTEENTH_POWER = new Badge("SEVENTEENTH_POWER", "17th Power", "POWER", 33333367);
	static final Badge B_NINETEENTH_POWER = new Badge("NINETEENTH_POWER", "19th Power", "POWER", 33333367);
	static final Badge B_TAU = new Badge("TAU", "Tau", "TAU", 33333367);
	static final Badge B_GOLDEN_RATIO = new Badge("GOLDEN_RATIO", "Golden Ratio", "solo:GOLDEN_RATIO", 33333367);
	static final Badge B_TENTH_POWER = new Badge("TENTH_POWER", "10th Power", "POWER", 25000025);
	static final Badge B_ELEVENTH_POWER = new Badge("ELEVENTH_POWER", "11th Power", "POWER", 25000025);
	static final Badge B_PI = new Badge("PI", "Pi", "PI", 25000025);
	static final Badge B_E = new Badge("E", "Euler's Number", "E", 25000025);
	static final Badge B_CONSEC_QUAD_EXACT = new Badge("CONSEC_QUAD_EXACT", "4 Consecutive Numbers", "CONSECUTIVE", 25000025);
	static final Badge B_NINTH_POWER = new Badge("NINTH_POWER", "9th Power", "POWER", 20000020);
	static final Badge B_EIGHTH_POWER = new Badge("EIGHTH_POWER", "8th Power", "POWER", 16666683);
	static final Badge B_OUROBOROS = new Badge("OUROBOROS", "Ouroboros", "POWER", 14285729);
	static final Badge B_SEVENTH_POWER = new Badge("SEVENTH_POWER", "7th Power", "POWER", 12500013);
	static final Badge B_POWER_OF_SEVEN = new Badge("POWER_OF_SEVEN", "Power of Seven", "solo:POWER_OF_SEVEN", 12500013);
	static final Badge B_FACTORIAL = new Badge("FACTORIAL", "Factorial", "solo:FACTORIAL", 11111122);
	static final Badge B_POWER_OF_FIVE = new Badge("POWER_OF_FIVE", "Power of Five", "solo:POWER_OF_FIVE", 11111122);
	static final Badge B_HELLO = new Badge("HELLO", "Hello", "solo:HELLO", 11111122);
	static final Badge B_SEQUENCE_6 = new Badge("SEQUENCE_6", "Sequence (6)", "PROGRESSION", 11111122);
	static final Badge B_EON = new Badge("EON", "Eon", "VOID_DEPTH", 10000010);
	static final Badge B_CONTIGUOUS_SIXES = new Badge("CONTIGUOUS_SIXES", "Contiguous Sixes", "CONTIGUOUS_RUN", 10000010);
	static final Badge B_DEEP_VOID_FIVE = new Badge("DEEP_VOID_FIVE", "Deep Void (5)", "VOID_DEPTH", 10000010);
	static final Badge B_ONE_DIGIT = new Badge("ONE_DIGIT", "Single Digit", "SINGLE_DIGIT", 10000010);
	static final Badge B_QUINT_NINE = new Badge("QUINT_NINE", "Quint Nine", "NINE_ENDING", 10000010);
	static final Badge B_SEMI_EON = new Badge("SEMI_EON", "Semi-Eon", "VOID_DEPTH", 10000010);
	static final Badge B_SIXTH_POWER = new Badge("SIXTH_POWER", "6th Power", "POWER", 9090918);
	static final Badge B_POWER_OF_THREE = new Badge("POWER_OF_THREE", "Power of Three", "solo:POWER_OF_THREE", 7692315);
	static final Badge B_FIFTH_POWER = new Badge("FIFTH_POWER", "5th Power", "POWER", 6250006);
	static final Badge B_JACKPOT_FIVE = new Badge("JACKPOT_FIVE", "Jackpot Five", "JACKPOT", 5263163);
	static final Badge B_POWER_OF_TWO = new Badge("POWER_OF_TWO", "Power of Two", "solo:POWER_OF_TWO", 5000005);
	static final Badge B_ROYAL_FLUSH = new Badge("ROYAL_FLUSH", "Royal Flush", "STRAIGHT", 5000005);
	static final Badge B_BOOB_58008 = new Badge("BOOB_58008", "58008", "BOOB", 5000005);
	static final Badge B_BOOB_80085 = new Badge("BOOB_80085", "80085", "BOOB", 5000005);
	static final Badge B_PI_CONTAINS_5 = new Badge("PI_CONTAINS_5", "Pi Slice (5)", "PI", 5000005);
	static final Badge B_E_CONTAINS_5 = new Badge("E_CONTAINS_5", "E Slice (5)", "E", 5000005);
	static final Badge B_TAU_SLICE_5 = new Badge("TAU_SLICE_5", "Tau Slice (5)", "TAU", 5000005);
	static final Badge B_CASCADE = new Badge("CASCADE", "Cascade", "PROGRESSION", 3333337);
	static final Badge B_FIBONACCI = new Badge("FIBONACCI", "Fibonacci Number", "solo:FIBONACCI", 3333337);
	static final Badge B_FOURTH_POWER = new Badge("FOURTH_POWER", "4th Power", "POWER", 3125003);
	static final Badge B_WATERFALL = new Badge("WATERFALL", "Waterfall", "PROGRESSION", 2857146);
	static final Badge B_CONSEC_QUAD_CONTAINS = new Badge("CONSEC_QUAD_CONTAINS", "4 Consecutive Numbers (Contains)", "CONSECUTIVE", 2631582);
	static final Badge B_CONSEC_QUAD_SCRAMBLED = new Badge("CONSEC_QUAD_SCRAMBLED", "4 Consecutive Numbers (Scrambled)", "CONSECUTIVE", 2272730);
	static final Badge B_HOMOGENEOUS = new Badge("HOMOGENEOUS", "Homogeneous", "solo:HOMOGENEOUS", 2222224);
	static final Badge B_ULTIMEME = new Badge("ULTIMEME", "Funny Numbers", "ULTIMEME", 1666668);
	static final Badge B_BINARY_SOUL = new Badge("BINARY_SOUL", "Binary Soul", "solo:BINARY_SOUL", 1538463);
	static final Badge B_STRAIGHT_FLUSH = new Badge("STRAIGHT_FLUSH", "Straight Flush", "STRAIGHT", 1449277);
	static final Badge B_TWO_DIGITS = new Badge("TWO_DIGITS", "Two Digits", "solo:TWO_DIGITS", 1111112);
	static final Badge B_SPY = new Badge("SPY", "Spy Number", "solo:SPY", 1030929);
	static final Badge B_EPOCH = new Badge("EPOCH", "Epoch", "VOID_DEPTH", 1000001);
	static final Badge B_QUAD_NINE = new Badge("QUAD_NINE", "Quad Nine", "NINE_ENDING", 1000001);
	static final Badge B_SEMI_EPOCH = new Badge("SEMI_EPOCH", "Semi-Epoch", "VOID_DEPTH", 1000001);
	static final Badge B_CUBE = new Badge("CUBE", "3rd Power", "POWER", 990100);
	static final Badge B_EVEN_SPACING = new Badge("EVEN_SPACING", "Even Spacing", "PROGRESSION", 862070);
	static final Badge B_CONSEC_TRIPLE_EXACT = new Badge("CONSEC_TRIPLE_EXACT", "3 Consecutive Numbers", "CONSECUTIVE", 555556);
	static final Badge B_CONTIGUOUS_FIVES = new Badge("CONTIGUOUS_FIVES", "Contiguous Fives", "CONTIGUOUS_RUN", 552487);
	static final Badge B_DEEP_VOID_FOUR = new Badge("DEEP_VOID_FOUR", "Deep Void (4)", "VOID_DEPTH", 552487);
	static final Badge B_STROBOGRAMMATIC = new Badge("STROBOGRAMMATIC", "Strobogrammatic", "solo:STROBOGRAMMATIC", 502513);
	static final Badge B_STRAIGHT = new Badge("STRAIGHT", "Straight", "STRAIGHT", 454546);
	static final Badge B_JACKPOT_FOUR = new Badge("JACKPOT_FOUR", "Jackpot Four", "JACKPOT", 357143);
	static final Badge B_VERY_NICE = new Badge("VERY_NICE", "Very Nice", "NICE", 334448);
	static final Badge B_DEEPER_MEANING = new Badge("DEEPER_MEANING", "Deeper Meaning", "MEANING", 334448);
	static final Badge B_SIXTY_SEVEN_DOUBLE = new Badge("SIXTY_SEVEN_DOUBLE", "6767", "SIXTY_SEVEN", 334448);
	static final Badge B_LEET = new Badge("LEET", "Leet", "LEET", 333334);
	static final Badge B_HELL = new Badge("HELL", "Hell", "HELL", 333334);
	static final Badge B_BOOB_8008 = new Badge("BOOB_8008", "8008", "BOOB", 333334);
	static final Badge B_BIG_BROTHER = new Badge("BIG_BROTHER", "Big Brother", "BIG_BROTHER", 333334);
	static final Badge B_PI_CONTAINS_4 = new Badge("PI_CONTAINS_4", "Pi Slice (4)", "PI", 333334);
	static final Badge B_E_CONTAINS_4 = new Badge("E_CONTAINS_4", "E Slice (4)", "E", 333334);
	static final Badge B_TAU_SLICE_4 = new Badge("TAU_SLICE_4", "Tau Slice (4)", "TAU", 333334);
	static final Badge B_CONSEC_TRIPLE_SCRAMBLED = new Badge("CONSEC_TRIPLE_SCRAMBLED", "3 Consecutive Numbers (Scrambled)", "CONSECUTIVE", 277778);
	static final Badge B_ZIPPER = new Badge("ZIPPER", "Zipper", "solo:ZIPPER", 246914);
	static final Badge B_ASCENSION = new Badge("ASCENSION", "Ascension", "MONOTONIC", 219298);
	static final Badge B_GEOMETRIC = new Badge("GEOMETRIC", "Crescendo", "PROGRESSION", 208334);
	static final Badge B_FIVE_OF_A_KIND = new Badge("FIVE_OF_A_KIND", "Five of a Kind", "OF_A_KIND", 198020);
	static final Badge B_CONSEC_TRIPLE_CONTAINS = new Badge("CONSEC_TRIPLE_CONTAINS", "3 Consecutive Numbers (Contains)", "CONSECUTIVE", 157978);
	static final Badge B_CONTIGUOUS_THREE_PAIR = new Badge("CONTIGUOUS_THREE_PAIR", "Contiguous Three Pair", "PAIRS", 154321);
	static final Badge B_FRAMED_PAIR = new Badge("FRAMED_PAIR", "Framed Pair", "PAIRS", 137174);
	static final Badge B_FRAMED_TRIPLE = new Badge("FRAMED_TRIPLE", "Framed Triple", "OF_A_KIND", 137174);
	static final Badge B_FRAMED_QUAD = new Badge("FRAMED_QUAD", "Framed Quad", "OF_A_KIND", 137174);
	static final Badge B_DECAY = new Badge("DECAY", "Decay", "MONOTONIC", 119474);
	static final Badge B_THREE_DIGITS = new Badge("THREE_DIGITS", "Three Digits", "solo:THREE_DIGITS", 111111);
	static final Badge B_ECHO = new Badge("ECHO", "Echo", "solo:ECHO", 100100);
	static final Badge B_MILLENNIUM = new Badge("MILLENNIUM", "Millennium", "VOID_DEPTH", 100000);
	static final Badge B_PRONIC = new Badge("PRONIC", "Pronic Number", "solo:PRONIC", 100000);
	static final Badge B_TRIPLE_NINE = new Badge("TRIPLE_NINE", "Triple Nine", "NINE_ENDING", 100000);
	static final Badge B_SEMI_MILLENNIUM = new Badge("SEMI_MILLENNIUM", "Semi-Millennium", "VOID_DEPTH", 100000);
	static final Badge B_COLOSSAL = new Badge("COLOSSAL", "Colossal", "solo:COLOSSAL", 100000);
	static final Badge B_SQUARE = new Badge("SQUARE", "2nd Power", "POWER", 99900);
	static final Badge B_EVEN_SPACING_ABS = new Badge("EVEN_SPACING_ABS", "Even Spacing (Absolute)", "PROGRESSION", 90992);
	static final Badge B_FIREFLY = new Badge("FIREFLY", "Firefly", "DUALITY", 82237);
	static final Badge B_CONSEC_PAIR_EXACT = new Badge("CONSEC_PAIR_EXACT", "2 Consecutive Numbers", "CONSECUTIVE", 50505);
	static final Badge B_PALINDROME = new Badge("PALINDROME", "Palindrome", "PALINDROME", 50025);
	static final Badge B_CONTIGUOUS_QUADS = new Badge("CONTIGUOUS_QUADS", "Contiguous Quads", "CONTIGUOUS_RUN", 37023);
	static final Badge B_DEEP_VOID_THREE = new Badge("DEEP_VOID_THREE", "Deep Void (3)", "VOID_DEPTH", 37023);
	static final Badge B_TURTLE = new Badge("TURTLE", "Turtle", "PROGRESSION", 36049);
	static final Badge B_SECRET_AGENT = new Badge("SECRET_AGENT", "Secret Agent", "solo:SECRET_AGENT", 34614);
	static final Badge B_HEAVY = new Badge("HEAVY", "Heavy", "solo:HEAVY", 33300);
	static final Badge B_CONTIGUOUS_BOAT = new Badge("CONTIGUOUS_BOAT", "Contiguous Full House", "BOAT", 30111);
	static final Badge B_JACKPOT = new Badge("JACKPOT", "Jackpot", "JACKPOT", 27027);
	static final Badge B_DEVIL = new Badge("DEVIL", "Devil", "DEVIL", 27027);
	static final Badge B_SEQUENCE_4 = new Badge("SEQUENCE_4", "Sequence (4)", "PROGRESSION", 25907);
	static final Badge B_ERROR = new Badge("ERROR", "Error 404", "ERROR", 25132);
	static final Badge B_ORIENTATION = new Badge("ORIENTATION", "Orientation", "ORIENTATION", 25132);
	static final Badge B_BOTANIST = new Badge("BOTANIST", "Botanist", "BOTANIST", 25006);
	static final Badge B_EMERGENCY = new Badge("EMERGENCY", "Emergency", "EMERGENCY", 25006);
	static final Badge B_PI_CONTAINS_3 = new Badge("PI_CONTAINS_3", "Pi Slice (3)", "PI", 25006);
	static final Badge B_E_CONTAINS_3 = new Badge("E_CONTAINS_3", "E Slice (3)", "E", 25006);
	static final Badge B_CALENDAR = new Badge("CALENDAR", "Calendar", "CALENDAR", 25006);
	static final Badge B_DIVISIBLE_BY_THREE = new Badge("DIVISIBLE_BY_THREE", "Divisible by Three", "solo:DIVISIBLE_BY_THREE", 24414);
	static final Badge B_SCRAMBLE = new Badge("SCRAMBLE", "Scramble", "PROGRESSION", 22722);
	static final Badge B_DUALITY = new Badge("DUALITY", "Duality", "DUALITY", 21654);
	static final Badge B_STEPS = new Badge("STEPS", "Steps", "MONOTONIC", 20202);
	static final Badge B_ARITHMETIC = new Badge("ARITHMETIC", "Metronome", "PROGRESSION", 17784);
	static final Badge B_FRAMED_DOUBLE = new Badge("FRAMED_DOUBLE", "Framed Double", "PAIRS", 15242);
	static final Badge B_SLOPES = new Badge("SLOPES", "Slopes", "MONOTONIC", 12582);
	static final Badge B_PAIRED_BOOKENDS = new Badge("PAIRED_BOOKENDS", "Paired Bookends", "BOOKENDS", 11122);
	static final Badge B_FOUR_DIGITS = new Badge("FOUR_DIGITS", "Four Digits", "solo:FOUR_DIGITS", 11111);
	static final Badge B_THREE_PAIR = new Badge("THREE_PAIR", "Three Pair", "PAIRS", 10288);
	static final Badge B_BOOKENDS = new Badge("BOOKENDS", "Bookends", "BOOKENDS", 10010);
	static final Badge B_MIRROR_BOOKENDS = new Badge("MIRROR_BOOKENDS", "Mirror Bookends", "BOOKENDS", 10010);
	static final Badge B_CENTURY = new Badge("CENTURY", "Century", "VOID_DEPTH", 10000);
	static final Badge B_DOUBLE_NINE = new Badge("DOUBLE_NINE", "Double Nine", "NINE_ENDING", 10000);
	static final Badge B_QUARTER_CENTURY = new Badge("QUARTER_CENTURY", "Quarter-Century", "solo:QUARTER_CENTURY", 10000);
	static final Badge B_SEMI_CENTURY = new Badge("SEMI_CENTURY", "Semi-Century", "VOID_DEPTH", 10000);
	static final Badge B_THREE_QUARTER_CENTURY = new Badge("THREE_QUARTER_CENTURY", "Three-Quarter Century", "solo:THREE_QUARTER_CENTURY", 10000);
	static final Badge B_QUADS = new Badge("QUADS", "Four of a Kind", "OF_A_KIND", 8436);
	static final Badge B_EQUATION = new Badge("EQUATION", "Equation", "solo:EQUATION", 7720);
	static final Badge B_LOW_BALL = new Badge("LOW_BALL", "Low Ball", "solo:LOW_BALL", 6400);
	static final Badge B_MOUNTAIN = new Badge("MOUNTAIN", "Mountain", "PEAK", 5885);
	static final Badge B_DOUBLE_HOP = new Badge("DOUBLE_HOP", "Double Hop", "HOPSCOTCH", 5321);
	static final Badge B_HIGH_ROLLER = new Badge("HIGH_ROLLER", "High Roller", "solo:HIGH_ROLLER", 5120);
	static final Badge B_VALLEY = new Badge("VALLEY", "Valley", "PEAK", 4199);
	static final Badge B_CONTIGUOUS_TWO_PAIR = new Badge("CONTIGUOUS_TWO_PAIR", "Contiguous Two Pair", "PAIRS", 3957);
	static final Badge B_MINI_ECHO = new Badge("MINI_ECHO", "Mini Echo", "REPEAT", 3704);
	static final Badge B_ALTERNATOR = new Badge("ALTERNATOR", "Alternator", "solo:ALTERNATOR", 2845);
	static final Badge B_FLUSH = new Badge("FLUSH", "Flush", "solo:FLUSH", 2845);
	static final Badge B_CONTIGUOUS_TRIPS = new Badge("CONTIGUOUS_TRIPS", "Contiguous Trips", "CONTIGUOUS_RUN", 2784);
	static final Badge B_DEEP_VOID = new Badge("DEEP_VOID", "Deep Void", "VOID_DEPTH", 2784);
	static final Badge B_FEATHER = new Badge("FEATHER", "Feather", "solo:FEATHER", 2667);
	static final Badge B_BLACKJACK = new Badge("BLACKJACK", "Blackjack", "solo:BLACKJACK", 2521);
	static final Badge B_BOAT = new Badge("BOAT", "Full House", "BOAT", 2397);
	static final Badge B_POCKET_MIRROR = new Badge("POCKET_MIRROR", "Pocket Mirror", "PALINDROME", 2124);
	static final Badge B_SNAKE_EYES = new Badge("SNAKE_EYES", "Snake Eyes", "solo:SNAKE_EYES", 2121);
	static final Badge B_NICE = new Badge("NICE", "Nice", "NICE", 2024);
	static final Badge B_MEANING = new Badge("MEANING", "Meaning of Life", "BOTANIST", 2024);
	static final Badge B_SIXTY_SEVEN = new Badge("SIXTY_SEVEN", "Six-Seven", "SIXTY_SEVEN", 2024);
	static final Badge B_EIGHTY_SIX = new Badge("EIGHTY_SIX", "Eighty-Six", "EIGHTY_SIX", 2024);
	static final Badge B_BALANCED = new Badge("BALANCED", "Balanced", "solo:BALANCED", 1959);
	static final Badge B_RHYME = new Badge("RHYME", "Rhyme", "REPEAT", 1872);
	static final Badge B_SEQUENCE_3 = new Badge("SEQUENCE_3", "Sequence (3)", "PROGRESSION", 1716);
	static final Badge B_CONSEC_PAIR_ADJACENT = new Badge("CONSEC_PAIR_ADJACENT", "2 Consecutive Numbers (Contains)", "CONSECUTIVE", 1659);
	static final Badge B_CONSEC_PAIR_NEARBY = new Badge("CONSEC_PAIR_NEARBY", "2 Consecutive Numbers (Nearby)", "CONSECUTIVE", 1575);
	static final Badge B_MESA = new Badge("MESA", "Mesa", "PEAK", 1568);
	static final Badge B_PRIME = new Badge("PRIME", "Prime Number", "solo:PRIME", 1274);
	static final Badge B_TRINITY = new Badge("TRINITY", "Trinity", "solo:TRINITY", 1265);
	static final Badge B_DOZEN = new Badge("DOZEN", "Dozen", "solo:DOZEN", 1200);
	static final Badge B_CANYON = new Badge("CANYON", "Canyon", "PEAK", 1184);
	static final Badge B_FIVE_DIGITS = new Badge("FIVE_DIGITS", "Five Digits", "solo:FIVE_DIGITS", 1111);
	static final Badge B_ELEVEN = new Badge("ELEVEN", "Eleven", "solo:ELEVEN", 1100);
	static final Badge B_HARSHAD = new Badge("HARSHAD", "Harshad Number", "solo:HARSHAD", 1048);
	static final Badge B_CLEAN = new Badge("CLEAN", "Clean", "VOID_DEPTH", 1000);
	static final Badge B_SEMI_CLEAN = new Badge("SEMI_CLEAN", "Semi-Clean", "solo:SEMI_CLEAN", 1000);
	static final Badge B_EQUILIBRIUM = new Badge("EQUILIBRIUM", "Equilibrium", "EQUILIBRIUM", 1000);
	static final Badge B_SANDWICH = new Badge("SANDWICH", "Sandwich", "EQUILIBRIUM", 1000);
	static final Badge B_HILLS = new Badge("HILLS", "Hills", "HILLS", 733);
	static final Badge B_TRIPS = new Badge("TRIPS", "Three of a Kind", "OF_A_KIND", 724);
	static final Badge B_LUCKY_SEVEN_DIV = new Badge("LUCKY_SEVEN_DIV", "Lucky Seven (Divisible)", "solo:LUCKY_SEVEN_DIV", 700);
	static final Badge B_HETEROGENEOUS = new Badge("HETEROGENEOUS", "Heterogeneous", "solo:HETEROGENEOUS", 593);
	static final Badge B_MINI_SCRAMBLE = new Badge("MINI_SCRAMBLE", "Mini Scramble", "PROGRESSION", 579);
	static final Badge B_GAP_ONE = new Badge("GAP_ONE", "Gap One", "solo:GAP_ONE", 529);
	static final Badge B_TWO_PAIR = new Badge("TWO_PAIR", "Two Pair", "PAIRS", 377);
	static final Badge B_DUNES = new Badge("DUNES", "Dunes", "HILLS", 364);
	static final Badge B_HOPSCOTCH = new Badge("HOPSCOTCH", "Hopscotch", "HOPSCOTCH", 312);
	static final Badge B_GHOST = new Badge("GHOST", "Ghost", "solo:GHOST", 309);
	static final Badge B_QUARTET = new Badge("QUARTET", "Quartet", "solo:QUARTET", 290);
	static final Badge B_HYDROGEN = new Badge("HYDROGEN", "Hydrogen (1)", "solo:HYDROGEN", 282);
	static final Badge B_HELIUM = new Badge("HELIUM", "Helium (2)", "solo:HELIUM", 282);
	static final Badge B_CARBON = new Badge("CARBON", "Carbon (6)", "solo:CARBON", 282);
	static final Badge B_OXYGEN = new Badge("OXYGEN", "Oxygen (8)", "solo:OXYGEN", 282);
	static final Badge B_LITHIUM = new Badge("LITHIUM", "Lithium (3)", "solo:LITHIUM", 282);
	static final Badge B_BERYLLIUM = new Badge("BERYLLIUM", "Beryllium (4)", "solo:BERYLLIUM", 282);
	static final Badge B_BORON = new Badge("BORON", "Boron (5)", "solo:BORON", 282);
	static final Badge B_NITROGEN = new Badge("NITROGEN", "Nitrogen (7)", "solo:NITROGEN", 282);
	static final Badge B_FLUORINE = new Badge("FLUORINE", "Fluorine (9)", "solo:FLUORINE", 282);
	static final Badge B_GROUNDED = new Badge("GROUNDED", "Grounded", "solo:GROUNDED", 250);
	static final Badge B_CONTIGUOUS_PAIR = new Badge("CONTIGUOUS_PAIR", "Contiguous Pair", "PAIRS", 249);
	static final Badge B_LUCKY_7 = new Badge("LUCKY_7", "Lucky Seven", "solo:LUCKY_7", 213);
	static final Badge B_EVEN = new Badge("EVEN", "Even", "solo:EVEN", 200);
	static final Badge B_ODD = new Badge("ODD", "Odd", "solo:ODD", 200);
	static final Badge B_LIFTOFF = new Badge("LIFTOFF", "Liftoff", "solo:LIFTOFF", 200);
	static final Badge B_VOID = new Badge("VOID", "Void", "solo:VOID", 167);
	static final Badge B_NEIGHBORS = new Badge("NEIGHBORS", "Neighbors", "solo:NEIGHBORS", 161);
	static final Badge B_PAIR = new Badge("PAIR", "Pair", "PAIRS", 120);
	static final Badge B_SIX_DIGITS = new Badge("SIX_DIGITS", "Six Digits", "solo:SIX_DIGITS", 111);

	// Roll tiers mirror the site's percentile bands exactly.
	public static final String[] TIERS = {
		"Trash", "Common", "Uncommon", "Rare", "Epic", "Anomaly", "Mythic"
	};
	public static final int[] TIER_COLORS = {
		0x555555, 0xFFFFFF, 0x55FF55, 0x5555FF, 0xAA00FF, 0xFFAA00, 0xFFD700
	};

	// Exact card cutoffs from the 2026-09-05 bundle (233 badges).
	static final long CARD_TRASH = 2087L;
	static final long CARD_COMMON = 5802L;
	static final long CARD_UNCOMMON = 10074L;
	static final long CARD_RARE = 22293L;
	static final long CARD_EPIC = 35469L;
	static final long CARD_ANOMALY = 162292L;

	/** Card tier from total EP (exact CARD_TIERS boundaries). */
	public static int tierOf(long ep) {
		if (ep < CARD_TRASH) {
			return 0;
		}
		if (ep < CARD_COMMON) {
			return 1;
		}
		if (ep < CARD_UNCOMMON) {
			return 2;
		}
		if (ep < CARD_RARE) {
			return 3;
		}
		if (ep < CARD_EPIC) {
			return 4;
		}
		if (ep < CARD_ANOMALY) {
			return 5;
		}
		return 6;
	}

	/** Badge rarity tier from EP (common/uncommon/rare/epic/anomaly/mythic mapped to 1..6). */
	public static int badgeTier(long ep) {
		if (ep < 1000L) {
			return 1;
		}
		if (ep < 10000L) {
			return 2;
		}
		if (ep < 100000L) {
			return 3;
		}
		if (ep < 1000000L) {
			return 4;
		}
		if (ep < 10000000L) {
			return 5;
		}
		return 6;
	}

	/** Short "how it was earned" hints per badge id (kept tiny on purpose). */
	static final Map<String, String> DESC = Map.ofEntries(
		Map.entry("NICE_EXACT", "Exactly 69"),
		Map.entry("JACKPOT_EXACT", "Exactly 777"),
		Map.entry("JACKPOT_SIX", "Six 7s in a row"),
		Map.entry("BOTANIST_EXACT", "Exactly 420"),
		Map.entry("DEVIL_EXACT", "Exactly 666"),
		Map.entry("LEET_EXACT", "Exactly 1337"),
		Map.entry("EXACT_HELL", "Exactly 7734"),
		Map.entry("EXACT_BOOB_80085", "Exactly 80085"),
		Map.entry("MEANING_EXACT", "Exactly 42"),
		Map.entry("EMERGENCY_EXACT", "Exactly 911"),
		Map.entry("VERY_VERY_NICE", "Exactly 696969"),
		Map.entry("HOTBOX", "Exactly 420420"),
		Map.entry("MAYDAY", "Exactly 911911"),
		Map.entry("UNIVERSAL_ANSWER", "Exactly 424242"),
		Map.entry("BIG_BROTHER_EXACT", "Exactly 1984"),
		Map.entry("DIGIT_ZERO", "The number 0"),
		Map.entry("DIGIT_ONE", "The number 1"),
		Map.entry("DIGIT_TWO", "The number 2"),
		Map.entry("DIGIT_THREE", "The number 3"),
		Map.entry("DIGIT_FOUR", "The number 4"),
		Map.entry("DIGIT_FIVE", "The number 5"),
		Map.entry("DIGIT_SIX", "The number 6"),
		Map.entry("DIGIT_SEVEN", "The number 7"),
		Map.entry("DIGIT_EIGHT", "The number 8"),
		Map.entry("DIGIT_NINE", "The number 9"),
		Map.entry("SIXTY_SEVEN_EXACT", "Exactly 67"),
		Map.entry("EIGHTY_SIX_EXACT", "Exactly 86"),
		Map.entry("ORIENTATION_EXACT", "Exactly 101"),
		Map.entry("CALENDAR_EXACT", "Exactly 365"),
		Map.entry("BRAINROT", "Exactly 676767"),
		Map.entry("GROUNDHOG_DAY", "Exactly 365365"),
		Map.entry("ONE_MILLION", "Exactly 1000000"),
		Map.entry("ERROR_EXACT", "Exactly 404"),
		Map.entry("FULL_DAY", "Exactly 86400"),
		Map.entry("FOOTBALL_17776", "Exactly 17776"),
		Map.entry("INFERNAL", "Exactly 666666"),
		Map.entry("ALWAYS", "247365 or 365247"),
		Map.entry("ULTIMEME_EXACT", "69420 or 42069"),
		Map.entry("EXACT_BOOB", "8008 or 58008"),
		Map.entry("THIRTEENTH_POWER", "Perfect 13th power"),
		Map.entry("SEVENTEENTH_POWER", "Perfect 17th power"),
		Map.entry("NINETEENTH_POWER", "Perfect 19th power"),
		Map.entry("TAU", "Tau digits"),
		Map.entry("GOLDEN_RATIO", "Golden ratio digits"),
		Map.entry("TENTH_POWER", "Perfect 10th power"),
		Map.entry("ELEVENTH_POWER", "Perfect 11th power"),
		Map.entry("PI", "Pi digits"),
		Map.entry("E", "Euler digits"),
		Map.entry("CONSEC_QUAD_EXACT", "Splits into 4 in a row"),
		Map.entry("NINTH_POWER", "Perfect 9th power"),
		Map.entry("EIGHTH_POWER", "Perfect 8th power"),
		Map.entry("OUROBOROS", "A number to itself"),
		Map.entry("SEVENTH_POWER", "Perfect 7th power"),
		Map.entry("POWER_OF_SEVEN", "Power of 7"),
		Map.entry("FACTORIAL", "Factorial"),
		Map.entry("POWER_OF_FIVE", "Power of 5"),
		Map.entry("HELLO", "Has 07734"),
		Map.entry("SEQUENCE_6", "Run of 6 digits"),
		Map.entry("EON", "Ends 00000"),
		Map.entry("CONTIGUOUS_SIXES", "6 same in a row"),
		Map.entry("DEEP_VOID_FIVE", "Has 00000"),
		Map.entry("ONE_DIGIT", "Single digit"),
		Map.entry("QUINT_NINE", "Ends 99999"),
		Map.entry("SEMI_EON", "Ends 50000"),
		Map.entry("SIXTH_POWER", "Perfect 6th power"),
		Map.entry("POWER_OF_THREE", "Power of 3"),
		Map.entry("FIFTH_POWER", "Perfect 5th power"),
		Map.entry("JACKPOT_FIVE", "Five 7s in a row"),
		Map.entry("POWER_OF_TWO", "Power of 2"),
		Map.entry("ROYAL_FLUSH", "Has 56789"),
		Map.entry("BOOB_58008", "Has 58008"),
		Map.entry("BOOB_80085", "Has 80085"),
		Map.entry("PI_CONTAINS_5", "Has 31415"),
		Map.entry("E_CONTAINS_5", "Has 27182"),
		Map.entry("TAU_SLICE_5", "Has 62831"),
		Map.entry("CASCADE", "Each digit +1"),
		Map.entry("FIBONACCI", "Fibonacci number"),
		Map.entry("FOURTH_POWER", "Perfect 4th power"),
		Map.entry("WATERFALL", "Each digit -1"),
		Map.entry("CONSEC_QUAD_CONTAINS", "Has 4 in a row"),
		Map.entry("CONSEC_QUAD_SCRAMBLED", "Splits into 4 scrambled"),
		Map.entry("HOMOGENEOUS", "All digits same"),
		Map.entry("ULTIMEME", "Has 69 and 420"),
		Map.entry("BINARY_SOUL", "Only 0s and 1s"),
		Map.entry("STRAIGHT_FLUSH", "5 same-parity run"),
		Map.entry("TWO_DIGITS", "Two digits"),
		Map.entry("SPY", "Sum equals product"),
		Map.entry("EPOCH", "Ends 0000"),
		Map.entry("QUAD_NINE", "Ends 9999"),
		Map.entry("SEMI_EPOCH", "Ends 5000"),
		Map.entry("CUBE", "Perfect cube"),
		Map.entry("EVEN_SPACING", "Even digit spacing"),
		Map.entry("CONSEC_TRIPLE_EXACT", "Splits into 3 in a row"),
		Map.entry("CONTIGUOUS_FIVES", "5 same in a row"),
		Map.entry("DEEP_VOID_FOUR", "Has 0000"),
		Map.entry("STROBOGRAMMATIC", "Same upside-down"),
		Map.entry("STRAIGHT", "Run of 5 digits"),
		Map.entry("JACKPOT_FOUR", "Four 7s in a row"),
		Map.entry("VERY_NICE", "Has 6969"),
		Map.entry("DEEPER_MEANING", "Has 4242"),
		Map.entry("SIXTY_SEVEN_DOUBLE", "Has 6767"),
		Map.entry("LEET", "Has 1337"),
		Map.entry("HELL", "Has 7734"),
		Map.entry("BOOB_8008", "Has 8008"),
		Map.entry("BIG_BROTHER", "Has 1984"),
		Map.entry("PI_CONTAINS_4", "Has 3141"),
		Map.entry("E_CONTAINS_4", "Has 2718"),
		Map.entry("TAU_SLICE_4", "Has 6283"),
		Map.entry("CONSEC_TRIPLE_SCRAMBLED", "Splits into 3 scrambled"),
		Map.entry("ZIPPER", "Two digits alternating"),
		Map.entry("ASCENSION", "Strictly rising"),
		Map.entry("GEOMETRIC", "Splits into geometric run"),
		Map.entry("FIVE_OF_A_KIND", "5 of a kind"),
		Map.entry("CONSEC_TRIPLE_CONTAINS", "Has 3 in a row"),
		Map.entry("CONTIGUOUS_THREE_PAIR", "3 pairs in a row"),
		Map.entry("FRAMED_PAIR", "XYYZ pattern"),
		Map.entry("FRAMED_TRIPLE", "XYYYZ pattern"),
		Map.entry("FRAMED_QUAD", "XYYYYZ pattern"),
		Map.entry("DECAY", "Strictly falling"),
		Map.entry("THREE_DIGITS", "Three digits"),
		Map.entry("ECHO", "Halves repeat"),
		Map.entry("MILLENNIUM", "Ends 000"),
		Map.entry("PRONIC", "n times n+1"),
		Map.entry("TRIPLE_NINE", "Ends 999"),
		Map.entry("SEMI_MILLENNIUM", "Ends 500"),
		Map.entry("COLOSSAL", "Over 999000"),
		Map.entry("SQUARE", "Perfect square"),
		Map.entry("EVEN_SPACING_ABS", "Equal digit steps"),
		Map.entry("FIREFLY", "One odd digit out"),
		Map.entry("CONSEC_PAIR_EXACT", "Splits into 2 in a row"),
		Map.entry("PALINDROME", "Reads both ways"),
		Map.entry("CONTIGUOUS_QUADS", "4 same in a row"),
		Map.entry("DEEP_VOID_THREE", "Has 000"),
		Map.entry("TURTLE", "Steps of 1 or less"),
		Map.entry("SECRET_AGENT", "Has 007"),
		Map.entry("HEAVY", "Digit sum over 45"),
		Map.entry("CONTIGUOUS_BOAT", "Full house in a row"),
		Map.entry("JACKPOT", "Has 777"),
		Map.entry("DEVIL", "Has 666"),
		Map.entry("SEQUENCE_4", "Run of 4 digits"),
		Map.entry("ERROR", "Has 404"),
		Map.entry("ORIENTATION", "Has 101"),
		Map.entry("BOTANIST", "Has 420"),
		Map.entry("EMERGENCY", "Has 911"),
		Map.entry("PI_CONTAINS_3", "Has 314"),
		Map.entry("E_CONTAINS_3", "Has 271"),
		Map.entry("CALENDAR", "Has 365"),
		Map.entry("DIVISIBLE_BY_THREE", "Digits divisible by 3"),
		Map.entry("SCRAMBLE", "Digits form a run sorted"),
		Map.entry("DUALITY", "Two distinct digits"),
		Map.entry("STEPS", "Never falls"),
		Map.entry("ARITHMETIC", "Splits into arithmetic run"),
		Map.entry("FRAMED_DOUBLE", "XYYZZW pattern"),
		Map.entry("SLOPES", "Never rises"),
		Map.entry("PAIRED_BOOKENDS", "AA..BB ends"),
		Map.entry("FOUR_DIGITS", "Four digits"),
		Map.entry("THREE_PAIR", "Three pairs"),
		Map.entry("BOOKENDS", "First 2 match last 2"),
		Map.entry("MIRROR_BOOKENDS", "Ends mirror start"),
		Map.entry("CENTURY", "Ends 00"),
		Map.entry("DOUBLE_NINE", "Ends 99"),
		Map.entry("QUARTER_CENTURY", "Ends 25"),
		Map.entry("SEMI_CENTURY", "Ends 50"),
		Map.entry("THREE_QUARTER_CENTURY", "Ends 75"),
		Map.entry("QUADS", "4 of a kind"),
		Map.entry("EQUATION", "Splits into a+b=c"),
		Map.entry("LOW_BALL", "Digits 0-4 only"),
		Map.entry("MOUNTAIN", "Rises then falls"),
		Map.entry("DOUBLE_HOP", "AxAxA pattern"),
		Map.entry("HIGH_ROLLER", "Digits 5-9 only"),
		Map.entry("VALLEY", "Falls then rises"),
		Map.entry("CONTIGUOUS_TWO_PAIR", "Two pairs in a row"),
		Map.entry("MINI_ECHO", "Doubled pair"),
		Map.entry("ALTERNATOR", "Even/odd alternates"),
		Map.entry("FLUSH", "All same parity"),
		Map.entry("CONTIGUOUS_TRIPS", "3 same in a row"),
		Map.entry("DEEP_VOID", "Has 00"),
		Map.entry("FEATHER", "Digit sum under 15"),
		Map.entry("BLACKJACK", "Digits sum to 21"),
		Map.entry("BOAT", "Full house"),
		Map.entry("POCKET_MIRROR", "Has 4+ palindrome"),
		Map.entry("SNAKE_EYES", "Only pair is 1s"),
		Map.entry("NICE", "Has 69"),
		Map.entry("MEANING", "Has 42"),
		Map.entry("SIXTY_SEVEN", "Has 67"),
		Map.entry("EIGHTY_SIX", "Has 86"),
		Map.entry("BALANCED", "Halves sum equal"),
		Map.entry("RHYME", "Repeated block"),
		Map.entry("SEQUENCE_3", "Run of 3 digits"),
		Map.entry("CONSEC_PAIR_ADJACENT", "Adjacent pair in a row"),
		Map.entry("CONSEC_PAIR_NEARBY", "Split pair in a row"),
		Map.entry("MESA", "Rise-fall with flats"),
		Map.entry("PRIME", "Prime"),
		Map.entry("TRINITY", "Three distinct digits"),
		Map.entry("DOZEN", "Divisible by 12"),
		Map.entry("CANYON", "Fall-rise with flats"),
		Map.entry("FIVE_DIGITS", "Five digits"),
		Map.entry("ELEVEN", "Divisible by 11"),
		Map.entry("HARSHAD", "Divisible by digit sum"),
		Map.entry("CLEAN", "Ends 0"),
		Map.entry("SEMI_CLEAN", "Ends 5"),
		Map.entry("EQUILIBRIUM", "First matches last"),
		Map.entry("SANDWICH", "Ends match, middle differs"),
		Map.entry("HILLS", "Zigzag digits"),
		Map.entry("TRIPS", "3 of a kind"),
		Map.entry("LUCKY_SEVEN_DIV", "Divisible by 7"),
		Map.entry("HETEROGENEOUS", "All digits differ"),
		Map.entry("MINI_SCRAMBLE", "Has sorted run of 3+"),
		Map.entry("GAP_ONE", "Ends differ by 1"),
		Map.entry("TWO_PAIR", "Two pairs"),
		Map.entry("DUNES", "Alternating slopes"),
		Map.entry("HOPSCOTCH", "Lone AxA pattern"),
		Map.entry("GHOST", "Exactly one 0"),
		Map.entry("QUARTET", "Four distinct digits"),
		Map.entry("HYDROGEN", "Exactly one 1"),
		Map.entry("HELIUM", "Exactly one 2"),
		Map.entry("CARBON", "Exactly one 6"),
		Map.entry("OXYGEN", "Exactly one 8"),
		Map.entry("LITHIUM", "Exactly one 3"),
		Map.entry("BERYLLIUM", "Exactly one 4"),
		Map.entry("BORON", "Exactly one 5"),
		Map.entry("NITROGEN", "Exactly one 7"),
		Map.entry("FLUORINE", "Exactly one 9"),
		Map.entry("GROUNDED", "First under last"),
		Map.entry("CONTIGUOUS_PAIR", "Has a double"),
		Map.entry("LUCKY_7", "Has 7"),
		Map.entry("EVEN", "Even"),
		Map.entry("ODD", "Odd"),
		Map.entry("LIFTOFF", "First over last"),
		Map.entry("VOID", "No zeros"),
		Map.entry("NEIGHBORS", "Values touch"),
		Map.entry("PAIR", "Has a pair"),
		Map.entry("SIX_DIGITS", "Six digits"));

	/** Short hint for a badge id, "" when unknown. */
	public static String descOf(String id) {
		String d = DESC.get(id);
		return d == null ? "" : d;
	}
}
