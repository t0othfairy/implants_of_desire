package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.List;

/** A home made program: up to three effects, optionally spreading and untraceable. */
public final class Virus {
	public enum Module {
		SHOCK(Script.SHORT_CIRCUIT), POISON(Script.CONTAGION), FIRE(Script.OVERHEAT), BLIND(Script.AMNESIA),
		NOISE(Script.DISTRACTION), SPREAD(null), STEALTH(null);

		public final Script effect;

		Module(Script effect) {
			this.effect = effect;
		}

		public int bit() {
			return 1 << ordinal();
		}

		public int ram() {
			return effect == null ? 3 : effect == Script.AMNESIA ? 6 : effect.ram - 1;
		}
	}

	public static boolean valid(int mask) {
		long effects = modules(mask).stream().filter(module -> module.effect != null).count();
		return mask >= 0 && mask < 1 << Module.values().length && effects >= 1 && effects <= 3;
	}

	public static List<Module> modules(int mask) {
		List<Module> found = new ArrayList<>();
		for (Module module : Module.values()) {
			if ((mask & module.bit()) != 0) {
				found.add(module);
			}
		}
		return found;
	}
}
