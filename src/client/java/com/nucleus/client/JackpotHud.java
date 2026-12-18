package com.nucleus.client;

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
import com.nucleus.client.JackpotAnimation.Coin;
import com.nucleus.client.JackpotAnimation.DropType;
import com.nucleus.client.JackpotAnimation.Stage;
import static com.nucleus.client.JackpotWheelFx.*;
import static com.nucleus.client.JackpotCelebrationFx.*;

/**
 * Casino "MAX WIN" overlay for rare drops: flashing backdrop, coin rain,
 * big win text, item icon + name. Super intense for Divan's Alloy and
 * Jade Dye, lighter for Quick Claw.
 *
 * <p>Always a plain HUD layer, so movement and mouse stay free. In cinematic
 * mode the Gui mixin hides the whole HUD pass underneath it.
 */
public final class JackpotHud implements HudElement {
	public static final JackpotHud INSTANCE = new JackpotHud();

	static final Identifier WHEEL_ID = NucleusMod.id("textures/jackpot/wheel.png");
	static final Identifier FLAP_ID = NucleusMod.id("textures/jackpot/flapper_flap.png");
	static final Identifier CIRCLE_ID = NucleusMod.id("textures/jackpot/flapper_circle.png");
	/**
	 * Both flapper files are crops of one shared 2620x2328 art canvas
	 * (pivot axis x=1361, flap top y=1134); these are each crop's size and
	 * top-left on that canvas, so canvas coordinates still line them up.
	 */
	static final int FLAP_W = 745, FLAP_H = 1168, FLAP_X = 989, FLAP_Y = 1132;
	static final int CIRCLE_W = 1369, CIRCLE_H = 1346, CIRCLE_X = 677, CIRCLE_Y = 0;
	/** Soft white flame tongues + round glow (128x256 / 128x128), tinted in code. */
	static final Identifier[] FLAME_IDS = {
		NucleusMod.id("textures/jackpot/fire_flame0.png"),
		NucleusMod.id("textures/jackpot/fire_flame1.png"),
		NucleusMod.id("textures/jackpot/fire_flame2.png"),
		NucleusMod.id("textures/jackpot/fire_flame3.png")
	};
	static final Identifier GLOW_ID = NucleusMod.id("textures/jackpot/fire_glow.png");
	static final Identifier RAYS_ID = NucleusMod.id("textures/jackpot/light_rays.png");
	/** 512x512 black radial gradient (clear centre, opaque rim) for the edge sweat. */
	static final Identifier VIGNETTE_ID = NucleusMod.id("textures/jackpot/vignette.png");

	static final Map<Identifier, Boolean> TEXTURE_PRESENT = new HashMap<>();

	private JackpotHud() {
	}

	static boolean hasTexture(Identifier id) {
		Boolean cached = TEXTURE_PRESENT.get(id);
		if (cached != null) {
			return cached;
		}
		boolean present = false;
		try {
			present = Minecraft.getInstance().getResourceManager().getResource(id).isPresent();
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		// Cap the cache so a stray id can never grow it without bound.
		if (TEXTURE_PRESENT.size() > 128) {
			TEXTURE_PRESENT.clear();
		}
		TEXTURE_PRESENT.put(id, present);
		return present;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker) {
		if (!NucleusMod.CONFIG.jackpotEnabled || !JackpotAnimation.isActive()) {
			return;
		}
		// Deliberately NOT Hollows-gated: the jackpot is the one feature
		// that plays anywhere.
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		draw(gfx, client, gfx.guiWidth(), gfx.guiHeight());
	}

	/** Full jackpot show (intro / wheel / win) on any graphics context. */
	public static void draw(GuiGraphicsExtractor gfx, Minecraft client, int w, int h) {
		JackpotAnimation.setScreenSize(w, h);
		// Frame-accurate sounds (letter slams, roll-up ticks and breaks).
		JackpotAnimation.frame(client);

		Stage stage = JackpotAnimation.stage();
		long now = System.currentTimeMillis();
		int cx = w / 2;

		if (stage == Stage.INTRO) {
			drawIntro(gfx, client, w, h, cx, now);
			drawCoins(gfx, 255);
			return;
		}
		if (stage == Stage.POWER) {
			float sp = JackpotAnimation.stageProgress(Stage.POWER);
			drawMiniStage(gfx, client, w, h, cx, "SPIN POWER",
				JackpotAnimation.powerShown(sp, now),
				JackpotAnimation.powerLabel(), JackpotAnimation.powerColor(),
				sp, JackpotAnimation.miniLocked(Stage.POWER));
			drawCoins(gfx, 255);
			return;
		}
		if (stage == Stage.LUCK) {
			float sp = JackpotAnimation.stageProgress(Stage.LUCK);
			drawMiniStage(gfx, client, w, h, cx, "LUCK",
				JackpotAnimation.luckShown(sp, now),
				JackpotAnimation.luckLabel(), JackpotAnimation.luckColor(),
				sp, JackpotAnimation.miniLocked(Stage.LUCK));
			drawCoins(gfx, 255);
			return;
		}
		if (stage == Stage.WHEEL) {
			drawWheelStage(gfx, client, w, h, cx, now);
			return;
		}

		drawMaxWin(gfx, client, w, h, cx, now);
	}

	static float pulse(long now, double periodMs) {
		return (float) (0.5 + 0.5 * Math.sin(now * Math.PI * 2 / periodMs));
	}

	static double easeOutBackD(double x) {
		double c1 = 2.2;
		double c3 = c1 + 1;
		return 1 + c3 * Math.pow(x - 1, 3) + c1 * Math.pow(x - 1, 2);
	}

	static int mix(int c1, int c2, float f) {
		f = Math.max(0f, Math.min(1f, f));
		int a = (int) (((c1 >>> 24) & 255) * (1 - f) + ((c2 >>> 24) & 255) * f);
		int r = (int) (((c1 >> 16) & 255) * (1 - f) + ((c2 >> 16) & 255) * f);
		int g = (int) (((c1 >> 8) & 255) * (1 - f) + ((c2 >> 8) & 255) * f);
		int b = (int) ((c1 & 255) * (1 - f) + (c2 & 255) * f);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	static int hsv(float hue, float sat, float val) {
		return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, sat, val) & 0x00FFFFFF);
	}

	/** Unit scale so the show looks the same on every GUI scale. */
	static float clampUnit(int w, int h) {
		float u = Math.min(w, h) / 400f;
		return Math.min(1.8f, Math.max(0.75f, u));
	}

	static void scaledText(GuiGraphicsExtractor gfx, Font font, String text, int cx, int y, float scale, int color) {
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate(cx, y);
		pose.scale(scale, scale);
		pose.translate(-cx, -y);
		try {
			gfx.centeredText(font, text, cx, y, color);
		} finally {
			pose.popMatrix();
		}
	}

	static int withAlpha(int argb, int alpha) {
		return (alpha << 24) | (argb & 0x00FFFFFF);
	}

}
