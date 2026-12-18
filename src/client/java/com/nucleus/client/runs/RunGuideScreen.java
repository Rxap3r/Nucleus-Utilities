package com.nucleus.client.runs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import com.nucleus.NucleusLog;
import com.nucleus.NucleusMod;
import com.nucleus.client.ui.UiKit;
import com.nucleus.client.ModKeybinds;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTitle;

/**
 * The run window: a live pre-run checklist and a guide to Nucleus runs.
 * Opened with its hotkey (J by default; the same key closes it),
 * {@code /nut checklist} or {@code /nut guide}. The guide text is
 * bundled ({@code assets/nucleus/guide/nucleus_guide.txt}) unless
 * {@code config/nucleus/guide.txt} exists, which replaces it.
 */
public class RunGuideScreen extends Screen {
	public enum Page { CHECKLIST, GUIDE }

	private static final int ACCENT = 0x55FFFF;
	private static final Path CUSTOM_GUIDE = FabricLoader.getInstance().getConfigDir()
		.resolve("nucleus").resolve("guide.txt");
	private static final String BUNDLED_GUIDE = "/assets/nucleus/guide/nucleus_guide.txt";

	private static Page lastPage = Page.CHECKLIST;

	private final Page page;
	private double scroll = 0;
	/** Wrapped guide lines with their colours, built for the current width. */
	private final List<FormattedCharSequence> lines = new ArrayList<>();
	private final List<Integer> lineColors = new ArrayList<>();
	private final List<Integer> lineIndent = new ArrayList<>();
	private boolean customGuide = false;

	public RunGuideScreen(Page page) {
		super(Component.literal("Nucleus Runs"));
		this.page = page == null ? lastPage : page;
		lastPage = this.page;
	}

	public static void open(Page page) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new RunGuideScreen(page)));
	}

	/** The hotkey: opens the window, or closes it when it's already open. */
	public static void toggle(Minecraft client) {
		if (client.gui.screen() instanceof RunGuideScreen) {
			client.gui.setScreen(null);
		} else if (client.gui.screen() == null) {
			client.gui.setScreen(new RunGuideScreen(null));
		}
	}

	private int panelX1() {
		return Math.max(6, this.width / 2 - 210);
	}

	private int panelX2() {
		return Math.min(this.width - 6, this.width / 2 + 210);
	}

	private int top() {
		return 60;
	}

	private int bottom() {
		return this.height - 36;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int bw = 120;
		UiKit.NButton check = UiKit.NButton.create(Component.literal("Checklist"),
			b -> this.minecraft.gui.setScreen(new RunGuideScreen(Page.CHECKLIST)))
			.pos(cx - bw - 3, 32).size(bw, 20).accent(0x62E06A).build();
		check.selected(page == Page.CHECKLIST);
		addRenderableWidget(check);
		UiKit.NButton guide = UiKit.NButton.create(Component.literal("Guide"),
			b -> this.minecraft.gui.setScreen(new RunGuideScreen(Page.GUIDE)))
			.pos(cx + 3, 32).size(bw, 20).accent(ACCENT).build();
		guide.selected(page == Page.GUIDE);
		addRenderableWidget(guide);
		addRenderableWidget(UiKit.NButton.create(Component.literal("Close"), b -> onClose())
			.pos(panelX2() - 108, this.height - 28).size(100, 20).accent(0xB8B8C8).build());
		if (page == Page.GUIDE) {
			buildGuideLines();
		}
	}

	// ------------------------------------------------------------ guide text

	/** Guide source: config/nucleus/guide.txt if present, else the bundled text. */
	private String guideText() {
		customGuide = false;
		try {
			if (Files.exists(CUSTOM_GUIDE)) {
				customGuide = true;
				return Files.readString(CUSTOM_GUIDE, StandardCharsets.UTF_8);
			}
		} catch (IOException e) {
			NucleusMod.LOGGER.warn("Failed to read {}: {}", CUSTOM_GUIDE, e.getMessage());
			customGuide = false;
		}
		try (InputStream in = RunGuideScreen.class.getResourceAsStream(BUNDLED_GUIDE)) {
			return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			NucleusLog.ignored(e);
			return "";
		}
	}

	/** Wraps the guide to the panel: "# " headings, "- " points, "> " notes, the rest plain. */
	private void buildGuideLines() {
		lines.clear();
		lineColors.clear();
		lineIndent.clear();
		int width = panelX2() - panelX1() - 28;
		boolean first = true;
		for (String raw : guideText().replace("\r", "").split("\n")) {
			String l = raw.strip();
			if (l.isEmpty()) {
				add(FormattedCharSequence.EMPTY, 0xFFFFFFFF, 0);
				continue;
			}
			if (l.startsWith("# ")) {
				if (!first) {
					add(FormattedCharSequence.EMPTY, 0xFFFFFFFF, 0);
				}
				wrap(l.substring(2), width, 0xFF000000 | 0xFFD34A, 0);
			} else if (l.startsWith("- ")) {
				List<FormattedCharSequence> w = this.font.split(Component.literal(l.substring(2)), width - 10);
				for (int i = 0; i < w.size(); i++) {
					add(i == 0 ? FormattedCharSequence.composite(
						Component.literal("• ").getVisualOrderText(), w.get(i)) : w.get(i), 0xFFE6E6F0, i == 0 ? 0 : 10);
				}
			} else if (l.startsWith("> ")) {
				wrap(l.substring(2), width, 0xFF9A9AAA, 0);
			} else {
				wrap(l, width, 0xFFE6E6F0, 0);
			}
			first = false;
		}
	}

	private void wrap(String text, int width, int color, int indent) {
		for (FormattedCharSequence s : this.font.split(Component.literal(text), width - indent)) {
			add(s, color, indent);
		}
	}

	private void add(FormattedCharSequence s, int color, int indent) {
		lines.add(s);
		lineColors.add(color);
		lineIndent.add(indent);
	}

	private double maxScroll() {
		return Math.max(0, lines.size() * 11 - (bottom() - top() - 8));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (page == Page.GUIDE) {
			scroll = Math.min(maxScroll(), Math.max(0, scroll - scrollY * 22));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (ModKeybinds.OPEN_GUIDE != null && ModKeybinds.OPEN_GUIDE.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	// ------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		MenuBackdrop.backdrop(gfx, this.width, this.height, this.minecraft != null && this.minecraft.level != null);
		UiKit.panel(gfx, panelX1(), top() - 4, panelX2(), bottom() + 4, page == Page.CHECKLIST ? 0x62E06A : ACCENT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(gfx, mouseX, mouseY, partialTick);
		MenuTitle.shimmer(gfx, this.font, "NUCLEUS RUNS", this.width / 2, 8f, 1.6f);
		if (page == Page.CHECKLIST) {
			drawChecklist(gfx);
		} else {
			drawGuide(gfx);
		}
	}

	private static String mark(RunChecklist.State state) {
		return switch (state) {
			case OK -> "§a✔";
			case MISSING -> "§c✘";
			case UNKNOWN -> "§e?";
			case OPTIONAL_OFF -> "§7-";
		};
	}

	private void drawChecklist(GuiGraphicsExtractor gfx) {
		List<RunChecklist.Check> checks = RunChecklist.current();
		int x1 = panelX1() + 12;
		int x2 = panelX2() - 12;
		int y = top() + 6;
		boolean ready = RunChecklist.ready(checks);
		gfx.text(this.font, ready ? "§aReady to run." : "§cSomething's missing.", x1, y, 0xFFFFFFFF, true);
		y += 16;
		for (RunChecklist.Check c : checks) {
			gfx.text(this.font, mark(c.state()), x1, y, 0xFFFFFFFF, true);
			gfx.text(this.font, "§f" + c.label(), x1 + 12, y, 0xFFFFFFFF, true);
			int dx = x1 + 12 + 92;
			for (FormattedCharSequence s : this.font.split(Component.literal(c.detail()), x2 - dx)) {
				gfx.text(this.font, s, dx, y, c.state() == RunChecklist.State.MISSING ? 0xFFFF8A8A : 0xFFAAAAAA, true);
				y += 10;
			}
			y += 4;
		}
		y += 2;
		gfx.text(this.font, "§6Recommended gear §8(see the Guide tab)", x1, y, 0xFFFFFFFF, true);
		y += 13;
		List<RunChecklist.Check> gear = RunChecklist.currentGear();
		int colW = (x2 - x1) / 3;
		for (int i = 0; i < gear.size(); i++) {
			RunChecklist.Check c = gear.get(i);
			int gx = x1 + (i % 3) * colW;
			int gy = y + (i / 3) * 11;
			String label = c.label() + (c.detail().isEmpty() ? "" : " §8" + c.detail());
			gfx.text(this.font, mark(c.state()), gx, gy, 0xFFFFFFFF, true);
			gfx.text(this.font, this.font.plainSubstrByWidth(label, colW - 14), gx + 12, gy,
				c.state() == RunChecklist.State.OK ? 0xFFFFFFFF : 0xFF9A9A9A, true);
		}
		String note = "§8Inventory only, not sacks. " + (NucleusMod.CONFIG.safeMode ? "§aSAFE MODE on" : "§7SAFE MODE off");
		gfx.text(this.font, this.font.plainSubstrByWidth(note, panelX2() - 116 - (panelX1() + 8)), panelX1() + 8, this.height - 22, 0xFFFFFFFF, true);
	}

	private void drawGuide(GuiGraphicsExtractor gfx) {
		int x1 = panelX1() + 14;
		int y0 = top() + 4;
		int bottom = bottom();
		scroll = Math.min(scroll, maxScroll());
		gfx.enableScissor(panelX1() + 2, top(), panelX2() - 2, bottom);
		try {
			for (int i = 0; i < lines.size(); i++) {
				int y = y0 + i * 11 - (int) scroll;
				if (y < top() - 11 || y > bottom) {
					continue;
				}
				gfx.text(this.font, lines.get(i), x1 + lineIndent.get(i), y, lineColors.get(i), true);
			}
		} finally {
			gfx.disableScissor();
		}
		if (customGuide) {
			gfx.text(this.font, "§8Your guide: config/nucleus/guide.txt", panelX1() + 8, this.height - 22, 0xFFFFFFFF, true);
		}
		if (maxScroll() > 0) {
			// Scroll bar along the right edge of the panel.
			int bx = panelX2() - 7;
			int h = bottom - top();
			int knob = Math.max(16, (int) (h * h / (double) (lines.size() * 11 + 8)));
			int ky = top() + (int) ((h - knob) * (scroll / maxScroll()));
			gfx.fill(bx, top(), bx + 3, bottom, 0x40FFFFFF);
			gfx.fill(bx, ky, bx + 3, ky + knob, 0xC0000000 | ACCENT);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
