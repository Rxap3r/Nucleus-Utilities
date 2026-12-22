package com.nucleus.client.jackpot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.Locale;
import com.nucleus.client.jackpot.JackpotAnimation.Coin;
import com.nucleus.client.jackpot.JackpotAnimation.DropType;
import com.nucleus.client.jackpot.JackpotAnimation.Stage;
import static com.nucleus.client.jackpot.JackpotWheelFx.*;
import static com.nucleus.client.jackpot.JackpotHud.*;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTheme;

/**
 * Win-side drawing for the gambling show: MAXWIN reveal, Jade finale, strobe
 * border, mini-gamble stage, intro letters, gold line effects, glitter and rays.
 */
public final class JackpotCelebrationFx {
	private JackpotCelebrationFx() {
	}

	/**
	 * The reveal: the 3D item pop owns the middle of the screen (rendered
	 * after the HUD), framed by a tier banner up top and the coin counter
	 * rolling up to the drop's live price along the bottom.
	 */
	static void drawMaxWin(GuiGraphicsExtractor gfx, Minecraft client, int w, int h, int cx, long now) {
		Font font = client.font;
		float u = clampUnit(w, h);
		double rt = JackpotView.rollupTimeNow();
		long elapsed = JackpotView.maxwinElapsedMs(now);
		long left = JackpotView.maxwinRemainingMs(now);
		float fade = Math.min(1f, Math.min(elapsed / 220f, left / 450f));
		fade = Math.max(0f, fade);
		int a = (int) (fade * 255);

		int tier = WinRollup.tier(rt);
		double since = WinRollup.sinceTier(rt);
		double sinceLand = rt - WinRollup.landAt();
		boolean landed = sinceLand >= 0;
		boolean edging = WinRollup.edging(rt);
		int tierColor = tier >= 0 ? WinRollup.TIER_COLORS[tier] : 0xFFFFD700;
		if (tier == WinRollup.TIER_NAMES.length - 1) {
			tierColor = hsv((float) ((now / 1400.0) % 1.0), 0.55f, 1f);
		}

		// Backdrop: dark, with the tier's colour breathing in and getting hotter.
		gfx.fill(0, 0, w, h, MenuTheme.wheelBackdrop((int) (0x88 * fade)));
		MenuBackdrop.wheelThemeLayer(gfx, w, h, fade * 0.7f);
		if (tier >= 0) {
			double breathe = 0.5 + 0.5 * Math.sin(now / (110.0 - tier * 10.0));
			int tintA = (int) ((10 + 5 * tier + (8 + 4 * tier) * breathe) * fade);
			gfx.fill(0, 0, w, h, (tintA << 24) | (tierColor & 0x00FFFFFF));
		}
		// Light rays behind the 3D item: burst open with a little overshoot,
		// breathe while the counter runs, and bow out by three quarters of
		// the way through (well before the item leaves).
		long showMs = Math.max(1L, elapsed + left);
		float rayIn = (float) easeOutBackD(Math.min(1.0, elapsed / 650.0));
		float rayOut = 1f - Math.max(0f, Math.min(1f, (elapsed - showMs * 0.45f) / (showMs * 0.28f)));
		float breathe = 0.82f + 0.18f * pulse(now, 1700.0);
		float rayAlpha = (tier >= 0 ? 0.14f + 0.05f * tier : 0.09f) * fade * rayOut * breathe
			* Math.min(1f, elapsed / 200f);
		double spin = now / (1700.0 - 170.0 * Math.max(0, tier));
		float rayScale = Math.max(0.05f, rayIn) * (0.96f + 0.06f * pulse(now, 2300.0));
		drawRays(gfx, cx, h * 0.45f, 14 + 2 * Math.max(0, tier), tierColor, rayAlpha, spin, Math.max(w, h),
			rayScale);
		// A smaller, fainter set turning the other way so the light shimmers.
		drawRays(gfx, cx, h * 0.45f, 14, mix(tierColor, 0xFFFFFFFF, 0.35f), rayAlpha * 0.45f, -spin * 1.4,
			Math.max(w, h), rayScale * 0.62f);

		drawCoins(gfx, a);
		if (tier >= 3 && fade > 0.05f) {
			drawStrobeBorder(gfx, w, h, now, tier >= 5, fade);
		}

		// Payoff size: 0 (cheap drop) to 6 (billion-coin drop). Every hit
		// below scales with it, so small wins stay small and big ones explode.
		int total = WinRollup.tiers();

		// Flashes: white blast on the reveal, tier colour on every break, white on the lock.
		float flash = Math.max(0f, 1f - elapsed / 320f) * 0.9f;
		int flashRgb = 0x00FFFFFF;
		if (since < 240.0) {
			float f = (float) (1.0 - since / 240.0) * (0.2f + 0.08f * tier);
			if (f > flash) {
				flash = f;
				flashRgb = tierColor & 0x00FFFFFF;
			}
		}
		if (landed && sinceLand < 380.0) {
			flash = Math.max(flash, (float) (1.0 - sinceLand / 380.0) * (0.3f + 0.08f * total));
			flashRgb = 0x00FFFFFF;
		}
		if (flash > 0.01f) {
			gfx.fill(0, 0, w, h, ((int) (flash * 255) << 24) | flashRgb);
		}

		// Shake: kicked by every break and by the lock, decaying fast.
		float shake = 0f;
		if (since < 380.0) {
			shake = (float) (1.0 - since / 380.0) * (1.5f + 1.4f * tier) * u;
		}
		if (landed && sinceLand < 500.0) {
			shake = Math.max(shake, (float) (1.0 - sinceLand / 500.0) * (2f + 1.3f * total) * u);
		}
		float sx = shake * (float) Math.sin(now * 0.93);
		float sy = shake * (float) Math.cos(now * 1.37);

		// Tier banner: slams in big, settles, letters dance harder each tier.
		if (tier >= 0 && a > 3) {
			String name = WinRollup.TIER_NAMES[tier];
			float slam = (float) easeOutBackD(Math.min(1.0, since / 380.0));
			float bs = (2.6f + 0.28f * tier) * u * (0.35f + 0.65f * slam) + 0.12f * u * pulse(now, 240.0);
			bs = fitScale(font, name, bs, w * 0.92f);
			float hot = (float) Math.max(0.0, 1.0 - since / 300.0);
			int[] faces = new int[name.length()];
			for (int i = 0; i < faces.length; i++) {
				int f = tier == WinRollup.TIER_NAMES.length - 1
					? hsv((float) ((i * 0.08 + now / 900.0) % 1.0), 0.75f, 1f)
					: WinRollup.TIER_COLORS[tier];
				faces[i] = mix(f, 0xFFFFFFFF, hot);
			}
			casinoLine(gfx, font, name, cx + sx, h * 0.14f + sy, bs, faces, a,
				(1.2f + 0.5f * tier) * u, now, -1f);
		}

		// Under 1m coins it's a loss whatever the item: a grey MAX LOSE drops
		// in on the lock (BIG WIN starts at 1m, so the two never overlap).
		if (tier < 0 && landed && a > 3 && JackpotAnimation.isLoss()) {
			String lose = "MAX LOSE";
			float drop = (float) easeOutBackD(Math.min(1.0, sinceLand / 420.0));
			float bs = 2.6f * u * (0.4f + 0.6f * drop);
			bs = fitScale(font, lose, bs, w * 0.92f);
			int[] faces = new int[lose.length()];
			for (int i = 0; i < faces.length; i++) {
				faces[i] = mix(0xFF9A9AA8, 0xFFC85050, 0.35f + 0.25f * (float) Math.sin(now / 260.0 + i * 0.6));
			}
			int la = (int) (a * Math.min(1.0, sinceLand / 150.0));
			casinoLine(gfx, font, lose, cx + sx, h * 0.14f + sy + (1f - drop) * -18f * u, bs, faces, la,
				0.5f * u, now, -1f);
		}

		// The counter. Plain gold digits; it jitters and flickers while it
		// crawls under a line, pops on every break, slams on the lock.
		long value = WinRollup.value(rt);
		String num = String.format(Locale.ROOT, "%,d", value);
		float ns = (3.2f + 0.25f * Math.max(0, tier)) * u;
		if (edging) {
			ns += 0.22f * u * pulse(now, 150.0);
		}
		if (since < 260.0) {
			ns += (0.4f + 0.1f * tier) * u * (float) (1.0 - since / 260.0);
		}
		if (landed && sinceLand < 600.0) {
			ns += (0.5f + 0.15f * total) * u * (float) Math.pow(1.0 - sinceLand / 600.0, 2.0);
		}
		ns = fitScale(font, num, ns, w * 0.9f);
		float jx = edging ? Math.min(1f, total / 3f) * 1.6f * u * (float) Math.sin(now * 0.09) : 0f;
		int gold = 0xFFFFC21A;
		int face = edging ? mix(gold, 0xFFFFFFFF, 0.6f * pulse(now, 120.0)) : gold;
		int[] numFaces = new int[num.length()];
		java.util.Arrays.fill(numFaces, face);
		// After the lock a shine sweeps the digits on a loop.
		float shine = landed ? (float) ((sinceLand % 1100.0) / 700.0) : -1f;
		float numY = h * 0.84f;
		casinoLine(gfx, font, num, cx + sx + jx, numY + sy, ns, numFaces, a, 0f, now, shine);
		float ls = 1.25f * u;
		// The total counts everything in the bundle: say so, or it reads as
		// the price of the drop named above it.
		long dropCoins = JackpotAnimation.plannedDropCoins;
		String coins = dropCoins > 0L ? "COINS IN THE WHOLE BUNDLE" : "COINS";
		ls = fitScale(font, coins, ls, w * 0.9f);
		int[] coinFaces = new int[coins.length()];
		java.util.Arrays.fill(coinFaces, 0xFFFFF4C8);
		casinoLine(gfx, font, coins, cx + sx, numY + sy + 4.6f * ns + 5f * ls, ls, coinFaces, a, 0f, now, -1f);

		// Item name under the 3D pop, in the drop's colour: slams in with the
		// reveal, then rides the same shine as the digits once locked.
		String name = JackpotView.dropName();
		if (dropCoins > 0L) {
			name += " (" + com.nucleus.client.runs.RunProfit.coins(dropCoins, false) + ")";
		}
		double nk = Math.max(0.0, Math.min(1.0, (rt - WinRollup.REVEAL_MS * 0.6) / 300.0));
		if (nk > 0.0) {
			float nameScale = fitScale(font, name, 2.1f * u, w * 0.9f) * (float) (2.2 - 1.2 * easeOutBackD(nk));
			int[] nameFaces = new int[name.length()];
			java.util.Arrays.fill(nameFaces, JackpotView.type().color);
			int nameA = (int) (a * Math.min(1.0, nk * 3.0));
			casinoLine(gfx, font, name, cx + sx, h * 0.725f + sy, nameScale, nameFaces, nameA,
				0.8f * u, now, shine);
		}

		if (JackpotView.type() == DropType.JADE_DYE && landed && a > 3) {
			drawJadeFinale(gfx, font, w, h, cx, now, sinceLand, a, u);
		}
	}

	/**
	 * The Jade Dye's encore after the lock: jade light rays spinning
	 * against the gold ones, a green/gold strobe border, the JADE DYE
	 * banner slamming in with every letter cycling through greens, and a
	 * thump of screen shake on a pulse.
	 */
	static void drawJadeFinale(GuiGraphicsExtractor gfx, Font font, int w, int h, int cx, long now,
		double sinceLand, int a, float u) {
		float in = (float) Math.min(1.0, sinceLand / 400.0);
		float fa = a / 255f * in;
		drawRays(gfx, cx, h * 0.45f, 22, 0xFF2BFF9A, 0.26f * fa, -now / 650.0, Math.max(w, h));
		// Green/gold strobe border.
		int rgb = ((now / 85L) % 2L == 0L) ? 0x0033FF88 : 0x00FFD700;
		int col = ((int) (210 * fa) << 24) | rgb;
		int t = 12;
		gfx.fill(0, 0, w, t, col);
		gfx.fill(0, h - t, w, h, col);
		gfx.fill(0, t, t, h - t, col);
		gfx.fill(w - t, t, w, h - t, col);
		// Pulsing jade glow behind the item.
		if (hasTexture(GLOW_ID)) {
			float gs = Math.min(w, h) * (0.85f + 0.12f * pulse(now, 420.0));
			sprite(gfx, GLOW_ID, cx, h * 0.45f, 0f, gs, gs, 128, 128, false, argb(90f * fa, 0x22FF88));
		}
		// The banner.
		String text = "JADE DYE!";
		float slam = (float) easeOutBackD(Math.min(1.0, sinceLand / 450.0));
		float beat = pulse(now, 300.0);
		float bs = fitScale(font, text, (3.2f + 0.25f * beat) * u * (0.4f + 0.6f * slam), w * 0.9f);
		int[] faces = new int[text.length()];
		for (int i = 0; i < faces.length; i++) {
			faces[i] = hsv((float) (0.30 + 0.12 * Math.sin(now / 160.0 + i * 0.7)), 0.85f, 1f);
		}
		float shake = (float) (Math.max(0.0, 1.0 - (sinceLand % 900.0) / 260.0) * 2.5 * u);
		float jx = shake * (float) Math.sin(now * 0.9);
		float jy = shake * (float) Math.cos(now * 1.3);
		casinoLine(gfx, font, text, cx + jx, h * 0.25f + jy, bs, faces, (int) (a * in), 2.2f * u, now,
			(float) ((sinceLand % 1300.0) / 800.0));
	}

	/** Flashing edge lights for the top tiers (casino strobe). */
	static void drawStrobeBorder(GuiGraphicsExtractor gfx, int w, int h, long now, boolean rainbowMode, float fade) {
		int rgb;
		if (rainbowMode) {
			int[] rainbow = { 0x00FF5555, 0x00FF7F00, 0x00FFFF55, 0x0055FF55, 0x0055FFFF, 0x005555FF, 0x00FF55FF };
			rgb = rainbow[(int) ((now / 90L) % rainbow.length)];
		} else {
			rgb = ((now / 110L) % 2L == 0L) ? 0x00FFFFFF : 0x00FFD700;
		}
		int col = ((int) ((rainbowMode ? 200 : 160) * fade) << 24) | rgb;
		int t = 10;
		gfx.fill(0, 0, w, t, col);
		gfx.fill(0, h - t, w, h, col);
		gfx.fill(0, t, t, h - t, col);
		gfx.fill(w - t, t, w, h - t, col);
	}

	/**
	 * Slot-machine roll-up for the pre-wheel gambles: header, a huge
	 * flickering number that locks with a pop, then the tier name in its
	 * color. Same backdrop language as the intro card.
	 */
	static void drawMiniStage(GuiGraphicsExtractor gfx, Minecraft client, int w, int h, int cx,
		String header, int value, String tierName, int tierColor, float progress, boolean locked) {
		float u = clampUnit(w, h);
		gfx.fill(0, 0, w, h, MenuTheme.wheelBackdrop(0x78));
		MenuBackdrop.wheelThemeLayer(gfx, w, h, 1f);
		float fade = Math.min(1f, Math.min(progress / 0.12f, (1f - progress) / 0.12f));
		int alpha = (int) (Math.max(0f, fade) * 255);
		if (alpha <= 1) {
			return;
		}
		float entry = locked ? Math.min(1f, (progress - 0.55f) / 0.45f) : 0f;
		float pop = 1f + (locked ? (float) (Math.sin(entry * Math.PI) * 0.3f) : 0f);

		var headPose = gfx.pose();
		headPose.pushMatrix();
		headPose.translate(cx, h * 0.34f);
		headPose.scale(1.4f * u, 1.4f * u);
		try {
			gfx.centeredText(client.font, header, 0, 0, withAlpha(0xFFFFFFFF, alpha));
		} finally {
			headPose.popMatrix();
		}

		float numScale = 5.5f * u * (locked ? pop : 1f);
		var numPose = gfx.pose();
		numPose.pushMatrix();
		numPose.translate(cx, h * 0.44f);
		numPose.scale(numScale, numScale);
		try {
			gfx.centeredText(client.font, String.valueOf(value), 0, 0, withAlpha(0xFFFFFFFF, alpha));
		} finally {
			numPose.popMatrix();
		}

		float tierScale = 2.2f * u * (locked ? (0.6f + 0.4f * easeOutBack(entry)) : 0.8f);
		// Hidden until the lock: the prize stays secret while rolling.
		String shownTier = locked ? tierName : "???";
		int shownColor = locked ? tierColor : 0xFF888888;
		var tierPose = gfx.pose();
		tierPose.pushMatrix();
		tierPose.translate(cx, h * 0.44f + 9f * numScale + 12f);
		tierPose.scale(Math.max(0.01f, tierScale), Math.max(0.01f, tierScale));
		try {
			gfx.centeredText(client.font, shownTier, 0, 0, withAlpha(shownColor, alpha));
		} finally {
			tierPose.popMatrix();
		}
	}

	static float easeOutBack(float t) {
		float u = t - 1f;
		return 1f + 2.70158f * u * u * u + 1.70158f * u * u;
	}

	static void drawCoins(GuiGraphicsExtractor gfx, int alpha) {
		for (Coin c : JackpotView.coinSnapshot()) {
			int x1 = (int) c.x;
			int y1 = (int) c.y;
			gfx.fill(x1, y1, x1 + c.size, y1 + c.size, withAlpha(c.color, alpha));
			gfx.fill(x1, y1 + c.size - 1, x1 + c.size, y1 + c.size, withAlpha(0xFF8B5A00, alpha));
		}
	}

	/**
	 * "WHEEL FEATURE!" title card: molten-gold letters with a dark amber
	 * rim slam in one by one (each with a plink, see JackpotAnimation.frame),
	 * a shimmer rolls through the gold, sparkles twinkle on the letters and
	 * glitter drifts up around them, a shine sweeps across once they've all
	 * landed, and the whole card zooms away as it fades.
	 */
	static void drawIntro(GuiGraphicsExtractor gfx, Minecraft client, int w, int h, int cx, long now) {
		Font font = client.font;
		float p = JackpotView.stageProgress(Stage.INTRO);
		double it = JackpotView.introTimeNow();
		float out = p > 0.75f ? Math.min(1f, (p - 0.75f) / 0.25f) : 0f;
		float fade = Math.min(1f, p / 0.08f) * (1f - out);
		int a = (int) (Math.max(0f, fade) * 255);
		float u = clampUnit(w, h);
		// Translucent backdrop, world stays visible.
		float bg = Math.min(1f, p / 0.2f) * (1f - out);
		gfx.fill(0, 0, w, h, MenuTheme.wheelBackdrop((int) (0x90 * bg)));
		MenuBackdrop.wheelThemeLayer(gfx, w, h, bg);
		if (a <= 3) {
			return;
		}
		float cy = h * 0.46f;
		drawRays(gfx, cx, cy, 16, 0xFFFFC21A, 0.08f * fade, now / 1400.0, Math.max(w, h));
		if (hasTexture(GLOW_ID)) {
			float gs = Math.min(w, h) * (0.9f + 0.08f * pulse(now, 300.0));
			sprite(gfx, GLOW_ID, cx, cy, 0f, gs * 1.3f, gs * 0.6f, 128, 128, false,
				argb(32f * fade, 0xFFB627));
		}

		String top = "WHEEL";
		String bottom = "FEATURE!";
		float zoom = 1f + 0.18f * out * out;
		float s1 = fitScale(font, top, 4.6f * u, w * 0.86f) * zoom;
		float s2 = fitScale(font, bottom, 3.4f * u, w * 0.86f) * zoom;
		// Line centres: half a glyph (3.5) plus its shadow off an 8u gap.
		float y1 = cy - 4f * u - 4.2f * s1;
		float y2 = cy + 4f * u + 4.2f * s2;

		// Shine: one bright sweep across all 13 letters after the last lands.
		double shineAt = JackpotAnimation.INTRO_LETTER_AT
			+ JackpotAnimation.INTRO_LETTERS * JackpotAnimation.INTRO_LETTER_STEP + 120.0;
		float sweep = (float) ((it - shineAt) / 320.0);

		int letter = 0;
		float[] scales1 = new float[top.length()];
		int[] faces1 = new int[top.length()];
		int[] alphas1 = new int[top.length()];
		for (int i = 0; i < top.length(); i++) {
			introLetter(i, letter++, it, now, sweep, scales1, faces1, alphas1, a);
		}
		goldLineFx(gfx, font, top, cx, y1, s1, faces1, scales1, alphas1, 2.2f * u, now, 0, a, u);
		float[] scales2 = new float[bottom.length()];
		int[] faces2 = new int[bottom.length()];
		int[] alphas2 = new int[bottom.length()];
		for (int i = 0; i < bottom.length(); i++) {
			introLetter(i, letter++, it, now, sweep, scales2, faces2, alphas2, a);
		}
		goldLineFx(gfx, font, bottom, cx, y2, s2, faces2, scales2, alphas2, 2.2f * u, now, top.length(), a, u);
		drawGlitter(gfx, cx, cy, Math.max(lineWidth(font, top, s1), lineWidth(font, bottom, s2)),
			(y2 - y1) + 10f * s1, now, a, u);

	}

	/** Slam-in scale, candy face and alpha for intro letter {@code n} (0-12). */
	static void introLetter(int i, int n, double it, long now, float sweep,
		float[] scales, int[] faces, int[] alphas, int a) {
		double appear = JackpotAnimation.INTRO_LETTER_AT + n * JackpotAnimation.INTRO_LETTER_STEP;
		double k = Math.max(0.0, Math.min(1.0, (it - appear) / 170.0));
		// Drops in at 2.8x and slams down with an overshoot squash.
		scales[i] = (float) (2.8 - 1.8 * easeOutBackD(k));
		alphas[i] = (int) (a * Math.min(1.0, k * 3.0));
		// Molten gold: a slow shimmer rolls through deep amber to pale gold.
		float shimmer = (float) (0.5 + 0.5 * Math.sin(now / 210.0 - n * 0.55));
		int face = mix(0xFFFFA800, 0xFFFFE680, shimmer * shimmer);
		// Fresh landings flash white-hot, then cool to gold.
		float hot = (float) Math.max(0.0, 1.0 - (it - appear - 60.0) / 260.0);
		face = mix(face, 0xFFFFFBE6, Math.min(1f, hot) * 0.45f);
		float lit = Math.max(0f, 1f - Math.abs(sweep * 1.4f - 0.2f - n / 12f) * 5f);
		faces[i] = mix(face, 0xFFFFFFFF, Math.min(1f, lit * 0.6f));
	}

	/**
	 * Gold intro line: each glyph gets a dark amber rim (four offset
	 * copies) under its face, then twinkling four-point sparkles ride the
	 * letters once they've landed.
	 */
	static void goldLineFx(GuiGraphicsExtractor gfx, Font font, String text, float cx, float cy,
		float scale, int[] faces, float[] scales, int[] alphas, float bob, long now, int letterBase, int a, float u) {
		float x = cx - lineWidth(font, text, scale) / 2f;
		float[] gx = new float[text.length()];
		float[] gy = new float[text.length()];
		for (int i = 0; i < text.length(); i++) {
			String ch = String.valueOf(text.charAt(i));
			int cw = font.width(ch);
			float yOff = bob * (float) Math.sin(now / 140.0 + i * 0.6);
			gx[i] = x + (cw - 1) * scale / 2f;
			gy[i] = cy + yOff;
			if (!ch.isBlank()) {
				float sc = scale * scales[i];
				float o = Math.max(0.6f, sc * 0.55f);
				int rim = 0xFF4A2600;
				plainGlyph(gfx, font, ch, gx[i] - o, gy[i], sc, rim, alphas[i], false);
				plainGlyph(gfx, font, ch, gx[i] + o, gy[i], sc, rim, alphas[i], false);
				plainGlyph(gfx, font, ch, gx[i], gy[i] - o, sc, rim, alphas[i], false);
				plainGlyph(gfx, font, ch, gx[i], gy[i] + o, sc, rim, alphas[i], false);
				plainGlyph(gfx, font, ch, gx[i] + o, gy[i] + o * 1.6f, sc, 0xFF2A1400, alphas[i], false);
				plainGlyph(gfx, font, ch, gx[i], gy[i], sc, faces[i], alphas[i], false);
			}
			x += cw * scale;
		}
		// Sparkles: two per letter, each blinking on its own clock.
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) == ' ' || alphas[i] < 200) {
				continue;
			}
			for (int j = 0; j < 2; j++) {
				int seed = (letterBase + i) * 131 + j * 977;
				long period = 900L + (long) (hash(seed) * 900f);
				long shifted = now + (long) (hash(seed + 1) * period);
				float life = (shifted % period) / (float) period;
				if (life > 0.45f) {
					continue;
				}
				int cs = seed + (int) ((shifted / period) & 0xFFFF) * 7919;
				float px = gx[i] + (hash(cs + 2) - 0.5f) * 6f * scale;
				float py = gy[i] + (hash(cs + 3) - 0.5f) * 7f * scale;
				float pulse = (float) Math.sin(Math.PI * life / 0.45f);
				star(gfx, px, py, (2.0f + 3.5f * hash(cs + 4)) * u * pulse * (scale / 3.4f), (int) (a * pulse));
			}
		}
	}

	/** A four-point twinkle: long cross arms, short diagonals, white-hot core. */
	static void star(GuiGraphicsExtractor gfx, float x, float y, float arm, int alpha) {
		if (arm < 0.6f || alpha <= 4) {
			return;
		}
		int gold = (Math.min(255, alpha) << 24) | 0x00FFE9A0;
		int white = (Math.min(255, alpha) << 24) | 0x00FFFFFF;
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		try {
			int a = Math.max(1, Math.round(arm));
			int t = Math.max(1, Math.round(arm * 0.18f));
			gfx.fill(-a, -t / 2, a + 1, t - t / 2, gold);
			gfx.fill(-t / 2, -a, t - t / 2, a + 1, gold);
			int d = Math.max(1, Math.round(arm * 0.45f));
			pose.rotate((float) (Math.PI / 4));
			gfx.fill(-d, 0, d + 1, 1, gold);
			gfx.fill(0, -d, 1, d + 1, gold);
			pose.rotate((float) (-Math.PI / 4));
			int c = Math.max(1, Math.round(arm * 0.28f));
			gfx.fill(-c, -c, c + 1, c + 1, white);
		} finally {
			pose.popMatrix();
		}
	}

	/** Gold glitter drifting up around the title, twinkling as it goes. */
	static void drawGlitter(GuiGraphicsExtractor gfx, float cx, float cy, float textW, float textH,
		long now, int a, float u) {
		if (a <= 4) {
			return;
		}
		int count = 18;
		for (int i = 0; i < count; i++) {
			long period = 1600L + (long) (hash(i * 31 + 7) * 1600f);
			long shifted = now + (long) (hash(i * 57 + 3) * period);
			float life = (shifted % period) / (float) period;
			int cs = i * 101 + (int) ((shifted / period) & 0xFFFF) * 977;
			float px = cx + (hash(cs) - 0.5f) * (textW * 1.15f + 20f * u);
			float py = cy + (hash(cs + 1) - 0.5f) * (textH + 16f * u) - life * 26f * u;
			float tw = (float) Math.max(0.0, Math.sin(Math.PI * life) * (0.6 + 0.4 * Math.sin(now / 70.0 + i)));
			int al = (int) (a * tw);
			if (hash(cs + 2) > 0.7f) {
				star(gfx, px, py, (1.6f + 2.2f * hash(cs + 3)) * u * tw, al);
			} else {
				int sz = Math.max(1, Math.round(u * (0.8f + hash(cs + 4))));
				int col = ((Math.min(255, al)) << 24) | (hash(cs + 5) > 0.5f ? 0x00FFD45A : 0x00FFF3C4);
				gfx.fill((int) px, (int) py, (int) px + sz, (int) py + sz, col);
			}
		}
	}

	/** Width of a casino line at a scale (plain glyph advance). */
	static float lineWidth(Font font, String text, float scale) {
		return Math.max(0f, (font.width(text) - 1) * scale);
	}

	/** Scale capped so the casino line fits {@code maxW}. */
	static float fitScale(Font font, String text, float scale, float maxW) {
		float lw = lineWidth(font, text, scale);
		return lw > maxW && lw > 0.01f ? scale * maxW / lw : scale;
	}

	/** Casino line with uniform per-letter alpha/scale (banner, counter). */
	static void casinoLine(GuiGraphicsExtractor gfx, Font font, String text, float cx, float cy,
		float scale, int[] faces, int alpha, float bob, long now, float shine) {
		float[] scales = new float[text.length()];
		int[] alphas = new int[text.length()];
		int[] lit = faces.clone();
		for (int i = 0; i < text.length(); i++) {
			scales[i] = 1f;
			alphas[i] = alpha;
			if (shine >= 0f) {
				float l = Math.max(0f, 1f - Math.abs(shine * 1.4f - 0.2f - i / (float) Math.max(1, text.length() - 1)) * 5f);
				lit[i] = mix(faces[i], 0xFFFFFFFF, Math.min(1f, l * 0.8f));
			}
		}
		casinoLineFx(gfx, font, text, cx, cy, scale, lit, scales, alphas, bob, now);
	}

	/**
	 * Lays a line out centred on (cx, cy) at the base scale (so a letter
	 * slamming in never shoves its neighbours), then draws each glyph at
	 * its own scale/alpha, bobbing on a wave.
	 */
	static void casinoLineFx(GuiGraphicsExtractor gfx, Font font, String text, float cx, float cy,
		float scale, int[] faces, float[] scales, int[] alphas, float bob, long now) {
		float x = cx - lineWidth(font, text, scale) / 2f;
		for (int i = 0; i < text.length(); i++) {
			String ch = String.valueOf(text.charAt(i));
			int cw = font.width(ch);
			if (!ch.isBlank()) {
				float yOff = bob * (float) Math.sin(now / 140.0 + i * 0.6);
				plainGlyph(gfx, font, ch, x + (cw - 1) * scale / 2f, cy + yOff, scale * scales[i], faces[i], alphas[i]);
			}
			x += cw * scale;
		}
	}

	/** One glyph centred on (x, y): plain colour with Minecraft's own drop shadow. */
	static void plainGlyph(GuiGraphicsExtractor gfx, Font font, String ch, float x, float y,
		float scale, int face, int alpha) {
		plainGlyph(gfx, font, ch, x, y, scale, face, alpha, true);
	}

	/** One glyph centred on (x, y), with or without the vanilla drop shadow. */
	static void plainGlyph(GuiGraphicsExtractor gfx, Font font, String ch, float x, float y,
		float scale, int face, int alpha, boolean shadow) {
		if (scale <= 0.05f || alpha <= 3) {
			return;
		}
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(scale, scale);
		pose.translate(-(font.width(ch) - 1) / 2f, -3.5f);
		try {
			gfx.text(font, ch, 0, 0, withAlpha(face, alpha), shadow);
		} finally {
			pose.popMatrix();
		}
	}

	/**
	 * Rotating light rays from a point: one soft pre-rendered sunburst
	 * (16 feathered beams) sized to the short side of the screen, so it
	 * reads as a halo around the item and fades out before any edge
	 * instead of hard bars running to the corners.
	 * {@code count} picks how dense the burst looks (a second copy turned
	 * half a beam over doubles it).
	 */
	static void drawRays(GuiGraphicsExtractor gfx, float cx, float cy, int count, int color, float alpha,
		double rotation, float reach) {
		drawRays(gfx, cx, cy, count, color, alpha, rotation, reach, 1f);
	}

	static void drawRays(GuiGraphicsExtractor gfx, float cx, float cy, int count, int color, float alpha,
		double rotation, float reach, float scale) {
		if (alpha <= 0.01f || !hasTexture(RAYS_ID)) {
			return;
		}
		int rgb = color & 0x00FFFFFF;
		float size = Math.min(reach, Math.min(gfx.guiWidth(), gfx.guiHeight()) * 1.5f) * scale;
		float a = Math.min(1f, alpha * 1.6f) * 255f;
		sprite(gfx, RAYS_ID, cx, cy, (float) rotation, size, size, 512, 512, false, argb(a, rgb));
		if (count > 18) {
			sprite(gfx, RAYS_ID, cx, cy, (float) (rotation + Math.PI / 16.0), size * 0.8f, size * 0.8f,
				512, 512, false, argb(a * 0.6f, rgb));
		}
	}
}
