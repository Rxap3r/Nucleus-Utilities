package com.nucleus.client.jackpot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import com.nucleus.NucleusLog;
import com.nucleus.NucleusMod;
import com.nucleus.client.jackpot.JackpotAnimation.DropType;

/**
 * Wheel statistics: every real spin (previews and tests excluded) with its
 * drop and payout, kept in {@code config/nucleus/wheel.json}. Totals cover
 * every spin since tracking began; the log keeps the latest
 * {@value #LOG_MAX}. Main thread only.
 */
public final class WheelStats {
	private WheelStats() {
	}

	/** Spins kept in the log (totals are never trimmed). */
	static final int LOG_MAX = 200;

	private static final Path PATH = FabricLoader.getInstance().getConfigDir()
		.resolve("nucleus").resolve("wheel.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** One spin, as saved. */
	public static final class Spin {
		/** Wall time the reveal started (ms since epoch). */
		public long at;
		/** {@link DropType} name. */
		public String drop;
		/** Shown name ("Flawless Ruby" for a flawless gem). */
		public String name;
		/** Coins paid out: the drop's value (the whole bundle's before 3.1.2). */
		public long coins;
		/** The wheel teetered on a peg before settling. */
		public boolean edge;
	}

	/** Per drop type: spins and coins. */
	public static final class PerDrop {
		public long spins;
		public long coins;
	}

	static final class Data {
		long since = 0L;
		long spins = 0L;
		long coins = 0L;
		long edges = 0L;
		long losses = 0L;
		Spin best;
		Map<String, PerDrop> byDrop = new LinkedHashMap<>();
		List<Spin> log = new ArrayList<>();
	}

	private static Data data;

	static Data data() {
		if (data == null) {
			data = load();
		}
		return data;
	}

	/** Records a finished real spin (called when the reveal starts). */
	static void record(DropType type, String name, long coins, boolean edge) {
		if (type == null) {
			return;
		}
		Data d = data();
		Spin s = new Spin();
		s.at = System.currentTimeMillis();
		s.drop = type.name();
		s.name = name == null || name.isBlank() ? type.displayName : name;
		s.coins = Math.max(0L, coins);
		s.edge = edge;
		if (d.since <= 0L) {
			d.since = s.at;
		}
		d.spins++;
		d.coins += s.coins;
		if (edge) {
			d.edges++;
		}
		if (s.coins < JackpotAnimation.LOSE_BELOW_COINS) {
			d.losses++;
		}
		if (d.best == null || s.coins > d.best.coins) {
			d.best = s;
		}
		PerDrop p = d.byDrop.computeIfAbsent(s.drop, k -> new PerDrop());
		p.spins++;
		p.coins += s.coins;
		d.log.add(s);
		while (d.log.size() > LOG_MAX) {
			d.log.remove(0);
		}
		save();
	}

	/** Clears every statistic (the Reset button). */
	static void reset() {
		data = new Data();
		save();
	}

	private static Data load() {
		if (!Files.exists(PATH)) {
			return new Data();
		}
		try {
			Data d = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), Data.class);
			if (d == null) {
				return new Data();
			}
			if (d.byDrop == null) {
				d.byDrop = new LinkedHashMap<>();
			}
			if (d.log == null) {
				d.log = new ArrayList<>();
			}
			d.log.removeIf(s -> s == null || s.drop == null);
			return d;
		} catch (IOException | JsonParseException e) {
			NucleusMod.LOGGER.warn("Failed to read wheel stats: {}", e.getMessage());
			return new Data();
		} catch (RuntimeException e) {
			NucleusLog.ignored(e);
			return new Data();
		}
	}

	private static void save() {
		try {
			Files.createDirectories(PATH.getParent());
			Files.writeString(PATH, GSON.toJson(data()), StandardCharsets.UTF_8);
		} catch (IOException e) {
			NucleusMod.LOGGER.warn("Failed to save wheel stats: {}", e.getMessage());
		}
	}

	/** Display name for a saved drop id (falls back to the id itself). */
	static String dropName(String id) {
		try {
			return DropType.valueOf(id).displayName;
		} catch (IllegalArgumentException e) {
			return id;
		}
	}

	/** Colour of a saved drop id (white when unknown). */
	static int dropColor(String id) {
		try {
			return DropType.valueOf(id).color;
		} catch (IllegalArgumentException e) {
			return 0xFFFFFFFF;
		}
	}
}
