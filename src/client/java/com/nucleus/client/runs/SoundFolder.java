package com.nucleus.client.runs;

import com.nucleus.NucleusLog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The player's sounds folder: the .wav files in it, for the sound drop-downs. */
public final class SoundFolder {
	private SoundFolder() {
	}

	/** Most files a drop-down lists (the rest are left out, sorted by name). */
	public static final int MAX_FILES = 40;

	/** The folder as a path when it's set and exists, else null. */
	public static Path usable(String folder) {
		if (folder == null || folder.isBlank()) {
			return null;
		}
		try {
			Path p = Path.of(folder.trim());
			return Files.isDirectory(p) ? p : null;
		} catch (InvalidPathException ex) {
			return null;
		}
	}

	/** The .wav files directly in the folder, sorted by name (none when it's unusable). */
	public static List<Path> list(String folder) {
		List<Path> out = new ArrayList<>();
		Path dir = usable(folder);
		if (dir == null) {
			return out;
		}
		try (Stream<Path> files = Files.list(dir)) {
			files.filter(f -> f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".wav")
					&& Files.isRegularFile(f))
				.sorted((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()))
				.limit(MAX_FILES)
				.forEach(out::add);
		} catch (IOException | SecurityException ex) {
			NucleusLog.ignored(ex);
		}
		return out;
	}

	/** "C:\sounds\ding.wav" -> "ding": what a drop-down shows. */
	public static String name(String path) {
		if (path == null || path.isBlank()) {
			return "";
		}
		String n = path.trim().replace('\\', '/');
		n = n.substring(n.lastIndexOf('/') + 1);
		return n.toLowerCase(Locale.ROOT).endsWith(".wav") ? n.substring(0, n.length() - 4) : n;
	}

	/** True when the file sits directly in the folder. */
	public static boolean inFolder(String path, String folder) {
		Path dir = usable(folder);
		if (dir == null || path == null || path.isBlank()) {
			return false;
		}
		try {
			Path parent = Path.of(path.trim()).toAbsolutePath().getParent();
			return parent != null && parent.normalize().equals(dir.toAbsolutePath().normalize());
		} catch (InvalidPathException ex) {
			return false;
		}
	}
}
