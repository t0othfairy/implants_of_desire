package com.toothfairy.implantsofdesire;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/** Server side of cyberdecks: memory, installed scripts and uploads. The client is never trusted. */
public final class Hacking {
	static final String AUGMENTED = "implants_of_desire.augmented";
	private static final double RANGE = 40.0;
	private static final float RAM_PER_TICK = 0.5F / 20.0F;

	private static final class State {
		float ram = -1;
		int shownRam = -1;
		int shownMax = -1;
		Script script;
		int target;
		int left;
	}

	private static final Map<UUID, State> STATES = new HashMap<>();
	/** Installed scripts per deck id. */
	private static AttachmentType<Map<String, List<String>>> installed;

	static void register() {
		installed = AttachmentRegistry.<Map<String, List<String>>>builder()
				.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()))
				.copyOnDeath()
				.buildAndRegister(ImplantsOfDesire.id("scripts"));
		PayloadTypeRegistry.playS2C().register(Network.DeckState.TYPE, Network.DeckState.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.Hack.TYPE, Network.Hack.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.DeckEdit.TYPE, Network.DeckEdit.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.Hack.TYPE, (payload, context) -> start(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(Network.DeckEdit.TYPE, (payload, context) -> edit(context.player(), payload));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Hacking::tick));
	}

	private static Deck deck(ServerPlayer player) {
		return Deck.of(ImplantLogic.get(player).slots());
	}

	private static List<String> scripts(ServerPlayer player, Deck deck) {
		return player.getAttachedOrElse(installed, Map.of()).getOrDefault(deck.id, deck.preinstalled);
	}

	private static void save(ServerPlayer player, Deck deck, List<String> scripts) {
		Map<String, List<String>> copy = new HashMap<>(player.getAttachedOrElse(installed, Map.of()));
		copy.put(deck.id, List.copyOf(scripts));
		player.setAttached(installed, copy);
		STATES.computeIfAbsent(player.getUUID(), id -> new State()).shownMax = -1;
	}

	private static void send(ServerPlayer player, State state) {
		Deck deck = deck(player);
		ServerPlayNetworking.send(player, new Network.DeckState((int) Math.max(0, state.ram), deck == null ? 0 : deck.ram,
				deck == null ? List.of() : scripts(player, deck), state.script == null ? 0 : state.left,
				state.script == null ? 0 : state.script.uploadTicks));
	}

	private static void tick(ServerPlayer player) {
		State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
		Deck deck = deck(player);
		int max = deck == null ? 0 : deck.ram;
		if (deck != null) {
			state.ram = state.ram < 0 ? max : Math.min(max, state.ram + RAM_PER_TICK);
		}
		if (state.script != null && --state.left <= 0) {
			finish(player, state);
		}
		if (player.tickCount % 10 == 0 && deck != null) {
			List<Integer> found = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
					player.getBoundingBox().inflate(RANGE), entity -> entity != player && hackable(entity))
					.stream().map(Entity::getId).toList();
			ServerPlayNetworking.send(player, new Network.Targets(found));
		}
		if ((int) Math.max(0, state.ram) != state.shownRam || max != state.shownMax) {
			state.shownRam = (int) Math.max(0, state.ram);
			state.shownMax = max;
			send(player, state);
		}
	}

	private static LivingEntity target(ServerPlayer player, int id) {
		Entity entity = player.serverLevel().getEntity(id);
		return entity instanceof LivingEntity living && living != player && living.isAlive()
				&& player.distanceTo(living) <= RANGE && player.hasLineOfSight(living) ? living : null;
	}

	/** Only what has implants can be hacked. */
	private static boolean hackable(LivingEntity entity) {
		return entity instanceof ServerPlayer player
				? ImplantLogic.get(player).slots().stream().anyMatch(slot -> !slot.isEmpty())
				: entity.getTags().contains(AUGMENTED);
	}

	private static void start(ServerPlayer player, Network.Hack request) {
		Deck deck = deck(player);
		Script script = Script.byId(request.script());
		State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
		if (deck == null || script == null || state.script != null || player.isSpectator()
				|| deck.tier < script.tier || !scripts(player, deck).contains(script.id())) {
			return;
		}
		LivingEntity target = target(player, request.target());
		if (target == null || !hackable(target)) {
			tell(player, "hack_failed");
			return;
		}
		int implants = target instanceof ServerPlayer other
				? (int) ImplantLogic.get(other).slots().stream().filter(slot -> !slot.isEmpty()).count() : 0;
		int cost = script.cost(target.getMaxHealth(), implants);
		if (state.ram < cost) {
			tell(player, "hack_ram");
			return;
		}
		state.ram -= cost;
		state.script = script;
		state.target = target.getId();
		state.left = script.uploadTicks;
		// The victim notices the intrusion while the script is still uploading.
		if (target instanceof ServerPlayer victim) {
			victim.displayClientMessage(Component.translatable("message.implants_of_desire.hack_detected",
					player.getName()).withStyle(ChatFormatting.RED), true);
		}
		send(player, state);
	}

	private static void finish(ServerPlayer player, State state) {
		Script script = state.script;
		state.script = null;
		LivingEntity target = target(player, state.target);
		if (target == null || deck(player) == null) {
			tell(player, "hack_failed");
		} else {
			switch (script) {
				case OVERHEAT -> {
					target.igniteForSeconds(5.0F);
					target.hurt(player.damageSources().indirectMagic(player, player), 2.0F);
				}
				case SHORT_CIRCUIT -> target.hurt(player.damageSources().indirectMagic(player, player), 7.0F);
				case REBOOT_OPTICS -> {
					target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120), player);
					if (target instanceof Mob mob) {
						mob.setTarget(null);
					}
				}
				case CRIPPLE_MOVEMENT -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3), player);
				case SYNAPSE_BURNOUT -> target.hurt(player.damageSources().indirectMagic(player, player), 14.0F);
			}
			player.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.6F);
			tell(player, "hack_done");
		}
		send(player, state);
	}

	/** value is an inventory slot to install from, or the index of an installed script to take out. */
	private static void edit(ServerPlayer player, Network.DeckEdit request) {
		Deck deck = deck(player);
		if (deck == null) {
			return;
		}
		List<String> list = new ArrayList<>(scripts(player, deck));
		int value = request.value();
		if (request.install()) {
			if (value < 0 || value >= player.getInventory().getContainerSize()) {
				return;
			}
			ItemStack stack = player.getInventory().getItem(value);
			if (!(stack.getItem() instanceof ScriptItem item) || list.size() >= deck.slots
					|| deck.tier < item.script.tier || list.contains(item.script.id())) {
				return;
			}
			list.add(item.script.id());
			stack.shrink(1);
			save(player, deck, list);
		} else if (value >= 0 && value < list.size()) {
			String removed = list.remove(value);
			save(player, deck, list);
			BuiltInRegistries.ITEM.getOptional(ImplantsOfDesire.id("script_" + removed))
					.ifPresent(item -> player.getInventory().placeItemBackInInventory(new ItemStack(item)));
		}
	}

	private static void tell(ServerPlayer player, String key) {
		player.displayClientMessage(Component.translatable("message.implants_of_desire." + key), true);
	}
}
