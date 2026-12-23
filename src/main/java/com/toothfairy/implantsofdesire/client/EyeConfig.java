package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Which of the 8x8 face pixels are eyes, one bit per pixel. */
final class EyeConfig {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("implants_of_desire_eyes.txt");

	static long load() {
		try {
			return Files.exists(FILE) ? Long.parseUnsignedLong(Files.readString(FILE).trim(), 16) : 0L;
		} catch (IOException | NumberFormatException e) {
			ImplantsOfDesire.LOGGER.warn("Cannot read {}", FILE, e);
			return 0L;
		}
	}

	static void save(long mask) {
		try {
			Files.writeString(FILE, Long.toHexString(mask));
		} catch (IOException e) {
			ImplantsOfDesire.LOGGER.warn("Cannot save {}", FILE, e);
		}
	}
}
