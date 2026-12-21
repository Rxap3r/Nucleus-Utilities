package com.nucleus.client.jackpot;

import com.nucleus.NucleusLog;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import com.nucleus.NucleusMod;
import com.nucleus.client.jackpot.JackpotAnimation.Coin;
import com.nucleus.client.jackpot.JackpotAnimation.DropType;
import com.nucleus.client.jackpot.JackpotAnimation.Stage;
import static com.nucleus.client.jackpot.JackpotHud.*;
import static com.nucleus.client.jackpot.JackpotCelebrationFx.*;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTheme;

/**
 * Gambling wheel stage drawing: the wheel texture and flapper, fire, embers,
 * luck sparkles, edge and leader vignettes, plus the sprite helpers they share.
 */
public final class JackpotWheelFx {
	private JackpotWheelFx() {
	}

	static void drawWheelStage(GuiGraphicsExtractor gfx, Minecraft client, int w, int h, int cx, long now) {
		// Super-huge: flapper pinned near the top edge (mount top half
		// off-screen), wheel center at the bottom edge, tip plunging deep
		// into the face for unmistakable contact.
		int pivotY = Math.max(12, (int) (h * 0.02));
		int r = FlapperPhysics.wheelRadius(w, h);
		int cy = h + (int) (h * 0.01);
		// One rotation per frame: the wheel, the flapper contact and the
		// leader name all read this same value.
		double theta = JackpotWheel.wheelAngle();

		// Entrance: quick fade + rise so the rig doesn't pop in.
		float wp = JackpotView.stageProgress(Stage.WHEEL);
		float enter = Math.min(1f, wp / 0.08f);
		float e = 1f - (1f - enter) * (1f - enter);
		int fa = (int) (e * 255);
		// Camera push rides the spin itself: it starts while the wheel is
		// still flying and is all the way in by the time it stops (or parks
		// on the peg for an edge run), so slower spins stretch it naturally.
		float mp = (float) JackpotWheel.motionProgress();
		float edge = Math.min(1f, Math.max(0f, (mp - 0.3f) / 0.62f));
		edge = edge * edge * (3f - 2f * edge);

		// Coins rush past fastest (nearest layer), then the rig pushes
		// toward the flapper with a downward travel — camera dolly with
		// parallax, not a flat scale-up.
		var coinPose = gfx.pose();
		coinPose.pushMatrix();
		coinPose.translate(0f, 110f * edge);
		try {
			drawCoins(gfx, fa);
		} finally {
			coinPose.popMatrix();
		}
		gfx.nextStratum();

		// Translucent backdrop, world stays visible.
		gfx.fill(0, 0, w, h, MenuTheme.wheelBackdrop((int) (0x78 * e)));
		MenuBackdrop.wheelThemeLayer(gfx, w, h, e);
		// Leader-tinted edge glow: barely visible at full speed, ramps in as
		// the wheel slows. Slow ramp only, no flashing.
		drawLeaderVignette(gfx, w, h);

		// Wheel + pointer, drawn straight (no camera tricks).
		// Entrance rise first, then the camera push toward the flapper:
		// scale about the pivot plus downward travel so the mount stays
		// framed while the wheel drops past it.
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate(cx, cy);
		pose.scale(0.9f + 0.1f * e, 0.9f + 0.1f * e);
		pose.translate(-cx, -(cy - 40f * (1f - e)));
		float ez = 1f + (NucleusMod.CONFIG.jackpotZoomPct / 100f) * edge;
		// Edge runs: the rig thumps toward you on every heartbeat, and
		// harder while the flap teeters on the tip.
		float stress = JackpotView.edgeStress(now);
		float beat = JackpotView.edgePulse(now);
		float close = JackpotWheel.edgeCloseness(now);
		boolean teeter = JackpotWheel.edgeTeetering(now);
		double decAge = JackpotWheel.edgeDecisionAge(now);
		float thump = 1f + (0.014f + 0.016f * close) * beat * stress;
		float lu0 = clampUnit(w, h);
		float shake = teeter ? (0.25f + 0.9f * close * close) * lu0 : 0f;
		if (decAge >= 0 && decAge < 520.0) {
			// The call lands: a hard kick for the snap, a heavy rock for the stay.
			float k = (float) (1.0 - decAge / 520.0);
			shake = Math.max(shake, (JackpotWheel.edgeFlip() ? 5.5f : 3.0f) * lu0 * k * k);
		}
		float shx = shake * (float) Math.sin(now * 0.71);
		float shy = shake * (float) Math.cos(now * 1.13);
		pose.translate(cx, pivotY);
		pose.scale(ez * thump, ez * thump);
		pose.translate(-cx, -pivotY);
		pose.translate(shx, 12f * edge + shy);
		try {
			drawWheelStageInner(gfx, client, w, h, cx, cy, r, theta, now, fa);
		} finally {
			pose.popMatrix();
		}

		// Tunnel vision onto the flapper tip: black closes in as the crawl
		// goes on, breathing with the heartbeat, tightest at the very tip.
		drawEdgeVignette(gfx, w, h, cx, pivotY + 0.17f * h * ez, Math.min(1f, stress * (1f + 0.12f * close)), beat);
		if (decAge >= 0 && decAge < 420.0 && JackpotWheel.edgeFlip()) {
			// The snap: a white-hot flash.
			float f = (float) (1.0 - decAge / 420.0);
			gfx.fill(0, 0, w, h, ((int) (f * f * 150f) << 24) | 0x00FFFFFF);
		}

		// Current leader pinned near the bottom edge in untransformed
		// space: no camera move can ever push it off-screen. Zoom still
		// affects it (grows with the push) but only in size, never in
		// position, so immersion holds. Shrink-to-fit + vertical clamp
		// guarantee it stays fully on-screen at any zoom/window.
		float lu2 = clampUnit(w, h);
		float lz = 2.0f * lu2 * (0.5f + 0.5f * ez);
		DropType leaderT = JackpotView.leaderType(theta);
		String leaderName = leaderT.displayName;
		if (teeter) {
			// Pumping with the heart while it teeters.
			lz *= 1f + 0.10f * beat + 0.05f * close;
		}
		if (decAge >= 0 && decAge < 600.0) {
			float k = (float) (1.0 - decAge / 600.0);
			lz *= 1f + 0.55f * k * k;
		}
		float leaderW = client.font.width(leaderName) * lz;
		if (leaderW > w * 0.92f && leaderW > 0.01f) {
			lz *= (w * 0.92f) / leaderW;
		}
		float leaderH = 9f * lz;
		int leaderY = h - 58;
		// Keep the whole line on-screen: never below the bottom edge,
		// never above the top.
		leaderY = Math.min(leaderY, Math.max(4, (int) (h - leaderH - 6)));
		leaderY = Math.max(4, leaderY);
		int leaderCol = leaderT.color;
		if (teeter) {
			leaderCol = mix(leaderCol, 0xFFFFFFFF, 0.55f * beat);
		}
		int lx = cx;
		if (teeter) {
			lx += (int) Math.round(Math.sin(now * 0.9) * (0.5 + 1.5 * close) * lu2);
		}
		scaledText(gfx, client.font, leaderName,
			lx, leaderY, lz, withAlpha(leaderCol, fa));
	}

	static void drawWheelStageInner(GuiGraphicsExtractor gfx, Minecraft client,
		int w, int h, int cx, int cy, int r, double theta, long now, int fa) {
		int tint = (fa << 24) | 0x00FFFFFF;
		// Rim fire sits behind the wheel so the flames lick out from under
		// the rim; the face itself glows hot with the same heat.
		float heat = (float) JackpotWheel.wheelHeat();
		WheelSkin.Fire fire = WheelSkin.fire();
		drawWheelFire(gfx, cx, cy, r, heat, now, fa, false, fire);
		int wheelTint = tint;
		if (heat > 0.04f) {
			wheelTint = WheelSkin.heatTint(fire, heat, fa);
		}
		// Solid pre-rendered wheel: a single rotated blit (fast + perfectly round).
		// Motion blur: smear the face along the arc it covers in ~1/30s,
		// gated by high RPM so it only shows while the wheel rips.
		float blurDeg = (float) (Math.min(26.0, JackpotWheel.wheelDegPerSec() * 0.032)
			* JackpotWheel.wheelBlur());
		drawWheelTexture(gfx, cx, cy, theta, r, wheelTint, blurDeg);
		// A few flames lick over the front of the rim too.
		drawWheelFire(gfx, cx, cy, r, heat, now, fa, true, fire);
		drawLuckSparkles(gfx, cx, cy, r, theta, JackpotWheel.luckSparkle(), now, fa);
		drawWheelEmbers(gfx, cx, cy, r, heat, now, fa, fire);

		// Two-part pointer: the flap swings on the spring, the mount plate
		// stays put with its dome covering the flap's top joint. Both art
		// files share one canvas (pivot axis x=1361, flap top y=1134), so
		// the same base transform aligns them; only the flap rotates.
		int pivotX = cx;
		int pivotY = Math.max(12, (int) (h * 0.02));
		// Contact physics runs in this exact layout's pixels.
		FlapperPhysics.layout(w, h);
		float phi = (float) JackpotGeometry.flapperAngle(theta);
		if (JackpotWheel.edgeTeetering(now)) {
			// Straining on the tip: a fine shiver in the flap.
			float c = JackpotWheel.edgeCloseness(now);
			phi += (float) (0.004 * (0.3 + c) * Math.sin(now * 0.12));
		}
		float fkBase = (float) ((0.16 * h) / FlapperPhysics.FLAP_ART_LEN);
		float fkFlap = fkBase * (float) FlapperPhysics.FLAP_SCALE;
		// Mount grows 1.35x while its bottom point stays pinned: the dome
		// rises (covering the joint through bigger swings) without the
		// plate dropping a pixel lower.
		float mountGrow = 1.7f;
		float fkMount = fkBase * 1.2f * mountGrow;
		float circleA = 1272f - 512f / mountGrow;
		if (hasTexture(FLAP_ID)) {
			var pose = gfx.pose();
			pose.pushMatrix();
			pose.translate(pivotX, pivotY);
			pose.rotate(phi);
			pose.scale(fkFlap, fkFlap);
			pose.translate(FLAP_X - 1361f, FLAP_Y - 1134f);
			try {
				gfx.blit(RenderPipelines.GUI_TEXTURED, FLAP_ID, 0, 0, 0.0f, 0.0f,
					FLAP_W, FLAP_H, FLAP_W, FLAP_H, FLAP_W, FLAP_H, tint);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			} finally {
				pose.popMatrix();
			}
		}
		DropType leader = JackpotView.leaderType(theta);
		float lu = clampUnit(w, h);
		if (hasTexture(CIRCLE_ID)) {
			// Static mount: same pivot, dome dropped over the joint.
			// The leader glow orb draws first so the dome sits in the
			// middle of it, halo spilling around the plate.
			int glowRgb = leader.color & 0x00FFFFFF;
			int domeCy = (int) (pivotY + (663f - circleA) * fkMount);
			disc(gfx, pivotX, domeCy, (int) (52 * lu), ((fa * 40 / 255) << 24) | glowRgb);
			disc(gfx, pivotX, domeCy, (int) (34 * lu), ((fa * 90 / 255) << 24) | glowRgb);
			disc(gfx, pivotX, domeCy, (int) (18 * lu), ((fa * 110 / 255) << 24) | 0x00FFFFFF);
			var pose = gfx.pose();
			pose.pushMatrix();
			pose.translate(pivotX, pivotY);
			pose.scale(fkMount, fkMount);
			pose.translate(CIRCLE_X - 1361f, CIRCLE_Y - circleA);
			try {
				gfx.blit(RenderPipelines.GUI_TEXTURED, CIRCLE_ID, 0, 0, 0.0f, 0.0f,
					CIRCLE_W, CIRCLE_H, CIRCLE_W, CIRCLE_H, CIRCLE_W, CIRCLE_H, tint);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			} finally {
				pose.popMatrix();
			}
		}

		// (Leader name draws after the camera block, in fixed space.)
	}

	/** Cheap stable 0..1 hash, so the effects need no particle state. */
	static float hash(int n) {
		n = (n ^ 61) ^ (n >>> 16);
		n *= 9;
		n ^= n >>> 4;
		n *= 0x27d4eb2d;
		n ^= n >>> 15;
		return (n & 0xFFFF) / 65535f;
	}

	/**
	 * One tinted sprite, rotated about its anchor: the bottom-center for
	 * flames (so they grow out of the rim), the middle for glows.
	 */
	static void sprite(GuiGraphicsExtractor gfx, Identifier id, float x, float y, float rot,
		float w, float h, int texW, int texH, boolean baseAnchor, int argb) {
		if ((argb >>> 24) <= 2 || w < 0.5f || h < 0.5f) {
			return;
		}
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		if (rot != 0f) {
			pose.rotate(rot);
		}
		pose.scale(w / texW, h / texH);
		pose.translate(-texW / 2f, baseAnchor ? -texH * 0.97f : -texH / 2f);
		try {
			gfx.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0.0f, 0.0f,
				texW, texH, texW, texH, texW, texH, argb);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		} finally {
			pose.popMatrix();
		}
	}

	static int argb(float alpha, int rgb) {
		int a = Math.max(0, Math.min(255, (int) alpha));
		return (a << 24) | rgb;
	}

	/** Half-angle of the rim that can ever be on screen (wheel center sits at the bottom edge). */
	static final double FIRE_SPAN = Math.toRadians(92.0);

	/**
	 * Flames around the rim, built from soft flame sprites: every lick is
	 * born at the rim, stretches outward, peels off and fades, layered deep
	 * red, orange, yellow and a white-hot core. More heat = more licks,
	 * taller, brighter. They lean back against the spin (the wheel turns
	 * clockwise). The back pass also lays an orange glow behind the rim;
	 * the front pass is a thinner set that overlaps the rim itself.
	 */
	static void drawWheelFire(GuiGraphicsExtractor gfx, int cx, int cy, int r,
		float heat, long now, int fa, boolean front, WheelSkin.Fire fire) {
		int[][] sets = fire.flames();
		if (heat <= 0.04f || fa <= 4 || !hasTexture(FLAME_IDS[0]) || !hasTexture(GLOW_ID)) {
			return;
		}
		float af = fa / 255f;
		if (!front) {
			int halos = 30;
			float hs = r * (0.24f + 0.24f * heat);
			for (int i = 0; i < halos; i++) {
				double ang = -FIRE_SPAN + 2.0 * FIRE_SPAN * (i + 0.5) / halos;
				float flick = 0.75f + 0.25f * (float) Math.sin(now / 130.0 + i * 1.7);
				int[] c = sets[i % sets.length];
				sprite(gfx, GLOW_ID, cx + (float) (r * 0.99 * Math.sin(ang)),
					cy - (float) (r * 0.99 * Math.cos(ang)), 0f, hs, hs, 128, 128, false,
					argb(af * heat * 150f * flick, c[4]));
				sprite(gfx, GLOW_ID, cx + (float) (r * 0.975 * Math.sin(ang)),
					cy - (float) (r * 0.975 * Math.cos(ang)), 0f, hs * 0.55f, hs * 0.55f, 128, 128, false,
					argb(af * heat * 170f * flick, c[5]));
			}
		}
		int licks = front ? (int) (14 + 30 * heat) : (int) (40 + 90 * heat);
		float maxLen = r * (0.08f + 0.26f * heat) * (front ? 0.55f : 1f);
		float lean = 0.18f + 0.22f * heat;
		int salt = front ? 5003 : 0;
		double baseRad = r * (front ? 0.925 : 0.955);
		for (int i = 0; i < licks; i++) {
			long period = 520L + (long) (hash(i * 17 + salt + 5) * 620f);
			long shifted = now + (long) (hash(i * 53 + salt + 9) * period);
			float t = (shifted % period) / (float) period;
			int cs = i * 101 + salt + (int) ((shifted / period) & 0xFFFFF) * 977;
			// Each lick stays inside its own stretch of rim: even coverage.
			double ang = -FIRE_SPAN + 2.0 * FIRE_SPAN * (i + hash(cs)) / licks;
			float grow = t * (2f - t);
			// Mostly mid-height licks with the odd tall one, so the edge is ragged.
			float tall = hash(cs + 5) > 0.88f ? 1.45f : 1f;
			float len = maxLen * tall * (0.35f + 0.65f * hash(cs + 1)) * (0.35f + 0.65f * grow);
			float wid = len * 0.75f * (0.8f + 0.4f * hash(cs + 2));
			float env = Math.min(1f, t / 0.15f) * (t > 0.45f ? Math.max(0f, (1f - t) / 0.55f) : 1f);
			double rad = baseRad + len * 0.30 * t * t;
			float x = cx + (float) (rad * Math.sin(ang));
			float y = cy - (float) (rad * Math.cos(ang));
			float rot = (float) (ang - lean * (0.6f + 0.8f * hash(cs + 3)));
			Identifier id = FLAME_IDS[Math.min(FLAME_IDS.length - 1, (int) (hash(cs + 4) * FLAME_IDS.length))];
			float a = af * env * (0.55f + 0.45f * heat);
			int[] c = sets[i % sets.length];
			sprite(gfx, id, x, y, rot, wid * 1.25f, len, 128, 256, true, argb(a * 150f, c[0]));
			sprite(gfx, id, x, y, rot, wid * 0.9f, len * 0.82f, 128, 256, true, argb(a * 200f, c[1]));
			sprite(gfx, id, x, y, rot, wid * 0.55f, len * 0.55f, 128, 256, true, argb(a * 230f, c[2]));
			if (!front) {
				sprite(gfx, id, x, y, rot, wid * 0.3f, len * 0.3f, 128, 256, true, argb(a * 220f, c[3]));
			}
		}
	}

	/** Glowing sparks thrown off the burning rim, drawn over the wheel. */
	static void drawWheelEmbers(GuiGraphicsExtractor gfx, int cx, int cy, int r,
		float heat, long now, int fa, WheelSkin.Fire fire) {
		int[][] sets = fire.flames();
		if (heat <= 0.04f || fa <= 4 || !hasTexture(GLOW_ID)) {
			return;
		}
		int embers = (int) (60 * heat);
		for (int i = 0; i < embers; i++) {
			long period = 800L + (long) (hash(i * 17 + 5) * 700f);
			long shifted = now + (long) (hash(i * 53 + 9) * period);
			float t = (shifted % period) / (float) period;
			int cs = i * 101 + (int) ((shifted / period) & 0xFFFFF) * 977;
			float ease = t * (2f - t);
			double ang = -FIRE_SPAN + 2.0 * FIRE_SPAN * hash(cs)
				- (0.25 + 0.35 * hash(cs + 1)) * ease;
			double rad = r * (0.97 + (0.08 + 0.35 * hash(cs + 2)) * ease);
			float size = r * (0.012f + 0.02f * hash(cs + 3));
			float x = cx + (float) (rad * Math.sin(ang));
			float y = cy - (float) (rad * Math.cos(ang));
			float alpha = fa * (1f - t);
			int[] c = sets[i % sets.length];
			sprite(gfx, GLOW_ID, x, y, 0f, size * 2.8f, size * 2.8f, 128, 128, false, argb(alpha * 0.5f, c[6]));
			sprite(gfx, GLOW_ID, x, y, 0f, size, size, 128, 128, false, argb(alpha, c[7]));
		}
	}

	/**
	 * Twinkling stars over the Alloy, Quick Claw and Jade Dye slices. They
	 * ride the wheel (slice angle + rotation) and sit on the band where the
	 * item art is. More luck = more stars, bigger, brighter, faster.
	 */
	static void drawLuckSparkles(GuiGraphicsExtractor gfx, int cx, int cy, int r,
		double theta, float sparkle, long now, int fa) {
		if (sparkle <= 0f || fa <= 4) {
			return;
		}
		int si = 0;
		for (JackpotAnimation.Slice s : JackpotGeometry.slices()) {
			si++;
			DropType t = s.type();
			if (t != DropType.DIVANS_ALLOY && t != DropType.QUICK_CLAW && t != DropType.JADE_DYE) {
				continue;
			}
			double width = s.end() - s.start();
			int count = Math.max(2, (int) Math.round((3 + 9 * sparkle) * width / 20.0));
			for (int j = 0; j < count; j++) {
				int seed = si * 1009 + j * 197;
				long period = (long) ((650f + hash(seed) * 900f) * (1.3f - 0.5f * sparkle));
				long shifted = now + (long) (hash(seed + 1) * period);
				float life = (shifted % period) / (float) period;
				int cs = seed + (int) ((shifted / period) & 0xFFFFF) * 7919;
				double ang = Math.toRadians(s.start() + width * (0.12 + 0.76 * hash(cs + 2)) + theta);
				double cos = Math.cos(ang);
				if (cos < -0.05) {
					// Below the wheel center: off the bottom of the screen.
					continue;
				}
				double rho = r * (0.56 + 0.32 * hash(cs + 3));
				int x = cx + (int) (rho * Math.sin(ang));
				int y = cy - (int) (rho * cos);
				float pulse = (float) Math.sin(Math.PI * life);
				int arm = (int) (r * (0.012f + 0.022f * sparkle) * pulse * (0.6f + 0.8f * hash(cs + 4)));
				int alpha = (int) (fa * pulse * (0.55f + 0.45f * sparkle));
				if (arm < 1 || alpha <= 3) {
					continue;
				}
				int gold = (alpha << 24) | 0x00FFE9A0;
				int white = (alpha << 24) | 0x00FFFFFF;
				gfx.fill(x - arm, y, x + arm + 1, y + 1, gold);
				gfx.fill(x, y - arm, x + 1, y + arm + 1, gold);
				int core = Math.max(1, arm / 3);
				gfx.fill(x - core, y - core, x + core + 1, y + core + 1, white);
			}
		}
	}

	/** Solid filled disc (scan rows), for the leader glow orb. */
	static void disc(GuiGraphicsExtractor gfx, int cx, int cy, int rad, int color) {
		if (rad <= 0) {
			return;
		}
		for (int dy = -rad; dy <= rad; dy++) {
			int hw = (int) Math.sqrt(Math.max(0, rad * rad - dy * dy));
			gfx.fill(cx - hw, cy + dy, cx + hw + 1, cy + dy + 1, color);
		}
	}

	/**
	 * Black radial vignette centred on (fx, fy). Its clear hole shrinks
	 * from well off-screen to a tight ring around the tip as stress climbs,
	 * and pumps a little tighter on each heartbeat; past the texture's edge
	 * everything is solid black at the same alpha.
	 */
	static void drawEdgeVignette(GuiGraphicsExtractor gfx, int w, int h, float fx, float fy,
		float stress, float beat) {
		if (stress <= 0.01f || !hasTexture(VIGNETTE_ID)) {
			return;
		}
		float k = (1.9f - 1.25f * stress) * (1f - 0.07f * beat * stress);
		float alpha = Math.min(1f, stress * 1.15f) * (0.9f + 0.1f * beat);
		int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
		float hw = w * k;
		float hh = h * k;
		float x0 = fx - hw;
		float y0 = fy - hh;
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate(x0, y0);
		pose.scale(hw * 2f / 512f, hh * 2f / 512f);
		try {
			gfx.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE_ID, 0, 0, 0.0f, 0.0f,
				512, 512, 512, 512, 512, 512, (a << 24) | 0x00FFFFFF);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		} finally {
			pose.popMatrix();
		}
		// Solid black beyond the texture. Rounded edges meet the quad's
		// own rasterized edge exactly: no seam, no double-dark line.
		int black = a << 24;
		int ix0 = Math.round(x0);
		int iy0 = Math.round(y0);
		int ix1 = Math.round(fx + hw);
		int iy1 = Math.round(fy + hh);
		if (iy0 > 0) {
			gfx.fill(0, 0, w, Math.min(h, iy0), black);
		}
		if (iy1 < h) {
			gfx.fill(0, Math.max(0, iy1), w, h, black);
		}
		int top = Math.max(0, iy0);
		int bot = Math.min(h, iy1);
		if (bot > top) {
			if (ix0 > 0) {
				gfx.fill(0, top, Math.min(w, ix0), bot, black);
			}
			if (ix1 < w) {
				gfx.fill(Math.max(0, ix1), top, w, bot, black);
			}
		}
	}

	static void drawLeaderVignette(GuiGraphicsExtractor gfx, int w, int h) {		float p = JackpotView.stageProgress(Stage.WHEEL);
		int base = 6 + (int) (30 * p * p);
		int rgb = JackpotView.segmentColor(JackpotView.leaderType()) & 0x00FFFFFF;
		// Thin steps so it reads as a smooth gradient, not bands/rectangles.
		int depth = Math.min(w, h) * 3 / 10;
		int steps = 40;
		for (int k = 0; k < steps; k++) {
			double f = 1.0 - (double) k / steps;
			int a = Math.min(255, (int) (base * f * f));
			if (a <= 0) {
				continue;
			}
			int col = (a << 24) | rgb;
			int o = k * depth / steps;
			int t = depth / steps + 1;
			if (o + t > h / 2 || o + t > w / 2) {
				continue;
			}
			gfx.fill(0, o, w, o + t, col);
			gfx.fill(0, h - o - t, w, h - o, col);
			gfx.fill(0, o + t, t, h - o - t, col);
			gfx.fill(w - t, o + t, w, h - o - t, col);
		}
	}

	/**
	 * Pre-rendered wheel (2008px bake scaled down): one rotated blit sized
	 * to the screen. With blurDeg above zero the face is drawn several
	 * times fanned across that arc and averaged (copy k at alpha 1/(k+1)),
	 * which reads as motion blur; the round rim lines up in every copy so
	 * it stays crisp.
	 */
	static void drawWheelTexture(GuiGraphicsExtractor gfx, int cx, int cy, double theta, int r,
		int tint, float blurDeg) {
		if (!hasTexture(WHEEL_ID)) {
			// Fallback: plain gold disc so the sequence still functions.
			for (int dy = -r; dy <= r; dy++) {
				int hw = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
				gfx.fill(cx - hw, cy + dy, cx + hw + 1, cy + dy + 1, 0xFFFFD700);
			}
			return;
		}
		// The wheel theme's recolour once it's ready, else the gold original.
		net.minecraft.resources.Identifier skin = WheelSkin.texture();
		float k = (r * 2f) / 2008f;
		int samples = blurDeg < 0.4f ? 1 : Math.min(28, 2 + (int) (blurDeg / 0.9f));
		int baseAlpha = tint >>> 24;
		int rgb = tint & 0x00FFFFFF;
		for (int i = 0; i < samples; i++) {
			float off = samples == 1 ? 0f : blurDeg * (i / (float) (samples - 1) - 0.5f);
			int alpha = Math.max(1, baseAlpha / (i + 1));
			var pose = gfx.pose();
			pose.pushMatrix();
			pose.translate(cx, cy);
			pose.rotate((float) Math.toRadians(theta + off));
			pose.scale(k, k);
			pose.translate(-1004f, -1004f);
			try {
				gfx.blit(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 0.0f, 0.0f, 2008, 2008, 2008, 2008, 2008, 2008,
					(alpha << 24) | rgb);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			} finally {
				pose.popMatrix();
			}
		}
	}
}
