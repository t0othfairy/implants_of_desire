package com.toothfairy.implantsofdesire;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

/** Server side of the radial menu and the camouflage. */
public final class Social {
	public static final int TOGGLE_CAMO = 0;
	public static final int ARCHON = 1;
	public static final int SILENT = 2;
	public static final int DEFLECT = 3;
	/** Mobs notice a camouflaged player only this close. */
	private static final double NOTICE_DISTANCE = 3.0;

	static final java.util.Map<UUID, Long> EYES = new java.util.HashMap<>();
	static final java.util.Map<UUID, Long> CALL_EYES = new java.util.HashMap<>();
	static final Set<UUID> CAMO = new HashSet<>();
	static final Set<UUID> PANELS = new HashSet<>();

	static Network.Social packet(ServerPlayer player) {
		return new Network.Social(player.getUUID(), CAMO.contains(player.getUUID()),
				PANELS.contains(player.getUUID()),
				EYES.getOrDefault(player.getUUID(), 0L),
				Calls.state(player.getUUID()), CALL_EYES.getOrDefault(player.getUUID(), 0L));
	}

	static void sync(ServerPlayer player) {
		ImplantLogic.broadcast(player, packet(player));
	}

	/** True if this attacker has no way of seeing the target yet. */
	public static boolean unnoticed(LivingEntity attacker, LivingEntity target) {
		if (Hacking.forgot(attacker, target)) {
			return true;
		}
		return attacker instanceof Mob mob && target instanceof ServerPlayer player && CAMO.contains(player.getUUID())
				&& mob.getTarget() != target && mob.distanceTo(target) > NOTICE_DISTANCE;
	}

	static void action(ServerPlayer player, Network.Use request) {
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		if (request.action() == ARCHON) {
			if (!Archon.activate(player)) {
				int wait = Archon.cooldownSeconds(player);
				player.displayClientMessage(wait > 0
						? Component.translatable("message.implants_of_desire.archon_cooldown", wait)
						: Component.translatable("message.implants_of_desire.archon_overheat"), true);
			}
		} else if (request.action() == DEFLECT) {
			Archon.deflect(player);
		} else if (request.action() == SILENT) {
			if (PANELS.contains(player.getUUID())) {
				silentOff(player);
				return;
			}
			ImplantData data = ImplantLogic.get(player);
			if (data.slots().contains(ImplantLogic.SILENT) && data.heat() + 1.0F < Stats.maxHeat(data.slots())) {
				PANELS.add(player.getUUID());
				camoSound(player);
				sync(player);
			}
		} else if (request.action() == TOGGLE_CAMO) {
			if (CAMO.contains(player.getUUID())) {
				camoOff(player);
				return;
			}
			ImplantData data = ImplantLogic.get(player);
			if (!data.slots().contains(ImplantLogic.CAMO)) {
				return;
			}
			if (data.heat() + 3.0F >= Stats.maxHeat(data.slots())) {
				player.displayClientMessage(Component.translatable("message.implants_of_desire.overheat"), true);
				return;
			}
			CAMO.add(player.getUUID());
			// Mobs that are not close lose track of the player.
			for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64.0),
					mob -> mob.getTarget() == player && mob.distanceTo(player) > NOTICE_DISTANCE)) {
				mob.setTarget(null);
				mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
			}
			camoSound(player);
			sync(player);
		}
	}

	private static void camoSound(ServerPlayer player) {
		player.level().playSound(null, player.blockPosition(), ImplantsOfDesire.CAMO_SOUND, SoundSource.PLAYERS, 0.8F, 1.0F);
	}

	static void silentOff(ServerPlayer player) {
		if (PANELS.remove(player.getUUID())) {
			ImplantData data = ImplantLogic.get(player);
			ImplantLogic.set(player, data.withHeat(data.heat(), 60 + player.getRandom().nextInt(61)));
			camoSound(player);
			sync(player);
		}
	}

	static void camoOff(ServerPlayer player) {
		if (CAMO.remove(player.getUUID())) {
			ImplantData data = ImplantLogic.get(player);
			ImplantLogic.set(player, data.withHeat(data.heat(), 60 + player.getRandom().nextInt(61)));
			camoSound(player);
			sync(player);
		}
	}
}
