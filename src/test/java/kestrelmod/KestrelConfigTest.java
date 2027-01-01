package kestrelmod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KestrelConfigTest {
	@TempDir
	Path folder;

	@Test
	void everyFeatureIsSavedAndLoadedOnItsOwn() {
		Path file = folder.resolve("kestrel.properties");
		for (Feature off : Feature.values()) {
			KestrelConfig config = new KestrelConfig();
			off.set(config, false);
			config.unfocusedFps = 77;
			config.save(file);
			KestrelConfig loaded = KestrelConfig.load(file);
			for (Feature feature : Feature.values()) assertEquals(feature != off, feature.isOn(loaded), feature.key);
			assertEquals(77, loaded.unfocusedFps);
		}
	}

	@Test
	void newSettingsAreAddedToOldFiles() throws IOException {
		Path file = folder.resolve("kestrel.properties");
		Files.writeString(file, "fastHud=false\nunfocusedFps=12\n");
		KestrelConfig config = KestrelConfig.load(file);
		assertFalse(config.fastHud);
		assertTrue(config.fastTerrain);

		Properties saved = new Properties();
		try (Reader reader = Files.newBufferedReader(file)) {
			saved.load(reader);
		}
		Set<String> keys = new HashSet<>(Set.of("unfocusedFps"));
		for (Feature feature : Feature.values()) keys.add(feature.key);
		assertEquals(keys, saved.stringPropertyNames());
		assertEquals("false", saved.getProperty("fastHud"));
		assertEquals("12", saved.getProperty("unfocusedFps"));
	}

	@Test
	void completeFilesAreLeftAlone() throws IOException {
		Path file = folder.resolve("kestrel.properties");
		new KestrelConfig().save(file);
		Files.writeString(file, Files.readString(file) + "# my note\n");
		String before = Files.readString(file);
		KestrelConfig.load(file);
		assertEquals(before, Files.readString(file));
	}
}
