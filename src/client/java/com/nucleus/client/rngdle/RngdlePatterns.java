package com.nucleus.client.rngdle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import com.nucleus.NucleusMod;
import static com.nucleus.client.rngdle.RngdleBadges.*;
import static com.nucleus.client.rngdle.RngdleAnalyzer.*;
import static com.nucleus.client.rngdle.RngdleGame.*;

/**
 * RNGdle number-pattern helpers used by {@link RngdleAnalyzer}: digit sequences,
 * pairs, splits, palindromes, primes, powers and the math sets behind them.
 */
public final class RngdlePatterns {
	private RngdlePatterns() {
	}

	// ------------------------------------------------------------------
	// Exact engine port: helpers + analyze(). Operates on String s
	// (no leading zeros, since String.valueOf(n)), int[] d, counts.
	// ------------------------------------------------------------------
	static final java.util.Set<Integer> FACTORIALS = new java.util.HashSet<>(
		java.util.Arrays.asList(1, 2, 6, 24, 120, 720, 5040, 40320, 362880));
	static final java.util.Set<Integer> FIBS = new java.util.HashSet<>();
	static final java.util.Set<Integer> PRONICS = new java.util.HashSet<>();

	static {
		FIBS.add(0);
		FIBS.add(1);
		int fa = 0;
		int fb = 1;
		while (fb <= 1000000) {
			FIBS.add(fb);
			int nc = fa + fb;
			fa = fb;
			fb = nc;
		}
		for (int k = 0; (long) k * (k + 1) <= 1000000; k++) {
			PRONICS.add(k * (k + 1));
		}
	}

	static boolean isPerfectPower(int n, int exp) {
		if (n <= 1) {
			return true;
		}
		for (int b = 2;; b++) {
			long v = 1;
			for (int i = 0; i < exp; i++) {
				v *= b;
				if (v > n) {
					break;
				}
			}
			if (v > n) {
				return false;
			}
			if (v == n) {
				return true;
			}
		}
	}

	static boolean isPowerOfInclOne(int n, int k) {
		if (n <= 0) {
			return false;
		}
		long v = 1;
		while (v < n) {
			v *= k;
		}
		return v == n;
	}

	static boolean isPrime(int n) {
		if (n < 2) {
			return false;
		}
		if (n % 2 == 0) {
			return n == 2;
		}
		for (int i = 3; (long) i * i <= n; i += 2) {
			if (n % i == 0) {
				return false;
			}
		}
		return true;
	}

	static boolean straightRun(int[] d, int len) {
		for (int i = 0; i + len <= d.length; i++) {
			boolean asc = true;
			boolean desc = true;
			for (int k = 1; k < len; k++) {
				if (d[i + k] - d[i + k - 1] != 1) {
					asc = false;
				}
				if (d[i + k] - d[i + k - 1] != -1) {
					desc = false;
				}
			}
			if (asc || desc) {
				return true;
			}
		}
		return false;
	}

	static boolean mountain(int[] d) {
		int n = d.length;
		if (n < 3) {
			return false;
		}
		int i = 0;
		while (i + 1 < n && d[i] < d[i + 1]) {
			i++;
		}
		if (i == 0 || i == n - 1) {
			return false;
		}
		while (i + 1 < n && d[i] > d[i + 1]) {
			i++;
		}
		return i == n - 1;
	}

	static boolean valley(int[] d) {
		int n = d.length;
		if (n < 3) {
			return false;
		}
		int i = 0;
		while (i + 1 < n && d[i] > d[i + 1]) {
			i++;
		}
		if (i == 0 || i == n - 1) {
			return false;
		}
		while (i + 1 < n && d[i] < d[i + 1]) {
			i++;
		}
		return i == n - 1;
	}

	static boolean hills(int[] d) {
		if (d.length < 3) {
			return false;
		}
		int prev = 0;
		for (int i = 1; i < d.length; i++) {
			int diff = d[i] - d[i - 1];
			if (diff == 0) {
				return false;
			}
			int sign = diff > 0 ? 1 : -1;
			if (prev != 0 && sign == prev) {
				return false;
			}
			prev = sign;
		}
		return true;
	}

	static boolean strictInc(int[] d) {
		for (int i = 1; i < d.length; i++) {
			if (d[i] <= d[i - 1]) {
				return false;
			}
		}
		return d.length >= 2;
	}

	static boolean strictDec(int[] d) {
		for (int i = 1; i < d.length; i++) {
			if (d[i] >= d[i - 1]) {
				return false;
			}
		}
		return d.length >= 2;
	}

	static boolean consecInc(int[] d) {
		for (int i = 1; i < d.length; i++) {
			if (d[i] - d[i - 1] != 1) {
				return false;
			}
		}
		return d.length >= 2;
	}

	static boolean consecDec(int[] d) {
		for (int i = 1; i < d.length; i++) {
			if (d[i] - d[i - 1] != -1) {
				return false;
			}
		}
		return d.length >= 2;
	}

	static boolean arithmetic(int[] d) {
		if (d.length < 3) {
			return false;
		}
		int diff = d[1] - d[0];
		for (int i = 2; i < d.length; i++) {
			if (d[i] - d[i - 1] != diff) {
				return false;
			}
		}
		return true;
	}

	static boolean absArith(int[] d) {
		if (d.length < 3) {
			return false;
		}
		int a = Math.abs(d[1] - d[0]);
		for (int i = 2; i < d.length; i++) {
			if (Math.abs(d[i] - d[i - 1]) != a) {
				return false;
			}
		}
		return true;
	}

	static boolean turtle(int[] d) {
		if (d.length < 2) {
			return false;
		}
		for (int i = 1; i < d.length; i++) {
			if (Math.abs(d[i] - d[i - 1]) > 1) {
				return false;
			}
		}
		return true;
	}

	static boolean alternator(int[] d) {
		if (d.length < 2) {
			return false;
		}
		for (int i = 1; i < d.length; i++) {
			if (d[i] % 2 == d[i - 1] % 2) {
				return false;
			}
		}
		return true;
	}

	static boolean allSameParity(int[] d) {
		if (d.length < 1) {
			return false;
		}
		int p = d[0] % 2;
		for (int x : d) {
			if (x % 2 != p) {
				return false;
			}
		}
		return true;
	}

	static boolean strobogrammatic(String s) {
		StringBuilder out = new StringBuilder();
		for (int i = s.length() - 1; i >= 0; i--) {
			char c = s.charAt(i);
			char m;
			if (c == '0') {
				m = '0';
			} else if (c == '1') {
				m = '1';
			} else if (c == '6') {
				m = '9';
			} else if (c == '8') {
				m = '8';
			} else if (c == '9') {
				m = '6';
			} else {
				return false;
			}
			out.append(m);
		}
		return out.toString().equals(s);
	}

	static boolean pLeadingZero(String s) {
		return s.length() > 1 && s.charAt(0) == '0';
	}

	static boolean pMultiPart(java.util.List<String> parts) {
		for (String p : parts) {
			if (p.length() >= 2) {
				return true;
			}
		}
		return false;
	}

	static boolean pMultiPartArr(String[] parts) {
		for (String p : parts) {
			if (p.length() >= 2) {
				return true;
			}
		}
		return false;
	}

	static boolean pConsecSet(int[] nums) {
		int[] t = nums.clone();
		java.util.Arrays.sort(t);
		for (int i = 1; i < t.length; i++) {
			if (t[i] - t[i - 1] != 1) {
				return false;
			}
		}
		return true;
	}

	static int[] pDigitCounts(String s) {
		int[] m = new int[10];
		for (int i = 0; i < s.length(); i++) {
			char ch = s.charAt(i);
			if (ch >= '0' && ch <= '9') {
				m[ch - '0']++;
			}
		}
		return m;
	}

	static boolean pContig(String s, String digit, int count) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < count; i++) {
			sb.append(digit);
		}
		return s.contains(sb.toString());
	}

	static boolean pOrdered(int[] nums) {
		if (nums.length < 2) {
			return true;
		}
		boolean inc = true;
		boolean dec = true;
		for (int i = 1; i < nums.length; i++) {
			if (nums[i] <= nums[i - 1]) {
				inc = false;
			}
			if (nums[i] >= nums[i - 1]) {
				dec = false;
			}
		}
		return inc || dec;
	}

	static boolean pHasSequence(String s, int len, boolean strictAsc) {
		if (s.length() < len || len <= 0) {
			return false;
		}
		for (int i = 0; i <= s.length() - len; i++) {
			int a = s.charAt(i);
			if (strictAsc) {
				boolean ok = true;
				for (int k = 1; k < len; k++) {
					if (s.charAt(i + k) != a + k) {
						ok = false;
						break;
					}
				}
				if (ok) {
					return true;
				}
			} else {
				if (i + 1 >= s.length()) {
					continue;
				}
				int dir = s.charAt(i + 1) - a;
				if (dir == 1 || dir == -1) {
					boolean ok = true;
					for (int k = 1; k < len; k++) {
						if (s.charAt(i + k) != a + k * dir) {
							ok = false;
							break;
						}
					}
					if (ok) {
						return true;
					}
				}
			}
		}
		return false;
	}

	static int[] pPairExact(String s) {
		for (int t = 1; t < s.length(); t++) {
			String left = s.substring(0, t);
			String right = s.substring(t);
			if (pLeadingZero(left) || pLeadingZero(right) || !pMultiPartArr(new String[]{left, right})) {
				continue;
			}
			int a = Integer.parseInt(left);
			int b = Integer.parseInt(right);
			if (Math.abs(a - b) == 1) {
				return new int[]{a, b};
			}
		}
		return null;
	}

	static String pTripleCacheK = null;
	static boolean pTripleCacheValid = false;
	static int[] pTripleCacheV = null;
	static String pQuadCacheK = null;
	static boolean pQuadCacheValid = false;
	static int[] pQuadCacheV = null;

	static int[] pTripleExact(String s) {
		if (!pTripleCacheValid || !s.equals(pTripleCacheK)) {
			pTripleCacheK = s;
			pTripleCacheV = pTripleExactScan(s);
			pTripleCacheValid = true;
		}
		return pTripleCacheV;
	}

	static int[] pQuadExact(String s) {
		if (!pQuadCacheValid || !s.equals(pQuadCacheK)) {
			pQuadCacheK = s;
			pQuadCacheV = pQuadExactScan(s);
			pQuadCacheValid = true;
		}
		return pQuadCacheV;
	}

	static int[] pTripleExactScan(String s) {
		for (int t = 1; t < s.length() - 1; t++) {
			for (int i = t + 1; i < s.length(); i++) {
				String[] parts = new String[]{s.substring(0, t), s.substring(t, i), s.substring(i)};
				boolean bad = false;
				for (String p : parts) {
					if (pLeadingZero(p)) {
						bad = true;
						break;
					}
				}
				if (bad || !pMultiPartArr(parts)) {
					continue;
				}
				int[] nums = new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
				if (pConsecSet(nums)) {
					return nums;
				}
			}
		}
		return null;
	}

	static int[] pQuadExactScan(String s) {
		for (int t = 1; t < s.length() - 2; t++) {
			for (int i = t + 1; i < s.length() - 1; i++) {
				for (int r = i + 1; r < s.length(); r++) {
					String[] parts = new String[]{s.substring(0, t), s.substring(t, i), s.substring(i, r), s.substring(r)};
					boolean bad = false;
					for (String p : parts) {
						if (pLeadingZero(p)) {
							bad = true;
							break;
						}
					}
					if (bad || !pMultiPartArr(parts)) {
						continue;
					}
					int[] nums = new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])};
					if (pConsecSet(nums)) {
						return nums;
					}
				}
			}
		}
		return null;
	}

	static int[] pPairAdjacent(String s) {
		for (int t = 0; t < s.length(); t++) {
			for (int i = 1; i <= s.length() - t - 1; i++) {
				String r = s.substring(t, t + i);
				if (pLeadingZero(r)) {
					continue;
				}
				int a = Integer.parseInt(r);
				int[] cands = new int[]{a + 1, a - 1};
				for (int v : cands) {
					if (v < 0) {
						continue;
					}
					String ns = String.valueOf(v);
					int o = t + i + ns.length();
					if (o > s.length()) {
						continue;
					}
					String seg = s.substring(t + i, o);
					if (seg.equals(ns) && pMultiPartArr(new String[]{r, seg})) {
						if (t == 0 && o == s.length()) {
							continue;
						}
						return new int[]{a, v};
					}
				}
			}
		}
		return null;
	}

	static int[][] pPairNearby(String s) {
		java.util.List<int[]> vals = new java.util.ArrayList<>();
		java.util.List<String> strs = new java.util.ArrayList<>();
		for (int i = 0; i < s.length(); i++) {
			for (int r = 1; r <= s.length() - i; r++) {
				String a = s.substring(i, i + r);
				if (pLeadingZero(a)) {
					continue;
				}
				vals.add(new int[]{Integer.parseInt(a), i, i + r});
				strs.add(a);
			}
		}
		for (int e = 0; e < vals.size(); e++) {
			for (int ii = e + 1; ii < vals.size(); ii++) {
				int[] rv = vals.get(e);
				int[] av = vals.get(ii);
				String rs = strs.get(e);
				String as = strs.get(ii);
				if (Math.abs(rv[0] - av[0]) == 1 && pMultiPartArr(new String[]{rs, as})
					&& ((!(rv[2] > av[1]) && !(av[2] > rv[1])) || rv[2] <= av[1] || av[2] <= rv[1])
					&& rv[2] != av[1] && av[2] != rv[1]) {
					return new int[][]{rv, av};
				}
			}
		}
		return null;
	}

	static final class NAdj {
		final int[] numbers;
		final int[] splits;
		final int start;
		final int end;

		NAdj(int[] numbers, int[] splits, int start, int end) {
			this.numbers = numbers;
			this.splits = splits;
			this.start = start;
			this.end = end;
		}
	}

	static NAdj pNAdjacentBuild(String s, int start, int firstLen, int firstVal, int dir, int count) {
		java.util.List<Integer> numbers = new java.util.ArrayList<>();
		java.util.List<Integer> splits = new java.util.ArrayList<>();
		java.util.List<String> parts = new java.util.ArrayList<>();
		numbers.add(firstVal);
		splits.add(start);
		int cursor = start + firstLen;
		parts.add(s.substring(start, start + firstLen));
		for (int k = 1; k < count; k++) {
			int v = firstVal + k * dir;
			if (v < 0) {
				return null;
			}
			String vs = String.valueOf(v);
			if (cursor + vs.length() > s.length()) {
				return null;
			}
			String seg = s.substring(cursor, cursor + vs.length());
			if (!seg.equals(vs)) {
				return null;
			}
			numbers.add(v);
			splits.add(cursor);
			parts.add(seg);
			cursor += vs.length();
		}
		if (!pMultiPart(parts)) {
			return null;
		}
		int[] nums = new int[numbers.size()];
		int[] spl = new int[splits.size()];
		for (int i = 0; i < numbers.size(); i++) {
			nums[i] = numbers.get(i);
			spl[i] = splits.get(i);
		}
		return new NAdj(nums, spl, start, cursor);
	}

	static NAdj pNAdjacentAt(String s, int count, int start) {
		if (count < 2) {
			return null;
		}
		for (int len = 1; len <= s.length() - start - (count - 1); len++) {
			String part = s.substring(start, start + len);
			if (pLeadingZero(part)) {
				continue;
			}
			int val = Integer.parseInt(part);
			NAdj up = pNAdjacentBuild(s, start, len, val, 1, count);
			if (up != null) {
				return up;
			}
			NAdj down = pNAdjacentBuild(s, start, len, val, -1, count);
			if (down != null) {
				return down;
			}
		}
		return null;
	}

	static NAdj pNAdjacent(String s, int count) {
		for (int i = 0; i < s.length(); i++) {
			NAdj r = pNAdjacentAt(s, count, i);
			if (r != null) {
				if (r.start == 0 && r.end == s.length()) {
					continue;
				}
				return r;
			}
		}
		return null;
	}

	static int[] pContigPairStarts(String s) {
		int[] counts = pDigitCounts(s);
		java.util.List<Integer> starts = new java.util.ArrayList<>();
		for (int digit = 0; digit <= 9; digit++) {
			if (counts[digit] == 2) {
				String ds = String.valueOf(digit);
				if (pContig(s, ds, 2)) {
					for (int t = 0; t < s.length() - 1; t++) {
						if (s.charAt(t) == ('0' + digit) && s.charAt(t + 1) == ('0' + digit)) {
							starts.add(t);
							break;
						}
					}
				}
			}
		}
		starts.sort(java.util.Comparator.naturalOrder());
		int[] out = new int[starts.size()];
		for (int i = 0; i < starts.size(); i++) {
			out[i] = starts.get(i);
		}
		return out;
	}

	static final class SplitRes {
		final int[] splits;
		final int[] numbers;

		SplitRes(int[] splits, int[] numbers) {
			this.splits = splits;
			this.numbers = numbers;
		}
	}

	interface IntArrayPred {
		boolean test(int[] nums);
	}

	static SplitRes pSplitParts(String s, int count, IntArrayPred pred) {
		int[] splits = new int[count];
		int[] nums = new int[count];
		if (pSplitRec(s, count, 0, 0, splits, nums, pred)) {
			return new SplitRes(splits.clone(), nums.clone());
		}
		return null;
	}

	static boolean pSplitRec(String s, int count, int idx, int start, int[] splits, int[] nums, IntArrayPred pred) {
		if (idx == count - 1) {
			String part = s.substring(start);
			if (pLeadingZero(part)) {
				return false;
			}
			splits[idx] = start;
			nums[idx] = (int) Long.parseLong(part);
			return pred.test(nums.clone());
		}
		int remaining = count - idx - 1;
		for (int end = start + 1; end <= s.length() - remaining; end++) {
			String part = s.substring(start, end);
			if (pLeadingZero(part)) {
				continue;
			}
			splits[idx] = start;
			nums[idx] = (int) Long.parseLong(part);
			if (pSplitRec(s, count, idx + 1, end, splits, nums, pred)) {
				return true;
			}
		}
		return false;
	}

	static SplitRes findArithmeticSplit(String s) {
		for (int count = 3; count <= s.length(); count++) {
			final int c = count;
			SplitRes r = pSplitParts(s, count, nums -> {
				int diff = nums[1] - nums[0];
				if (diff == -1 || diff == 0 || diff == 1) {
					return false;
				}
				for (int i = 2; i < nums.length; i++) {
					if (nums[i] - nums[i - 1] != diff) {
						return false;
					}
				}
				return true;
			});
			if (r != null) {
				return r;
			}
		}
		return null;
	}

	static SplitRes findGeometricSplit(String s) {
		for (int count = 3; count <= s.length(); count++) {
			SplitRes r = pSplitParts(s, count, nums -> {
				for (int v : nums) {
					if (v <= 0) {
						return false;
					}
				}
				if (nums[0] == nums[1]) {
					return false;
				}
				for (int t = 0; t + 2 < nums.length; t++) {
					long l = (long) nums[t + 1] * nums[t + 1];
					long rr = (long) nums[t] * nums[t + 2];
					if (l != rr) {
						return false;
					}
				}
				return true;
			});
			if (r != null) {
				return r;
			}
		}
		return null;
	}

	static SplitRes findEquation(String s) {
		return pSplitParts(s, 3, nums -> {
			int a = nums[0];
			int b = nums[1];
			int cc = nums[2];
			if (a == 0 || b == 0 || cc == 0) {
				return false;
			}
			return a + b == cc || a - b == cc || a * b == cc || (a % b == 0 && a / b == cc);
		});
	}

	static boolean isPalindromeStr(String s) {
		for (int i = 0, j = s.length() - 1; i < j; i++, j--) {
			if (s.charAt(i) != s.charAt(j)) {
				return false;
			}
		}
		return true;
	}

	static boolean isScrambledSeq(String s, int minLen) {
		if (s.length() < minLen) {
			return false;
		}
		int[] arr = new int[s.length()];
		for (int i = 0; i < s.length(); i++) {
			arr[i] = s.charAt(i) - '0';
		}
		java.util.Arrays.sort(arr);
		for (int i = 1; i < arr.length; i++) {
			if (arr[i] != arr[i - 1] + 1) {
				return false;
			}
		}
		return true;
	}

	static boolean hasContigRepeat(String s, int k) {
		for (int i = 0; i + k <= s.length(); i++) {
			boolean ok = true;
			for (int j = 1; j < k; j++) {
				if (s.charAt(i + j) != s.charAt(i)) {
					ok = false;
					break;
				}
			}
			if (ok) {
				return true;
			}
		}
		return false;
	}

	static boolean isAllDigitsInRange(String s, char lo, char hi) {
		if (s.isEmpty()) {
			return false;
		}
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c < lo || c > hi) {
				return false;
			}
		}
		return true;
	}

	static boolean isBinarySoul(String s) {
		return isAllDigitsInRange(s, '0', '1');
	}

	static boolean hasMiniEcho(String s) {
		for (int i = 0; i + 4 <= s.length(); i++) {
			if (s.substring(i, i + 2).equals(s.substring(i + 2, i + 4))) {
				return true;
			}
		}
		return false;
	}

	static boolean hasContigBoat(String s) {
		for (int i = 0; i + 5 <= s.length(); i++) {
			char a = s.charAt(i);
			char e = s.charAt(i + 3);
			if (s.charAt(i + 1) == a && s.charAt(i + 2) == a
				&& s.charAt(i + 4) == e && a != e) {
				return true;
			}
			char b = s.charAt(i);
			char f = s.charAt(i + 2);
			if (s.charAt(i + 1) == b && s.charAt(i + 3) == f && s.charAt(i + 4) == f && b != f) {
				return true;
			}
		}
		return false;
	}

	static boolean hasContigTwoPair(String s) {
		for (int i = 0; i + 3 < s.length(); i++) {
			if (s.charAt(i) == s.charAt(i + 1) && s.charAt(i + 2) == s.charAt(i + 3)
				&& s.charAt(i) != s.charAt(i + 2)) {
				return true;
			}
		}
		return false;
	}

	static int withCount(int[] cntArr, int k) {
		int c = 0;
		for (int v : cntArr) {
			if (v >= k) {
				c++;
			}
		}
		return c;
	}

	static int countExact(int[] cntArr, int k) {
		int c = 0;
		for (int v : cntArr) {
			if (v == k) {
				c++;
			}
		}
		return c;
	}
}
