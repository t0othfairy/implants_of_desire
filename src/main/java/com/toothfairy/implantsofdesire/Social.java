package com.toothfairy.implantsofdesire;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Server side of the active implants: camouflage and calls. */
public final class Social {
	public static final int TOGGLE_CAMO = 0;
	public static final int CALL = 1;
	public static final int ACCEPT = 2;
	public static final int HANG_UP = 3;

	static final Set<UUID> CAMO = new HashSet<>();
	private static final Map<UUID, Long> EYES = new HashMap<>();

	static Network.Social packet(ServerPlayer player) {
		Calls.Call call = Calls.get(player.getUUID());
		ServerPlayer other = call == null ? null : player.server.getPlayerList().getPlayer(call.other(player.getUUID()));
		return new Network.Social(player.getUUID(), CAMO.contains(player.getUUID()), Calls.state(player.getUUID()),
				EYES.getOrDefault(player.getUUID(), 0L), other == null ? "" : other.getGameProfile().getName());
	}

	static void sync(ServerPlayer player) {
		ImplantLogic.broadcast(player, packet(player));
	}

	static void eyes(ServerPlayer player, long mask) {
		EYES.put(player.getUUID(), mask);
		sync(player);
	}

	private static void tell(ServerPlayer player, String key) {
		player.displayClientMessage(Component.translatable("message.implants_of_desire." + key), true);
	}

	private static boolean has(ServerPlayer player, String implant) {
		return ImplantLogic.get(player).slots().contains(implant);
	}

	static void action(ServerPlayer player, Network.Use request) {
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		Calls.Call call = Calls.get(player.getUUID());
		switch (request.action()) {
			case TOGGLE_CAMO -> {
				if (CAMO.contains(player.getUUID())) {
					camoOff(player);
				} else if (has(player, ImplantLogic.CAMO)) {
					ImplantData data = ImplantLogic.get(player);
					if (data.heat() + 3.0F >= Stats.maxHeat(data.slots())) {
						tell(player, "overheat");
						return;
					}
					CAMO.add(player.getUUID());
					camoSound(player);
					sync(player);
				}
			}
			case CALL -> {
				ServerPlayer target = player.server.getPlayerList().getPlayer(request.target());
				if (!has(player, ImplantLogic.EYES)) {
					tell(player, "no_eyes");
				} else if (target == null || target == player || !has(target, ImplantLogic.EYES)) {
					tell(player, "target_no_eyes");
				} else if (call != null || Calls.get(target.getUUID()) != null) {
					tell(player, "busy");
				} else {
					Calls.start(player.getUUID(), target.getUUID());
					sync(player);
					sync(target);
					if (!FabricLoader.getInstance().isModLoaded("voicechat")
							&& !FabricLoader.getInstance().isModLoaded("plasmovoice")) {
						tell(player, "no_voice");
					}
				}
			}
			case ACCEPT -> {
				if (call != null && !call.active && call.callee.equals(player.getUUID())) {
					call.active = true;
					sync(player);
					ServerPlayer caller = player.server.getPlayerList().getPlayer(call.caller);
					if (caller != null) {
						sync(caller);
					}
				}
			}
			case HANG_UP -> {
				if (call != null) {
					end(player.server, call);
				}
			}
			default -> {
			}
		}
	}

	private static void end(MinecraftServer server, Calls.Call call) {
		Calls.end(call);
		for (UUID id : new UUID[] {call.caller, call.callee}) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null) {
				sync(player);
				tell(player, "ended");
			}
		}
	}

	private static void camoSound(ServerPlayer player) {
		player.level().playSound(null, player.blockPosition(), ImplantsOfDesire.CAMO_SOUND, SoundSource.PLAYERS, 0.8F, 1.0F);
	}

	static void camoOff(ServerPlayer player) {
		if (CAMO.remove(player.getUUID())) {
			ImplantData data = ImplantLogic.get(player);
			ImplantLogic.set(player, data.withHeat(data.heat(), 60 + player.getRandom().nextInt(61)));
			camoSound(player);
			sync(player);
		}
	}

	static void tick(MinecraftServer server) {
		for (Calls.Call call : Calls.all()) {
			ServerPlayer caller = server.getPlayerList().getPlayer(call.caller);
			ServerPlayer callee = server.getPlayerList().getPlayer(call.callee);
			if (caller == null || callee == null || !caller.isAlive() || !callee.isAlive()
					|| !has(caller, ImplantLogic.EYES) || !has(callee, ImplantLogic.EYES)
					|| !call.active && --call.ringTicks <= 0) {
				end(server, call);
			}
		}
	}

	static void forget(UUID player) {
		CAMO.remove(player);
		EYES.remove(player);
	}
}
