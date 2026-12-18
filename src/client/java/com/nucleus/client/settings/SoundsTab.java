package com.nucleus.client.settings;

import com.nucleus.NucleusLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import com.nucleus.NucleusMod;
import com.nucleus.client.ModChat;
import com.nucleus.client.runs.ObjectiveSounds;
import com.nucleus.client.ui.IntSlider;
import com.nucleus.client.ui.UiKit;

/**
 * Section builder for Sounds. One layer of the {@link SettingsScreen}
 * chain: SettingsTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- SettingsScreen (navigation, input, saving).
 */
public abstract class SoundsTab extends GamblingTab {

	protected SoundsTab(Component title) {
		super(title);
	}

	/** Wheel & Sounds tab, "Sounds": volumes first, then which run steps play one. */
	int buildSoundsSection(int cx, int y) {
		int rowH = 22;

		// --- Playback ---
		catPlaybackY = y;
		y += 14;

		Button soundToggleButton = UiKit.NButton.create(soundToggleLabel(), btn -> {
			boolean next = !NucleusMod.CONFIG.objectiveSoundOn;
			NucleusMod.CONFIG.objectiveSoundOn = next;
			NucleusMod.CONFIG.save();
			btn.setMessage(soundToggleLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(soundToggleButton, "Plays a sound whenever you complete an objective\nof the Nucleus Run. Example: give Professor Robot\nthe Precursor Apparatus or collect a crystal.");
		addRenderableWidget(soundToggleButton);
		y += rowH;

		IntSlider volumeSlider = new IntSlider(cx - 150, y, 300, "Objective sound volume", 0, 200,
			NucleusMod.CONFIG.objectiveSoundVolume, "%", v -> NucleusMod.CONFIG.objectiveSoundVolume = v);
		tip(volumeSlider, "How loud the objective sound plays.\nWith the bypass below ON, MC sliders are ignored.");
		addRenderableWidget(volumeSlider);
		y += rowH;

		UiKit.NToggle bypassBox = UiKit.NToggle.builder(Component.literal("Ignore Minecraft volume sliders"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.bypassMinecraftVolume)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.bypassMinecraftVolume = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(bypassBox, "ON: mod sounds ignore Minecraft's volume sliders\nand use only the mod's own sliders.\nOFF: sounds go through the vanilla mixer\n(Master and category sliders apply).\nCustom .wav files always play directly.");
		addRenderableWidget(bypassBox);
		y += rowH;

		IntSlider gamblingVolumeSlider = new IntSlider(cx - 150, y, 300, "Jackpot wheel volume", 0, 200,
			NucleusMod.CONFIG.jackpotVolume, "%", v -> NucleusMod.CONFIG.jackpotVolume = v);
		tip(gamblingVolumeSlider, "How loud the gambling animation sounds play.\nWith the bypass above ON, MC sliders are ignored.");
		addRenderableWidget(gamblingVolumeSlider);
		y += rowH;

		IntSlider rngdleVolumeSlider = new IntSlider(cx - 150, y, 300, "Lucky roll volume", 0, 200,
			NucleusMod.CONFIG.rngdleVolume, "%", v -> NucleusMod.CONFIG.rngdleVolume = v);
		tip(rngdleVolumeSlider, "Sounds of the lucky roll mini-game.\n0% silences them.");
		addRenderableWidget(rngdleVolumeSlider);
		y += rowH;

		IntSlider achVolumeSlider = new IntSlider(cx - 150, y, 300, "Achievement unlock volume", 0, 200,
			NucleusMod.CONFIG.achievementVolume, "%", v -> NucleusMod.CONFIG.achievementVolume = v);
		tip(achVolumeSlider, "How loud the achievement unlock jingle plays.\nWith the bypass above ON, MC sliders are ignored.\n0% silences it.");
		addRenderableWidget(achVolumeSlider);
		y += rowH + 10; // room for the sound label above the field

		soundIdBox = new UiKit.NEditBox(this.font, cx - 150, y, 300, 18, Component.literal("Minecraft sound"));
		soundIdBox.setMaxLength(80);
		soundIdBox.setValue(NucleusMod.CONFIG.objectiveSoundId);
		soundIdBox.setHint(Component.literal("minecraft:block.bone_block.place"));
		tip(soundIdBox, "Which Minecraft sound plays, by its id,\nfor example minecraft:entity.player.levelup.");
		addRenderableWidget(soundIdBox);
		y += rowH;

		UiKit.NToggle customBox = UiKit.NToggle.builder(Component.literal("Custom sound file"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.customSoundEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.customSoundEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(customBox, "Play a .wav file instead of a Minecraft sound.");
		addRenderableWidget(customBox);
		Button previewButton = UiKit.NButton.create(Component.literal("Preview"), btn ->
			ObjectiveSounds.preview()).pos(cx + 5, y).size(145, 20).build();
		tip(previewButton, "Hear the selected sound right now.");
		addRenderableWidget(previewButton);
		y += rowH;

		customPathBox = new UiKit.NEditBox(this.font, cx - 150, y, 145, 18, Component.literal("Sound file"));
		customPathBox.setMaxLength(260);
		customPathBox.setValue(NucleusMod.CONFIG.customSoundPath);
		customPathBox.setHint(Component.literal("C:\\...\\sound.wav"));
		tip(customPathBox, "Path to your .wav file.");
		addRenderableWidget(customPathBox);
		Button browseButton = UiKit.NButton.create(Component.literal("Browse..."), btn -> {
			String picked = ObjectiveSounds.browseWav();
			if (picked != null) {
				customPathBox.setValue(picked);
				NucleusMod.CONFIG.customSoundPath = picked;
				NucleusMod.CONFIG.customSoundEnabled = true;
				NucleusMod.CONFIG.save();
				ModChat.chat(Minecraft.getInstance(), Component.literal(
					"§b[NUT] §7Custom sound set. Press Preview to hear it."));
			}
		}).pos(cx + 5, y).size(145, 20).build();
		tip(browseButton, "Pick a .wav file from your computer.");
		addRenderableWidget(browseButton);
		y += rowH;

		// --- Triggers (each one gateable, like the run splits) ---
		y += 4;
		subLabel(y, "Sound triggers");
		y += 13;

		y = addTriggerRow(cx, y, "King's Scent received", "yolkar",
			NucleusMod.CONFIG.soundYolkar,
			"Sound for the foul stench handover.");
		y = addTriggerRow(cx, y, "Apparatus delivered", "apparatus",
			NucleusMod.CONFIG.soundApparatus,
			"Sound for giving Robot the apparatus or parts.");
		y = addTriggerRow(cx, y, "Keeper tool returned", "tool",
			NucleusMod.CONFIG.soundTool,
			"Sound for each scavenged tool handover.");
		y = addTriggerRow(cx, y, "Jungle Key delivered", "key",
			NucleusMod.CONFIG.soundKey,
			"Sound for opening the Jungle Temple door.");
		y = addTriggerRow(cx, y, "Bal defeated", "bal",
			NucleusMod.CONFIG.soundBal,
			"Sound for the Bal kill.");
		y = addTriggerRow(cx, y, "Crystal obtained", "crystal",
			NucleusMod.CONFIG.soundCrystal,
			"Sound for picking up any of the 5 crystals.");
		y = addTriggerRow(cx, y, "Crystal placed", "place",
			NucleusMod.CONFIG.soundPlace,
			"Sound for each crystal placed in the Nucleus.");
		y = addTriggerRow(cx, y, "Divan treasure chest", "chest",
			NucleusMod.CONFIG.soundChest,
			"Sound for opening a Mines of Divan treasure chest.");

		return y;
	}

	/** One trigger row: a plain checkbox, one per sound element. */
	int addTriggerRow(int cx, int y, String label, String id,
		boolean initial, String tipText) {
		UiKit.NToggle box = UiKit.NToggle.builder(Component.literal(label), this.font)
			.pos(cx - 150, y).selected(initial)
			.onValueChange((b, val) -> {
				writeTrigger(id, val);
				NucleusMod.CONFIG.save();
			}).build();
		tip(box, tipText);
		addRenderableWidget(box);
		return y + 22;
	}

	static void writeTrigger(String id, boolean value) {
		switch (id) {
			case "yolkar" -> NucleusMod.CONFIG.soundYolkar = value;
			case "crystal" -> NucleusMod.CONFIG.soundCrystal = value;
			case "apparatus" -> NucleusMod.CONFIG.soundApparatus = value;
			case "tool" -> NucleusMod.CONFIG.soundTool = value;
			case "key" -> NucleusMod.CONFIG.soundKey = value;
			case "bal" -> NucleusMod.CONFIG.soundBal = value;
			case "place" -> NucleusMod.CONFIG.soundPlace = value;
			default -> NucleusMod.CONFIG.soundChest = value;
		}
	}

	static Component soundToggleLabel() {
		boolean on = NucleusMod.CONFIG.objectiveSoundOn;
		return Component.literal("Play sound on objective completion: ")
			.append(toggleLabel(on));
	}

}
