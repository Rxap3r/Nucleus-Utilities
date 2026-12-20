package com.nucleus.client.ui;

import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import static com.nucleus.client.ui.MenuTitle.*;
import static com.nucleus.client.ui.MenuBackdrop.*;

/**
 * The mod's look, ported from the SuperPractice hub: animated deep-space
 * backdrop with aurora bands and drifting sparkles, glass panels with
 * accent corners, a shimmering gold title, glossy buttons whose accent bar
 * grows on hover, pill toggles and glass text fields.
 *
 * <p>Widgets are drop-in: {@link NButton#create} mirrors
 * {@code Button.builder}, {@link NToggle#builder} mirrors
 * {@code Checkbox.builder}, {@link NEditBox} is an {@code EditBox}.
 */
public final class UiKit {
	private UiKit() {
	}

	/** Default accent (SuperPractice gold). */
	public static final int GOLD = 0xFFB040;
	public static final int TEXT = 0xFFE8E8F0;
	public static final int TEXT_DIM = 0xFF9FA3B8;

	// ------------------------------------------------------------ colors

	/** Lerp between two ARGB colors. */
	public static int mix(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
		int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
			| ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
	}

	/** Darkens an RGB color (alpha dropped). */
	public static int darken(int rgb, float f) {
		int r = (int) (((rgb >> 16) & 255) * f), g = (int) (((rgb >> 8) & 255) * f), b = (int) ((rgb & 255) * f);
		return (r << 16) | (g << 8) | b;
	}

	public static int lighten(int rgb, float f) {
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		r += (int) ((255 - r) * f);
		g += (int) ((255 - g) * f);
		b += (int) ((255 - b) * f);
		return (r << 16) | (g << 8) | b;
	}

	/** Full-value HSV color as RGB. */
	public static int hsv(float h, float s) {
		return java.awt.Color.HSBtoRGB(((h % 1f) + 1f) % 1f, s, 1f) & 0xFFFFFF;
	}

	/** Glass panel with accent top line and corner accents. */
	public static void panel(GuiGraphicsExtractor gfx, int x1, int y1, int x2, int y2, int accent) {
		MenuTheme.Theme th = MenuTheme.current();
		gfx.fillGradient(x1, y1, x2, y2, 0xC0000000 | th.panelTop(), 0xC0000000 | th.panelBottom());
		gfx.fill(x1, y1, x2, y1 + 1, 0x60000000 | accent);
		if (th.particles() == MenuTheme.Particles.PRISM) {
			// Crystal Nucleus: the bottom edge runs through all five crystals.
			int[] cc = MenuTheme.CRYSTALS;
			double tt = t();
			int span = Math.max(1, x2 - x1);
			for (int px = x1; px < x2; px += 3) {
				double f = (((px - x1) / (double) span * 1.5 - tt * 0.15) % 1.0 + 1.0) % 1.0 * cc.length;
				int k = (int) f;
				int col = mix(0xFF000000 | cc[k % cc.length], 0xFF000000 | cc[(k + 1) % cc.length], (float) (f - k));
				gfx.fill(px, y2 - 1, Math.min(x2, px + 3), y2, 0xA0000000 | (col & 0xFFFFFF));
			}
		} else {
			gfx.fill(x1, y2 - 1, x2, y2, 0x30FFFFFF);
		}
		gfx.fill(x1, y1, x1 + 1, y2, 0x30FFFFFF);
		gfx.fill(x2 - 1, y1, x2, y2, 0x30FFFFFF);
		int c = 0xFF000000 | accent;
		gfx.fill(x1, y1, x1 + 8, y1 + 2, c);
		gfx.fill(x1, y1, x1 + 2, y1 + 8, c);
		gfx.fill(x2 - 8, y2 - 2, x2, y2, c);
		gfx.fill(x2 - 2, y2 - 8, x2, y2, c);
	}

	/** Section header: accent label with fading rules either side. */
	public static void header(GuiGraphicsExtractor gfx, Font font, String text, int cx, int y, int halfWidth, int accent) {
		int tw = font.width(text);
		int lx2 = cx - tw / 2 - 6;
		int rx1 = cx + tw / 2 + 6;
		int left = cx - halfWidth;
		int right = cx + halfWidth;
		if (lx2 > left) {
			hLineFade(gfx, left, lx2, y + 4, accent, true);
		}
		if (rx1 < right) {
			hLineFade(gfx, rx1, right, y + 4, accent, false);
		}
		gfx.text(font, text, cx - tw / 2, y, 0xFF000000 | lighten(accent, 0.35f), true);
	}

	/** Horizontal 1px rule fading out towards one end (drawn in 8 steps). */
	static void hLineFade(GuiGraphicsExtractor gfx, int x1, int x2, int y, int rgb, boolean fadeLeft) {
		int steps = 8;
		int w = x2 - x1;
		for (int i = 0; i < steps; i++) {
			int a = (int) (0xB0 * ((fadeLeft ? i + 1 : steps - i) / (float) steps));
			int sx = x1 + w * i / steps;
			int ex = x1 + w * (i + 1) / steps;
			gfx.fill(sx, y, ex, y + 1, (a << 24) | rgb);
		}
	}

	// ------------------------------------------------------------ widgets

	/**
	 * Glossy button: glassy gradient, border that lights up in the accent on
	 * hover, an accent bar growing from the middle, optional item icon.
	 */
	public static class NButton extends Button {
		protected float hover;
		private long lastNanos = System.nanoTime();
		public int accent = GOLD;
		public ItemStack icon = ItemStack.EMPTY;
		public boolean selected;

		protected NButton(int x, int y, int w, int h, Component message, OnPress onPress) {
			super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
		}

		public static Builder create(Component message, OnPress onPress) {
			return new Builder(message, onPress);
		}

		public NButton accent(int rgb) {
			this.accent = rgb & 0xFFFFFF;
			return this;
		}

		public NButton icon(ItemStack stack) {
			this.icon = stack == null ? ItemStack.EMPTY : stack;
			return this;
		}

		public NButton selected(boolean s) {
			this.selected = s;
			return this;
		}

		protected void stepHover() {
			long now = System.nanoTime();
			float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
			lastNanos = now;
			float target = (this.isHovered() && this.active) || selected ? 1f : 0f;
			hover += (target - hover) * Math.min(1f, dt * 12f);
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
			stepHover();
			int x1 = getX(), y1 = getY(), x2 = x1 + getWidth(), y2 = y1 + getHeight();
			if (hover > 0.05f) {
				gfx.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, ((int) (0x30 * hover) << 24) | accent);
			}
			int top = this.active ? mix(0xE0262638, 0xF0000000 | darken(accent, 0.45f), hover) : 0xC0181820;
			int bottom = this.active ? mix(0xE0141420, 0xF0000000 | darken(accent, 0.25f), hover) : 0xC0101016;
			gfx.fillGradient(x1, y1, x2, y2, top, bottom);
			int border = this.active ? mix(0x50FFFFFF, 0xFF000000 | accent, hover) : 0x30FFFFFF;
			gfx.fill(x1, y1, x2, y1 + 1, border);
			gfx.fill(x1, y2 - 1, x2, y2, (border & 0xFF000000) | darken(border, 0.6f));
			gfx.fill(x1, y1, x1 + 1, y2, border);
			gfx.fill(x2 - 1, y1, x2, y2, border);
			gfx.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, 0x18FFFFFF);
			int barW = (int) ((getWidth() - 2) * hover);
			if (barW > 0) {
				int cx = (x1 + x2) / 2;
				gfx.fill(cx - barW / 2, y2 - 2, cx + barW / 2, y2 - 1, 0xFF000000 | accent);
			}
			Font font = Minecraft.getInstance().font;
			int color = !this.active ? 0xFF777777 : mix(TEXT, 0xFFFFFFFF, hover);
			boolean hasIcon = !icon.isEmpty();
			int textX0 = x1 + (hasIcon ? 22 : 4);
			int avail = x2 - 4 - textX0;
			Component msg = getMessage();
			int ty = y1 + (getHeight() - 8) / 2;
			// Too narrow for a few letters of the title: just the icon, centred
			// (the title stays in the hover tooltip).
			if (hasIcon && avail < font.width("Abc...")) {
				gfx.item(icon, x1 + (getWidth() - 16) / 2, y1 + (getHeight() - 16) / 2);
				return;
			}
			if (hasIcon) {
				gfx.item(icon, x1 + 3, y1 + (getHeight() - 16) / 2);
			}
			if (font.width(msg) <= avail) {
				int tx = hasIcon ? textX0 : (int) (x1 + getWidth() / 2f - font.width(msg) / 2f);
				gfx.text(font, msg, tx, ty, color, true);
			} else {
				String s = ellipsize(font, msg.getString(), avail);
				int tx = hasIcon ? textX0 : (int) (x1 + getWidth() / 2f - font.width(s) / 2f);
				gfx.text(font, s, tx, ty, color, true);
			}
		}

		/** Same fluent surface as {@code Button.Builder}. */
		public static class Builder {
			private final Component message;
			private final OnPress onPress;
			private Tooltip tooltip;
			private int x;
			private int y;
			private int width = 150;
			private int height = 20;
			private int accent = GOLD;
			private ItemStack icon = ItemStack.EMPTY;

			public Builder(Component message, OnPress onPress) {
				this.message = message;
				this.onPress = onPress;
			}

			public Builder pos(int x, int y) {
				this.x = x;
				this.y = y;
				return this;
			}

			public Builder width(int w) {
				this.width = w;
				return this;
			}

			public Builder size(int w, int h) {
				this.width = w;
				this.height = h;
				return this;
			}

			public Builder bounds(int x, int y, int w, int h) {
				return pos(x, y).size(w, h);
			}

			public Builder tooltip(Tooltip t) {
				this.tooltip = t;
				return this;
			}

			public Builder accent(int rgb) {
				this.accent = rgb & 0xFFFFFF;
				return this;
			}

			public Builder icon(ItemStack stack) {
				this.icon = stack;
				return this;
			}

			public NButton build() {
				NButton b = new NButton(x, y, width, height, message, onPress);
				b.accent(accent).icon(icon);
				if (tooltip != null) {
					b.setTooltip(tooltip);
				}
				return b;
			}
		}
	}

	/** Pill switch + label; drop-in for vanilla {@code Checkbox}. */
	public static class NToggle extends AbstractButton {
		@FunctionalInterface
		public interface OnValueChange {
			void onValueChange(NToggle toggle, boolean value);
		}

		private static final int SWITCH_W = 22;
		private static final int SWITCH_H = 12;
		private boolean selected;
		private final OnValueChange onValueChange;
		private float knob;
		private float hover;
		private long lastNanos = System.nanoTime();
		public int accent = 0x62E06A;

		private NToggle(int x, int y, int width, Component message, boolean selected, OnValueChange onValueChange) {
			super(x, y, width, 20, message);
			this.selected = selected;
			this.knob = selected ? 1f : 0f;
			this.onValueChange = onValueChange;
		}

		public static Builder builder(Component message, Font font) {
			return new Builder(message, font);
		}

		public boolean selected() {
			return selected;
		}

		/** Sets the switch from code (no change callback). */
		public void setSelected(boolean value) {
			selected = value;
		}

		@Override
		public void onPress(InputWithModifiers input) {
			selected = !selected;
			if (onValueChange != null) {
				onValueChange.onValueChange(this, selected);
			}
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
			long now = System.nanoTime();
			float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
			lastNanos = now;
			knob += ((selected ? 1f : 0f) - knob) * Math.min(1f, dt * 14f);
			hover += ((isHoveredOrFocused() && active ? 1f : 0f) - hover) * Math.min(1f, dt * 12f);
			int x = getX();
			int y = getY() + (getHeight() - SWITCH_H) / 2;
			int on = 0xFF000000 | accent;
			int off = 0xFF2A2A3A;
			int track = mix(off, 0xFF000000 | darken(accent, 0.75f), knob);
			if (hover > 0.05f) {
				gfx.fill(x - 1, y - 1, x + SWITCH_W + 1, y + SWITCH_H + 1, ((int) (0x40 * hover) << 24) | accent);
			}
			gfx.fill(x, y, x + SWITCH_W, y + SWITCH_H, track);
			gfx.fill(x, y, x + SWITCH_W, y + 1, mix(0x40FFFFFF, on, knob * 0.6f));
			gfx.fill(x, y + SWITCH_H - 1, x + SWITCH_W, y + SWITCH_H, 0x60000000);
			int kx = x + 1 + (int) ((SWITCH_W - SWITCH_H) * knob);
			gfx.fill(kx, y + 1, kx + SWITCH_H - 2, y + SWITCH_H - 1, mix(0xFFB8B8C8, 0xFFFFFFFF, knob));
			gfx.fill(kx, y + SWITCH_H - 2, kx + SWITCH_H - 2, y + SWITCH_H - 1, 0x30000000);
			Font font = Minecraft.getInstance().font;
			int color = !active ? 0xFF777777 : mix(mix(TEXT_DIM, TEXT, knob), 0xFFFFFFFF, hover);
			gfx.text(font, getMessage(), x + SWITCH_W + 6, getY() + (getHeight() - 8) / 2, color, true);
		}

		@Override
		public void updateWidgetNarration(NarrationElementOutput out) {
			out.add(NarratedElementType.TITLE, createNarrationMessage());
		}

		/** Same fluent surface as {@code Checkbox.Builder}. */
		public static class Builder {
			private final Component message;
			private final Font font;
			private int x;
			private int y;
			private boolean selected;
			private OnValueChange onValueChange;
			private Tooltip tooltip;
			private int maxWidth = -1;

			Builder(Component message, Font font) {
				this.message = message;
				this.font = font;
			}

			public Builder pos(int x, int y) {
				this.x = x;
				this.y = y;
				return this;
			}

			public Builder selected(boolean s) {
				this.selected = s;
				return this;
			}

			public Builder onValueChange(OnValueChange l) {
				this.onValueChange = l;
				return this;
			}

			public Builder tooltip(Tooltip t) {
				this.tooltip = t;
				return this;
			}

			public Builder maxWidth(int w) {
				this.maxWidth = w;
				return this;
			}

			public NToggle build() {
				int w = SWITCH_W + 6 + font.width(message) + 2;
				if (maxWidth > 0) {
					w = Math.min(w, maxWidth);
				}
				NToggle t = new NToggle(x, y, w, message, selected, onValueChange);
				if (tooltip != null) {
					t.setTooltip(tooltip);
				}
				return t;
			}
		}
	}

	/** Glass text field: dark glass box, accent border while focused. */
	public static class NEditBox extends EditBox {
		public int accent = GOLD;

		public NEditBox(Font font, int x, int y, int width, int height, Component message) {
			super(font, x, y, width, height, message);
			setBordered(false);
		}

		@Override
		public void extractWidgetRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
			if (!this.visible) {
				return;
			}
			int x1 = getX(), y1 = getY(), x2 = x1 + getWidth(), y2 = y1 + getHeight();
			boolean focus = isFocused();
			gfx.fillGradient(x1, y1, x2, y2, 0xE0101018, 0xE0181826);
			int border = focus ? 0xFF000000 | accent : (isHovered() ? 0x90FFFFFF : 0x50FFFFFF);
			gfx.fill(x1, y1, x2, y1 + 1, border);
			gfx.fill(x1, y2 - 1, x2, y2, border);
			gfx.fill(x1, y1, x1 + 1, y2, border);
			gfx.fill(x2 - 1, y1, x2, y2, border);
			var pose = gfx.pose();
			gfx.enableScissor(x1 + 2, y1, x2 - 2, y2);
			pose.pushMatrix();
			try {
				pose.translate(4f, (getHeight() - 8) / 2f);
				super.extractWidgetRenderState(gfx, mouseX, mouseY, partialTick);
			} finally {
				pose.popMatrix();
				gfx.disableScissor();
			}
		}
	}

	/** Truncates with "..." to fit {@code maxW}. */
	public static String ellipsize(Font font, String s, int maxW) {
		if (maxW <= 0) {
			return "";
		}
		if (font.width(s) <= maxW) {
			return s;
		}
		String dots = "...";
		int dw = font.width(dots);
		StringBuilder b = new StringBuilder();
		for (char ch : s.toCharArray()) {
			if (font.width(b.toString() + ch) + dw > maxW) {
				break;
			}
			b.append(ch);
		}
		return b + dots;
	}

	/** Lazily evaluated tooltip text helper. */
	public static Tooltip tooltip(Supplier<String> text) {
		return Tooltip.create(Component.literal(text.get()));
	}
}
