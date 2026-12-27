package com.toothfairy.implantsofdesire;

/**
 * What a deck can run: a built in script, or a virus with the id "virus:mask:name".
 */
public record Program(String id, Script script, int mask, String name) {
	public static Program of(String id) {
		Script script = Script.byId(id);
		if (script != null) {
			return new Program(id, script, 0, "");
		}
		String[] parts = id.split(":", 3);
		if (parts.length == 3 && parts[0].equals("virus")) {
			try {
				int mask = Integer.parseInt(parts[1]);
				if (Virus.valid(mask)) {
					return new Program(id, null, mask, parts[2]);
				}
			} catch (NumberFormatException e) {
				return null;
			}
		}
		return null;
	}

	public static String virusId(int mask, String name) {
		return "virus:" + mask + ":" + name;
	}

	public int level() {
		if (script != null) {
			return script.level;
		}
		int level = Virus.modules(mask).stream().filter(m -> m.effect != null).mapToInt(m -> m.effect.level).max().orElse(1);
		boolean both = (mask & Virus.Module.SPREAD.bit()) != 0 && (mask & Virus.Module.STEALTH.bit()) != 0;
		return Math.min(5, level + (both ? 1 : 0));
	}

	public int ram() {
		return script != null ? script.ram : Virus.modules(mask).stream().mapToInt(Virus.Module::ram).sum();
	}

	public int uploadTicks() {
		return script != null ? script.uploadTicks : 20 + 20 * Virus.modules(mask).size();
	}

	public int cooldownTicks() {
		return script != null ? script.cooldownTicks : 200 + 100 * Virus.modules(mask).size();
	}

	public Script.Kind kind() {
		return script != null ? script.kind : Script.Kind.ENEMY;
	}

	public boolean undetectable() {
		return script != null ? script.undetectable : (mask & Virus.Module.STEALTH.bit()) != 0;
	}

	public int cost(float targetMaxHealth, int targetImplants) {
		return ram() + Math.min(4, (int) (Math.max(0.0F, targetMaxHealth - 20.0F) / 20.0F)) + targetImplants / 3;
	}
}
