package com.nucleus.client.settings;

import com.nucleus.client.settings.AchievementsTab.Tab;

/**
 * Where each /nut shortcut command opens the settings. Kept in one place
 * so a change to the sections only needs this table updated.
 */
public final class SettingsShortcuts {
	private SettingsShortcuts() {
	}

	/** A settings tab and the sidebar section inside it. */
	public record Shortcut(Tab tab, int section, int crystal) {
		public Shortcut(Tab tab, int section) {
			this(tab, section, -1);
		}
	}

	/** The temple waypoints: Crystals page, Amethyst tab. */
	public static final Shortcut WAYPOINTS = new Shortcut(Tab.HOLLOWS, 0, SettingsTabs.AMETHYST);
	public static final Shortcut ALERTS = new Shortcut(Tab.RUN, 2);
	public static final Shortcut WHEEL = new Shortcut(Tab.WHEEL, 0);
	public static final Shortcut SOUNDS = new Shortcut(Tab.WHEEL, 1);
	public static final Shortcut TIMER = new Shortcut(Tab.RUN, 0);
	public static final Shortcut THEMES = new Shortcut(Tab.LOOK, 0);
	public static final Shortcut ACHIEVEMENTS = new Shortcut(Tab.ACHIEVEMENTS, 0);

	public static void open(Shortcut s) {
		SettingsScreen.open(s.tab(), s.section(), s.crystal());
	}
}
