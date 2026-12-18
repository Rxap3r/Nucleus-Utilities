package com.nucleus.client.rngdle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import com.nucleus.NucleusMod;
import static com.nucleus.client.rngdle.RngdlePatterns.*;
import static com.nucleus.client.rngdle.RngdleBadges.*;
import static com.nucleus.client.rngdle.RngdleGame.*;

/**
 * RNGdle badge engine: scans a rolled number and returns the badges it earns,
 * best per family, like the real engine. Pure function of the number.
 */
public final class RngdleAnalyzer {
	private RngdleAnalyzer() {
	}

	/** Full badge scan, best-per-family scoring like the real engine. */
	static List<Hit> analyze(int n) {
		String s = String.valueOf(n);
		int len = s.length();
		int[] d = new int[len];
		for (int i = 0; i < len; i++) {
			d[i] = s.charAt(i) - '0';
		}
		int[] cntArr = new int[10];
		for (int v : d) {
			cntArr[v]++;
		}
		int distinct = 0;
		for (int c : cntArr) {
			if (c > 0) {
				distinct++;
			}
		}
		int sum = 0;
		for (int v : d) {
			sum += v;
		}
		int prod = 1;
		for (int v : d) {
			prod *= v;
		}
		int maxCount = 0;
		for (int c : cntArr) {
			if (c > maxCount) {
				maxCount = c;
			}
		}
		int maxD = d[0];
		int minD = d[0];
		for (int v : d) {
			if (v > maxD) {
				maxD = v;
			}
			if (v < minD) {
				minD = v;
			}
		}

		List<Badge> found = new ArrayList<>(32);
		// BADGES order (233 tests).
		if (n == 69) {
			found.add(B_NICE_EXACT);
		}
		if (n == 777) {
			found.add(B_JACKPOT_EXACT);
		}
		if (s.contains("777777")) {
			found.add(B_JACKPOT_SIX);
		}
		if (n == 420) {
			found.add(B_BOTANIST_EXACT);
		}
		if (n == 666) {
			found.add(B_DEVIL_EXACT);
		}
		if (n == 1337) {
			found.add(B_LEET_EXACT);
		}
		if (n == 7734) {
			found.add(B_EXACT_HELL);
		}
		if (n == 80085) {
			found.add(B_EXACT_BOOB_80085);
		}
		if (n == 42) {
			found.add(B_MEANING_EXACT);
		}
		if (n == 911) {
			found.add(B_EMERGENCY_EXACT);
		}
		if (n == 696969) {
			found.add(B_VERY_VERY_NICE);
		}
		if (n == 420420) {
			found.add(B_HOTBOX);
		}
		if (n == 911911) {
			found.add(B_MAYDAY);
		}
		if (n == 424242) {
			found.add(B_UNIVERSAL_ANSWER);
		}
		if (n == 1984) {
			found.add(B_BIG_BROTHER_EXACT);
		}
		if (n == 0) {
			found.add(B_DIGIT_ZERO);
		}
		if (n == 1) {
			found.add(B_DIGIT_ONE);
		}
		if (n == 2) {
			found.add(B_DIGIT_TWO);
		}
		if (n == 3) {
			found.add(B_DIGIT_THREE);
		}
		if (n == 4) {
			found.add(B_DIGIT_FOUR);
		}
		if (n == 5) {
			found.add(B_DIGIT_FIVE);
		}
		if (n == 6) {
			found.add(B_DIGIT_SIX);
		}
		if (n == 7) {
			found.add(B_DIGIT_SEVEN);
		}
		if (n == 8) {
			found.add(B_DIGIT_EIGHT);
		}
		if (n == 9) {
			found.add(B_DIGIT_NINE);
		}
		if (n == 67) {
			found.add(B_SIXTY_SEVEN_EXACT);
		}
		if (n == 86) {
			found.add(B_EIGHTY_SIX_EXACT);
		}
		if (n == 101) {
			found.add(B_ORIENTATION_EXACT);
		}
		if (n == 365) {
			found.add(B_CALENDAR_EXACT);
		}
		if (n == 676767) {
			found.add(B_BRAINROT);
		}
		if (n == 365365) {
			found.add(B_GROUNDHOG_DAY);
		}
		if (n == 1000000) {
			found.add(B_ONE_MILLION);
		}
		if (n == 404) {
			found.add(B_ERROR_EXACT);
		}
		if (n == 86400) {
			found.add(B_FULL_DAY);
		}
		if (n == 17776) {
			found.add(B_FOOTBALL_17776);
		}
		if (n == 666666) {
			found.add(B_INFERNAL);
		}
		if (s.equals("247365") || s.equals("365247")) {
			found.add(B_ALWAYS);
		}
		if (s.equals("69420") || s.equals("42069")) {
			found.add(B_ULTIMEME_EXACT);
		}
		if (n == 8008 || n == 58008) {
			found.add(B_EXACT_BOOB);
		}
		if (isPerfectPower(n, 13)) {
			found.add(B_THIRTEENTH_POWER);
		}
		if (isPerfectPower(n, 17)) {
			found.add(B_SEVENTEENTH_POWER);
		}
		if (isPerfectPower(n, 19)) {
			found.add(B_NINETEENTH_POWER);
		}
		if (s.equals("6283") || s.equals("62831") || s.equals("628318")) {
			found.add(B_TAU);
		}
		if (s.equals("1618") || s.equals("16180") || s.equals("161803")) {
			found.add(B_GOLDEN_RATIO);
		}
		if (isPerfectPower(n, 10)) {
			found.add(B_TENTH_POWER);
		}
		if (isPerfectPower(n, 11)) {
			found.add(B_ELEVENTH_POWER);
		}
		if (n == 314 || n == 3141 || n == 31415 || n == 314159) {
			found.add(B_PI);
		}
		if (n == 271 || n == 2718 || n == 27182 || n == 271828) {
			found.add(B_E);
		}
		{
			int[] r = pQuadExact(s);
			if (r != null && pOrdered(r)) {
				found.add(B_CONSEC_QUAD_EXACT);
			}
		}
		if (isPerfectPower(n, 9)) {
			found.add(B_NINTH_POWER);
		}
		if (isPerfectPower(n, 8)) {
			found.add(B_EIGHTH_POWER);
		}
		if (n == 1 || n == 4 || n == 27 || n == 256 || n == 3125 || n == 46656 || n == 823543) {
			found.add(B_OUROBOROS);
		}
		if (isPerfectPower(n, 7)) {
			found.add(B_SEVENTH_POWER);
		}
		if (isPowerOfInclOne(n, 7)) {
			found.add(B_POWER_OF_SEVEN);
		}
		if (FACTORIALS.contains(n)) {
			found.add(B_FACTORIAL);
		}
		if (isPowerOfInclOne(n, 5)) {
			found.add(B_POWER_OF_FIVE);
		}
		if (s.contains("07734")) {
			found.add(B_HELLO);
		}
		if (pHasSequence(s, 6, false)) {
			found.add(B_SEQUENCE_6);
		}
		if (s.endsWith("00000")) {
			found.add(B_EON);
		}
		if (hasContigRepeat(s, 6)) {
			found.add(B_CONTIGUOUS_SIXES);
		}
		if (s.contains("00000")) {
			found.add(B_DEEP_VOID_FIVE);
		}
		if (len == 1) {
			found.add(B_ONE_DIGIT);
		}
		if (s.endsWith("99999")) {
			found.add(B_QUINT_NINE);
		}
		if (s.endsWith("50000")) {
			found.add(B_SEMI_EON);
		}
		if (isPerfectPower(n, 6)) {
			found.add(B_SIXTH_POWER);
		}
		if (isPowerOfInclOne(n, 3)) {
			found.add(B_POWER_OF_THREE);
		}
		if (isPerfectPower(n, 5)) {
			found.add(B_FIFTH_POWER);
		}
		if (s.contains("77777")) {
			found.add(B_JACKPOT_FIVE);
		}
		if (n > 0 && (n & (n - 1)) == 0) {
			found.add(B_POWER_OF_TWO);
		}
		if (s.contains("56789")) {
			found.add(B_ROYAL_FLUSH);
		}
		if (s.contains("58008")) {
			found.add(B_BOOB_58008);
		}
		if (s.contains("80085")) {
			found.add(B_BOOB_80085);
		}
		if (s.contains("31415")) {
			found.add(B_PI_CONTAINS_5);
		}
		if (s.contains("27182")) {
			found.add(B_E_CONTAINS_5);
		}
		if (s.contains("62831")) {
			found.add(B_TAU_SLICE_5);
		}
		if (consecInc(d)) {
			found.add(B_CASCADE);
		}
		if (FIBS.contains(n)) {
			found.add(B_FIBONACCI);
		}
		if (isPerfectPower(n, 4)) {
			found.add(B_FOURTH_POWER);
		}
		if (consecDec(d)) {
			found.add(B_WATERFALL);
		}
		if (pNAdjacent(s, 4) != null) {
			found.add(B_CONSEC_QUAD_CONTAINS);
		}
		{
			int[] r = pQuadExact(s);
			if (r != null && !pOrdered(r)) {
				found.add(B_CONSEC_QUAD_SCRAMBLED);
			}
		}
		if (len >= 2 && distinct == 1) {
			found.add(B_HOMOGENEOUS);
		}
		if (s.contains("69") && s.contains("420")) {
			found.add(B_ULTIMEME);
		}
		if (isBinarySoul(s)) {
			found.add(B_BINARY_SOUL);
		}
		if (s.contains("02468") || s.contains("13579") || s.contains("86420") || s.contains("97531")) {
			found.add(B_STRAIGHT_FLUSH);
		}
		if (len == 2) {
			found.add(B_TWO_DIGITS);
		}
		if (n != 1 && n != 2 && sum == prod) {
			found.add(B_SPY);
		}
		if (s.endsWith("0000")) {
			found.add(B_EPOCH);
		}
		if (s.endsWith("9999")) {
			found.add(B_QUAD_NINE);
		}
		if (s.endsWith("5000")) {
			found.add(B_SEMI_EPOCH);
		}
		if (isPerfectPower(n, 3)) {
			found.add(B_CUBE);
		}
		if (arithmetic(d)) {
			found.add(B_EVEN_SPACING);
		}
		{
			int[] r = pTripleExact(s);
			if (r != null && pOrdered(r)) {
				found.add(B_CONSEC_TRIPLE_EXACT);
			}
		}
		if (hasContigRepeat(s, 5)) {
			found.add(B_CONTIGUOUS_FIVES);
		}
		if (s.contains("0000")) {
			found.add(B_DEEP_VOID_FOUR);
		}
		if (strobogrammatic(s)) {
			found.add(B_STROBOGRAMMATIC);
		}
		if (straightRun(d, 5)) {
			found.add(B_STRAIGHT);
		}
		if (s.contains("7777")) {
			found.add(B_JACKPOT_FOUR);
		}
		if (s.contains("6969")) {
			found.add(B_VERY_NICE);
		}
		if (s.contains("4242")) {
			found.add(B_DEEPER_MEANING);
		}
		if (s.contains("6767")) {
			found.add(B_SIXTY_SEVEN_DOUBLE);
		}
		if (s.contains("1337")) {
			found.add(B_LEET);
		}
		if (s.contains("7734")) {
			found.add(B_HELL);
		}
		if (s.contains("8008")) {
			found.add(B_BOOB_8008);
		}
		if (s.contains("1984")) {
			found.add(B_BIG_BROTHER);
		}
		if (s.contains("3141")) {
			found.add(B_PI_CONTAINS_4);
		}
		if (s.contains("2718")) {
			found.add(B_E_CONTAINS_4);
		}
		if (s.contains("6283")) {
			found.add(B_TAU_SLICE_4);
		}
		{
			int[] r = pTripleExact(s);
			if (r != null && !pOrdered(r)) {
				found.add(B_CONSEC_TRIPLE_SCRAMBLED);
			}
		}
		if (len >= 2 && distinct == 2) {
			boolean zip = true;
			for (int i = 1; i < len; i++) {
				if (d[i] == d[i - 1]) {
					zip = false;
					break;
				}
			}
			if (zip) {
				found.add(B_ZIPPER);
			}
		}
		if (strictInc(d)) {
			found.add(B_ASCENSION);
		}
		if (findGeometricSplit(s) != null) {
			found.add(B_GEOMETRIC);
		}
		if (maxCount >= 5) {
			found.add(B_FIVE_OF_A_KIND);
		}
		if (pNAdjacent(s, 3) != null) {
			found.add(B_CONSEC_TRIPLE_CONTAINS);
		}
		{
			int[] starts = pContigPairStarts(s);
			boolean hit = false;
			for (int i = 0; i + 2 < starts.length; i++) {
				if (starts[i] + 2 == starts[i + 1] && starts[i + 1] + 2 == starts[i + 2]) {
					hit = true;
					break;
				}
			}
			if (hit) {
				found.add(B_CONTIGUOUS_THREE_PAIR);
			}
		}
		if (len == 4 && d[1] == d[2] && d[0] != d[1] && d[3] != d[1]) {
			found.add(B_FRAMED_PAIR);
		}
		if (len == 5 && d[1] == d[2] && d[2] == d[3] && d[0] != d[1] && d[4] != d[1]) {
			found.add(B_FRAMED_TRIPLE);
		}
		if (len == 6 && d[1] == d[2] && d[2] == d[3] && d[3] == d[4] && d[0] != d[1] && d[5] != d[4]) {
			found.add(B_FRAMED_QUAD);
		}
		if (strictDec(d)) {
			found.add(B_DECAY);
		}
		if (len == 3) {
			found.add(B_THREE_DIGITS);
		}
		if (len >= 2 && len % 2 == 0 && s.substring(0, len / 2).equals(s.substring(len / 2))) {
			found.add(B_ECHO);
		}
		if (s.endsWith("000")) {
			found.add(B_MILLENNIUM);
		}
		if (PRONICS.contains(n)) {
			found.add(B_PRONIC);
		}
		if (s.endsWith("999")) {
			found.add(B_TRIPLE_NINE);
		}
		if (s.endsWith("500")) {
			found.add(B_SEMI_MILLENNIUM);
		}
		if (n > 999000) {
			found.add(B_COLOSSAL);
		}
		if (isPerfectPower(n, 2)) {
			found.add(B_SQUARE);
		}
		if (absArith(d)) {
			found.add(B_EVEN_SPACING_ABS);
		}
		if (len >= 4 && distinct == 2) {
			boolean fire = false;
			for (int c : cntArr) {
				if (c == 1) {
					fire = true;
					break;
				}
			}
			if (fire) {
				found.add(B_FIREFLY);
			}
		}
		if (pPairExact(s) != null) {
			found.add(B_CONSEC_PAIR_EXACT);
		}
		if (isPalindromeStr(s)) {
			found.add(B_PALINDROME);
		}
		if (hasContigRepeat(s, 4)) {
			found.add(B_CONTIGUOUS_QUADS);
		}
		if (s.contains("000")) {
			found.add(B_DEEP_VOID_THREE);
		}
		if (turtle(d)) {
			found.add(B_TURTLE);
		}
		if (s.contains("007")) {
			found.add(B_SECRET_AGENT);
		}
		if (sum > 45) {
			found.add(B_HEAVY);
		}
		if (hasContigBoat(s)) {
			found.add(B_CONTIGUOUS_BOAT);
		}
		if (s.contains("777")) {
			found.add(B_JACKPOT);
		}
		if (s.contains("666")) {
			found.add(B_DEVIL);
		}
		if (pHasSequence(s, 4, false)) {
			found.add(B_SEQUENCE_4);
		}
		if (s.contains("404")) {
			found.add(B_ERROR);
		}
		if (s.contains("101")) {
			found.add(B_ORIENTATION);
		}
		if (s.contains("420")) {
			found.add(B_BOTANIST);
		}
		if (s.contains("911")) {
			found.add(B_EMERGENCY);
		}
		if (s.contains("314")) {
			found.add(B_PI_CONTAINS_3);
		}
		if (s.contains("271")) {
			found.add(B_E_CONTAINS_3);
		}
		if (s.contains("365")) {
			found.add(B_CALENDAR);
		}
		{
			boolean all3 = true;
			for (int v : d) {
				if (v % 3 != 0) {
					all3 = false;
					break;
				}
			}
			if (all3) {
				found.add(B_DIVISIBLE_BY_THREE);
			}
		}
		if (len >= 2 && distinct == len && (maxD - minD) == len - 1) {
			found.add(B_SCRAMBLE);
		}
		if (distinct == 2) {
			found.add(B_DUALITY);
		}
		if (len >= 2) {
			boolean rose = false;
			boolean ok = true;
			for (int i = 1; i < len; i++) {
				if (d[i] < d[i - 1]) {
					ok = false;
					break;
				}
				if (d[i] > d[i - 1]) {
					rose = true;
				}
			}
			if (ok && rose) {
				found.add(B_STEPS);
			}
		}
		if (findArithmeticSplit(s) != null) {
			found.add(B_ARITHMETIC);
		}
		if (len == 6 && d[1] == d[2] && d[3] == d[4] && d[1] != d[3] && d[0] != d[1] && d[5] != d[4]) {
			found.add(B_FRAMED_DOUBLE);
		}
		if (len >= 2) {
			boolean fell = false;
			boolean ok = true;
			for (int i = 1; i < len; i++) {
				if (d[i] > d[i - 1]) {
					ok = false;
					break;
				}
				if (d[i] < d[i - 1]) {
					fell = true;
				}
			}
			if (ok && fell) {
				found.add(B_SLOPES);
			}
		}
		if (len >= 4 && d[0] == d[1] && d[len - 1] == d[len - 2] && d[0] != d[len - 1]) {
			found.add(B_PAIRED_BOOKENDS);
		}
		if (len == 4) {
			found.add(B_FOUR_DIGITS);
		}
		if (countExact(cntArr, 2) >= 3) {
			found.add(B_THREE_PAIR);
		}
		if (len >= 4 && s.substring(0, 2).equals(s.substring(len - 2))) {
			found.add(B_BOOKENDS);
		}
		if (len >= 4 && d[0] == d[len - 1] && d[1] == d[len - 2]) {
			found.add(B_MIRROR_BOOKENDS);
		}
		if (s.endsWith("00")) {
			found.add(B_CENTURY);
		}
		if (s.endsWith("99")) {
			found.add(B_DOUBLE_NINE);
		}
		if (s.endsWith("25")) {
			found.add(B_QUARTER_CENTURY);
		}
		if (s.endsWith("50")) {
			found.add(B_SEMI_CENTURY);
		}
		if (s.endsWith("75")) {
			found.add(B_THREE_QUARTER_CENTURY);
		}
		if (maxCount >= 4) {
			found.add(B_QUADS);
		}
		if (findEquation(s) != null) {
			found.add(B_EQUATION);
		}
		if (isAllDigitsInRange(s, '0', '4')) {
			found.add(B_LOW_BALL);
		}
		if (mountain(d)) {
			found.add(B_MOUNTAIN);
		}
		if (len >= 5 && distinct >= 2) {
			boolean hop = false;
			for (int e = 0; e <= len - 5; e++) {
				if (s.charAt(e + 2) == s.charAt(e) && s.charAt(e + 4) == s.charAt(e)) {
					hop = true;
					break;
				}
			}
			if (hop) {
				found.add(B_DOUBLE_HOP);
			}
		}
		if (isAllDigitsInRange(s, '5', '9')) {
			found.add(B_HIGH_ROLLER);
		}
		if (valley(d)) {
			found.add(B_VALLEY);
		}
		if (hasContigTwoPair(s)) {
			found.add(B_CONTIGUOUS_TWO_PAIR);
		}
		if (hasMiniEcho(s)) {
			found.add(B_MINI_ECHO);
		}
		if (alternator(d)) {
			found.add(B_ALTERNATOR);
		}
		if (allSameParity(d)) {
			found.add(B_FLUSH);
		}
		if (hasContigRepeat(s, 3)) {
			found.add(B_CONTIGUOUS_TRIPS);
		}
		if (s.contains("00")) {
			found.add(B_DEEP_VOID);
		}
		if (sum < 15) {
			found.add(B_FEATHER);
		}
		if (sum == 21) {
			found.add(B_BLACKJACK);
		}
		{
			int[] vals = cntArr.clone();
			java.util.Arrays.sort(vals);
			int top0 = vals[vals.length - 1];
			int top1 = vals.length >= 2 ? vals[vals.length - 2] : 0;
			if (top0 >= 3 && top1 >= 2) {
				found.add(B_BOAT);
			}
		}
		{
			boolean pm = false;
			for (int wl = 4; wl <= len; wl++) {
				for (int i = 0; i + wl <= len; i++) {
					if (isPalindromeStr(s.substring(i, i + wl))) {
						pm = true;
						break;
					}
				}
				if (pm) {
					break;
				}
			}
			if (pm) {
				found.add(B_POCKET_MIRROR);
			}
		}
		if (cntArr[1] == 2) {
			boolean snake = true;
			for (int k = 0; k <= 9; k++) {
				if (k != 1 && cntArr[k] >= 2) {
					snake = false;
					break;
				}
			}
			if (snake) {
				found.add(B_SNAKE_EYES);
			}
		}
		if (s.contains("69")) {
			found.add(B_NICE);
		}
		if (s.contains("42")) {
			found.add(B_MEANING);
		}
		if (s.contains("67")) {
			found.add(B_SIXTY_SEVEN);
		}
		if (s.contains("86")) {
			found.add(B_EIGHTY_SIX);
		}
		if (len >= 2 && len % 2 == 0) {
			int h = len / 2;
			int a = 0;
			int b = 0;
			for (int i = 0; i < h; i++) {
				a += d[i];
				b += d[h + i];
			}
			if (a == b) {
				found.add(B_BALANCED);
			}
		}
		{
			boolean rhyme = false;
			for (int wl = 2; wl <= len - 1 && !rhyme; wl++) {
				for (int i = 0; i + wl <= len; i++) {
					if (s.indexOf(s.substring(i, i + wl), i + wl) != -1) {
						rhyme = true;
						break;
					}
				}
			}
			if (rhyme) {
				found.add(B_RHYME);
			}
		}
		if (pHasSequence(s, 3, false)) {
			found.add(B_SEQUENCE_3);
		}
		if (pPairAdjacent(s) != null) {
			found.add(B_CONSEC_PAIR_ADJACENT);
		}
		if (pPairNearby(s) != null) {
			found.add(B_CONSEC_PAIR_NEARBY);
		}
		{
			boolean rose = false;
			boolean fell = false;
			boolean bad = false;
			for (int i = 1; i < len; i++) {
				int a = d[i];
				int b = d[i - 1];
				if (a > b) {
					if (fell) {
						bad = true;
						break;
					}
					rose = true;
				} else if (a < b) {
					fell = true;
				}
			}
			if (!bad && rose && fell) {
				found.add(B_MESA);
			}
		}
		if (isPrime(n)) {
			found.add(B_PRIME);
		}
		if (distinct == 3) {
			found.add(B_TRINITY);
		}
		if (n > 0 && n % 12 == 0) {
			found.add(B_DOZEN);
		}
		{
			boolean rose = false;
			boolean fell = false;
			boolean bad = false;
			for (int i = 1; i < len; i++) {
				int a = d[i];
				int b = d[i - 1];
				if (a < b) {
					if (rose) {
						bad = true;
						break;
					}
					fell = true;
				} else if (a > b) {
					rose = true;
				}
			}
			if (!bad && rose && fell) {
				found.add(B_CANYON);
			}
		}
		if (len == 5) {
			found.add(B_FIVE_DIGITS);
		}
		if (n > 0 && n % 11 == 0) {
			found.add(B_ELEVEN);
		}
		if (sum > 0 && n % sum == 0) {
			found.add(B_HARSHAD);
		}
		if (s.endsWith("0")) {
			found.add(B_CLEAN);
		}
		if (s.endsWith("5")) {
			found.add(B_SEMI_CLEAN);
		}
		if (len >= 2 && d[0] == d[len - 1]) {
			found.add(B_EQUILIBRIUM);
		}
		if (len >= 3 && d[0] == d[len - 1]) {
			boolean anyDiff = false;
			for (int i = 1; i < len - 1; i++) {
				if (d[i] != d[0]) {
					anyDiff = true;
					break;
				}
			}
			if (anyDiff) {
				found.add(B_SANDWICH);
			}
		}
		if (len >= 4 && hills(d)) {
			found.add(B_HILLS);
		}
		if (countExact(cntArr, 3) > 0) {
			found.add(B_TRIPS);
		}
		if (n > 0 && n % 7 == 0) {
			found.add(B_LUCKY_SEVEN_DIV);
		}
		if (distinct == len) {
			found.add(B_HETEROGENEOUS);
		}
		{
			boolean ms = false;
			for (int wl = 3; wl <= len && !ms; wl++) {
				for (int i = 0; i + wl <= len; i++) {
					if (isScrambledSeq(s.substring(i, i + wl), 3)) {
						ms = true;
						break;
					}
				}
			}
			if (ms) {
				found.add(B_MINI_SCRAMBLE);
			}
		}
		if (len >= 2 && Math.abs(d[0] - d[len - 1]) == 1) {
			found.add(B_GAP_ONE);
		}
		if (withCount(cntArr, 2) >= 2) {
			found.add(B_TWO_PAIR);
		}
		{
			String coll = "" + s.charAt(0);
			for (int i = 1; i < len; i++) {
				if (s.charAt(i) != s.charAt(i - 1)) {
					coll += s.charAt(i);
				}
			}
			boolean dunes = true;
			if (coll.length() < 4) {
				dunes = false;
			} else {
				for (int i = 2; i < coll.length(); i++) {
					int p = coll.charAt(i - 2) - '0';
					int q = coll.charAt(i - 1) - '0';
					int r = coll.charAt(i) - '0';
					int a = q - p;
					int b = r - q;
					if ((a > 0 && b > 0) || (a < 0 && b < 0)) {
						dunes = false;
						break;
					}
				}
			}
			if (dunes) {
				found.add(B_DUNES);
			}
		}
		if (len >= 3 && distinct >= 2) {
			boolean hop = false;
			for (int e = 0; e <= len - 3; e++) {
				if (s.charAt(e + 2) == s.charAt(e)) {
					boolean ahead = len > e + 4 && s.charAt(e + 4) == s.charAt(e);
					boolean behind = e >= 2 && s.charAt(e - 2) == s.charAt(e);
					if (!ahead && !behind) {
						hop = true;
						break;
					}
				}
			}
			if (hop) {
				found.add(B_HOPSCOTCH);
			}
		}
		if (cntArr[0] == 1) {
			found.add(B_GHOST);
		}
		if (distinct == 4) {
			found.add(B_QUARTET);
		}
		if (cntArr[1] == 1) {
			found.add(B_HYDROGEN);
		}
		if (cntArr[2] == 1) {
			found.add(B_HELIUM);
		}
		if (cntArr[6] == 1) {
			found.add(B_CARBON);
		}
		if (cntArr[8] == 1) {
			found.add(B_OXYGEN);
		}
		if (cntArr[3] == 1) {
			found.add(B_LITHIUM);
		}
		if (cntArr[4] == 1) {
			found.add(B_BERYLLIUM);
		}
		if (cntArr[5] == 1) {
			found.add(B_BORON);
		}
		if (cntArr[7] == 1) {
			found.add(B_NITROGEN);
		}
		if (cntArr[9] == 1) {
			found.add(B_FLUORINE);
		}
		if (len >= 2 && d[0] < d[len - 1]) {
			found.add(B_GROUNDED);
		}
		if (hasContigRepeat(s, 2)) {
			found.add(B_CONTIGUOUS_PAIR);
		}
		if (s.contains("7")) {
			found.add(B_LUCKY_7);
		}
		if (n % 2 == 0) {
			found.add(B_EVEN);
		}
		if (n % 2 == 1) {
			found.add(B_ODD);
		}
		if (len >= 2 && d[0] > d[len - 1]) {
			found.add(B_LIFTOFF);
		}
		if (!s.contains("0")) {
			found.add(B_VOID);
		}
		{
			boolean nb = false;
			for (int i = 0; i + 1 < len; i++) {
				if (Math.abs(d[i] - d[i + 1]) == 1) {
					nb = true;
					break;
				}
			}
			if (nb) {
				found.add(B_NEIGHBORS);
			}
		}
		if (maxCount >= 2) {
			found.add(B_PAIR);
		}
		if (len == 6) {
			found.add(B_SIX_DIGITS);
		}

		// Family supersession: keep max-EP per family (strict > keeps first on tie).
		Map<String, Badge> bestByFamily = new HashMap<>();
		for (Badge b : found) {
			Badge prev = bestByFamily.get(b.family());
			if (prev == null || b.ep() > prev.ep()) {
				bestByFamily.put(b.family(), b);
			}
		}
		List<Hit> out = new ArrayList<>();
		for (Badge b : found) {
			if (bestByFamily.get(b.family()) == b) {
				out.add(new Hit(b));
			}
		}
		// Worst first: the reveal climbs from dud badges to the bangers.
		out.sort((a, b) -> Long.compare(a.badge().ep(), b.badge().ep()));
		return out;
	}
}
