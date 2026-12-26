package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Which of the 8x8 face pixels are eyes, one bit per pixel. */
final class EyeConfig {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("implants_of_desire_eyes.txt");
	/** Pixels that only matter for calls. */
	private static final Path CALLS = FabricLoader.getInstance().getConfigDir().resolve("implants_of_desire_call_eyes.txt");

	/** The pixels of the eyes themselves. */
	static long load() {
		return read(FILE);
	}

	static void save(long mask) {
		write(FILE, mask);
	}

	static long loadCalls() {
		return read(CALLS);
	}

	static void saveCalls(long mask) {
		write(CALLS, mask);
	}

	private static final Path VISOR = FabricLoader.getInstance().getConfigDir().resolve("implants_of_desire_visor.txt");

	/** Offset packed as x + 100 * y. */
	static int loadVisor() {
		return (int) read(VISOR);
	}

	static void saveVisor(int value) {
		write(VISOR, value);
	}

	private static long read(Path file) {
		try {
			return Files.exists(file) ? Long.parseUnsignedLong(Files.readString(file).trim(), 16) : 0L;
		} catch (IOException | NumberFormatException e) {
			ImplantsOfDesire.LOGGER.warn("Cannot read {}", file, e);
			return 0L;
		}
	}

	private static void write(Path file, long mask) {
		try {
			Files.writeString(file, Long.toHexString(mask));
		} catch (IOException e) {
			ImplantsOfDesire.LOGGER.warn("Cannot save {}", file, e);
		}
	}
}
