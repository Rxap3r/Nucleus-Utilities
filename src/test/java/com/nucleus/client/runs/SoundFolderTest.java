package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The sounds folder drop-down: which files it lists and how it names them. */
class SoundFolderTest {
	@TempDir
	Path dir;

	@Test
	void listsOnlyWavFilesSortedByName() throws Exception {
		Files.writeString(dir.resolve("zap.wav"), "x");
		Files.writeString(dir.resolve("Ding.WAV"), "x");
		Files.writeString(dir.resolve("notes.txt"), "x");
		Files.createDirectory(dir.resolve("folder.wav"));
		List<Path> files = SoundFolder.list(dir.toString());
		assertEquals(2, files.size());
		assertEquals("Ding.WAV", files.get(0).getFileName().toString());
		assertEquals("zap.wav", files.get(1).getFileName().toString());
	}

	@Test
	void missingOrEmptyFolderListsNothing() {
		assertTrue(SoundFolder.list("").isEmpty());
		assertTrue(SoundFolder.list(null).isEmpty());
		assertTrue(SoundFolder.list(dir.resolve("gone").toString()).isEmpty());
		assertNull(SoundFolder.usable("  "));
	}

	@Test
	void namesDropTheFolderAndWav() {
		assertEquals("ding", SoundFolder.name("C:\\sounds\\ding.wav"));
		assertEquals("chest open", SoundFolder.name("/home/me/chest open.WAV"));
		assertEquals("", SoundFolder.name(""));
	}

	@Test
	void knowsWhenAFileIsInTheFolder() throws Exception {
		Path f = Files.writeString(dir.resolve("a.wav"), "x");
		assertTrue(SoundFolder.inFolder(f.toString(), dir.toString()));
		assertFalse(SoundFolder.inFolder(dir.resolve("sub").resolve("a.wav").toString(), dir.toString()));
		assertFalse(SoundFolder.inFolder("", dir.toString()));
	}
}
