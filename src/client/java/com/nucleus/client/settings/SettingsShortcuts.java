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
	public record Shortcut(Tab tab, int section) {
	}

	public static final Shortcut WAYPOINTS = new Shortcut(Tab.WAYPOINTS, 0);
	public static final Shortcut ALERTS = new Shortcut(Tab.FEATURES, 1);
	public static final Shortcut WHEEL = new Shortcut(Tab.GAMBLING, 0);
	public static final Shortcut SOUNDS = new Shortcut(Tab.SOUNDS, 0);
	public static final Shortcut TIMER = new Shortcut(Tab.SPEEDRUNS, 0);
	public static final Shortcut THEMES = new Shortcut(Tab.FEATURES, 6);
	public static final Shortcut ACHIEVEMENTS = new Shortcut(Tab.ACHIEVEMENTS, 0);

	public static void open(Shortcut s) {
		SettingsScreen.open(s.tab(), s.section());
	}
}
