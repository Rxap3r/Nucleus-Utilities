package com.nucleus.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** Every hotkey is in Minecraft's Controls and in the mod's settings, under one name. */
class HotkeyRowsTest {
	private static final Path CLIENT = Path.of("src/client/java/com/nucleus/client");

	private static TreeSet<String> find(String text, String regex) {
		var out = new TreeSet<String>();
		var m = Pattern.compile(regex).matcher(text);
		while (m.find()) {
			out.add(m.group(1));
		}
		return out;
	}

	@Test
	void everyHotkeyIsInBothPlaces() throws IOException {
		String keybinds = Files.readString(CLIENT.resolve("ModKeybinds.java"));
		var settings = new StringBuilder();
		try (var files = Files.list(CLIENT.resolve("settings"))) {
			for (Path p : files.toList()) {
				settings.append(Files.readString(p));
			}
		}
		var declared = find(keybinds, "public static KeyMapping (\\w+);");
		assertTrue(declared.contains("OPEN_GUIDE"), "no hotkeys found: " + declared);
		assertEquals(declared, find(keybinds, "(\\w+) = KeyMappingHelper\\.registerKeyMapping"),
			"hotkeys in Minecraft's Controls");
		assertEquals(declared, find(settings.toString(), "keyRow\\(cx, y, ModKeybinds\\.(\\w+),"),
			"hotkeys with a keyRow in the settings");
	}

	@Test
	void everyHotkeyHasAName() throws IOException {
		String lang = Files.readString(Path.of("src/client/resources/assets/nucleus/lang/en_us.json"));
		for (String id : find(Files.readString(CLIENT.resolve("ModKeybinds.java")), "\"(key\\.nucleus\\.\\w+)\"")) {
			assertTrue(lang.contains("\"" + id + "\""), id);
		}
	}
}
