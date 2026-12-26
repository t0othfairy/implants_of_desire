package com.toothfairy.implantsofdesire;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Server side: installing implants, heat and implant effects. */
public final class ImplantLogic {
	public static final String SIXTH_SENSE = "sixth_sense_stimulator";
	public static final String RADIATOR = "radiator_plate";
	public static final String CAMO = "optical_camo";
	public static final String EYES = "cyber_eyes";
	public static final String ARCHON = "archon_accelerator";
	public static final String SILENT = "silent_panel";
	private static final float DODGE_HEAT = 4.0F;
	private static final float DODGE_CHANCE = 0.85F;
	private static final float PSYCHOSIS_FAIL_CHANCE = 0.05F;

	private static AttachmentType<ImplantData> data;
	/** One roll per projectile. */
	private static final Map<Entity, Roll> ROLLS = new WeakHashMap<>();

	private record Roll(UUID player, boolean dodged) {
	}

	static void register() {
		data = AttachmentRegistry.<ImplantData>builder()
				.persistent(ImplantData.CODEC)
				.copyOnDeath()
				.buildAndRegister(ImplantsOfDesire.id("data"));

		registerCommand();
		PayloadTypeRegistry.playS2C().register(Network.Social.TYPE, Network.Social.CODEC);
		PayloadTypeRegistry.playS2C().register(Network.Disrupt.TYPE, Network.Disrupt.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.Use.TYPE, Network.Use.CODEC);
		Archon.register();
		Hacking.register();
		Passives.register();
		Chips.register();
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Passives::tick));
		PayloadTypeRegistry.playS2C().register(Network.Cooldown.TYPE, Network.Cooldown.CODEC);
		PayloadTypeRegistry.playS2C().register(Network.Targets.TYPE, Network.Targets.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.CallEyes.TYPE, Network.CallEyes.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.CallEyes.TYPE, (payload, context) -> {
			Social.CALL_EYES.put(context.player().getUUID(), payload.mask());
			Social.sync(context.player());
		});
		PayloadTypeRegistry.playS2C().register(Network.Mirage.TYPE, Network.Mirage.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.Eyes.TYPE, Network.Eyes.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.Eyes.TYPE, (payload, context) -> {
			Social.EYES.put(context.player().getUUID(), payload.mask());
			Social.sync(context.player());
		});
		PayloadTypeRegistry.playS2C().register(Network.Deflect.TYPE, Network.Deflect.CODEC);
		PayloadTypeRegistry.playS2C().register(Network.Archon.TYPE, Network.Archon.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.Use.TYPE,
				(payload, context) -> Social.action(context.player(), payload));
		ServerTickEvents.END_SERVER_TICK.register(Archon::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Social.CAMO.remove(handler.player.getUUID());
			Social.PANELS.remove(handler.player.getUUID());
			Archon.stop(server, handler.player.getUUID());
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && taken > 0 && Social.CAMO.contains(player.getUUID())) {
				broadcast(player, new Network.Disrupt(player.getUUID()));
				// A hit sometimes knocks the camouflage out completely.
				if (player.getRandom().nextFloat() < 0.3F) {
					Social.camoOff(player);
				}
			}
		});
		PayloadTypeRegistry.playS2C().register(Network.State.TYPE, Network.State.CODEC);
		PayloadTypeRegistry.playS2C().register(Network.Dodge.TYPE, Network.Dodge.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.Install.TYPE, Network.Install.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.Install.TYPE,
				(payload, context) -> install(context.player(), payload));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayNetworking.send(handler.player, state(handler.player));
			ServerPlayNetworking.send(handler.player, Social.packet(handler.player));
		});
		EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
			if (entity instanceof ServerPlayer target) {
				ServerPlayNetworking.send(watcher, state(target));
				ServerPlayNetworking.send(watcher, Social.packet(target));
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
			ImplantData current = get(player);
			if (!alive) {
				player.setAttached(data, current.withHeat(0.0F, 0));
			}
			broadcast(player, state(player));
			Social.CAMO.remove(player.getUUID());
			Social.PANELS.remove(player.getUUID());
			Social.sync(player);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(ImplantLogic::cool));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player && amount > 0
						&& (tryDodge(player, source) || emergency(player, source, amount))));
	}

	/** /implants humanity <-100..100|reset> for testing, operators only. */
	private static void registerCommand() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(
				Commands.literal("implants").requires(source -> source.hasPermission(2))
						.then(Commands.literal("augment").then(Commands.argument("target", net.minecraft.commands.arguments.EntityArgument.entity())
							.executes(c -> {
								var target = net.minecraft.commands.arguments.EntityArgument.getEntity(c, "target");
								if (!target.removeTag(Hacking.AUGMENTED)) {
									target.addTag(Hacking.AUGMENTED);
								}
								return 1;
							})))
						.then(Commands.literal("mirage").executes(c -> {
							ServerPlayNetworking.send(c.getSource().getPlayerOrException(), Network.Mirage.INSTANCE);
							return 1;
						}))
						.then(Commands.literal("humanity")
								.then(Commands.argument("value", IntegerArgumentType.integer(-100, 100))
										.executes(context -> setHumanity(context.getSource().getPlayerOrException(),
												IntegerArgumentType.getInteger(context, "value"))))
								.then(Commands.literal("reset")
										.executes(context -> setHumanity(context.getSource().getPlayerOrException(), ImplantData.NO_OVERRIDE))))));
	}

	private static int setHumanity(ServerPlayer player, int value) {
		player.setAttached(data, get(player).withHumanityOverride(value));
		broadcast(player, state(player));
		return 1;
	}

	static ImplantData get(ServerPlayer player) {
		return player.getAttachedOrElse(data, ImplantData.EMPTY);
	}

	static void set(ServerPlayer player, ImplantData value) {
		player.setAttached(data, value);
		broadcast(player, state(player));
	}

	private static Network.State state(ServerPlayer player) {
		ImplantData current = get(player);
		return new Network.State(player.getUUID(), current.slots(), current.heat(), current.humanity());
	}

	static void broadcast(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
	}

	private static void install(ServerPlayer player, Network.Install request) {
		int slot = request.slot();
		if (slot < 0 || slot >= PartType.TOTAL
				|| !player.level().getBlockState(request.chair()).is(ImplantsOfDesire.IMPLANT_CHAIR)
				|| player.distanceToSqr(request.chair().getCenter()) > 64.0) {
			return;
		}
		ImplantData current = get(player);
		if (request.inventorySlot() == -2) {
			// Cycle which side of a prosthetic is shown: both, right, left.
			String value = current.slot(slot);
			String id = ImplantData.idOf(value);
			if (!ImplantData.isProsthetic(id)) {
				return;
			}
			String next = value.equals(id) ? id + "@R" : value.endsWith("@R") ? id + "@L" : id;
			player.setAttached(data, current.withSlot(slot, next));
		} else if (request.inventorySlot() < 0) {
			ImplantItem item = ImplantsOfDesire.IMPLANTS.get(ImplantData.idOf(current.slot(slot)));
			if (item == null) {
				return;
			}
			player.setAttached(data, current.withSlot(slot, ""));
			player.getInventory().placeItemBackInInventory(new ItemStack(item));
		} else {
			if (request.inventorySlot() >= player.getInventory().getContainerSize() || !current.slot(slot).isEmpty()) {
				return;
			}
			ItemStack stack = player.getInventory().getItem(request.inventorySlot());
			if (!(stack.getItem() instanceof ImplantItem implant) || implant.part != PartType.ofSlot(slot)
					|| current.slots().stream().map(ImplantData::idOf).anyMatch(implant.implantId::equals)) {
				return;
			}
			if (implant.implantId.equals("gravity_feet")
					&& current.slots().stream().map(ImplantData::idOf).noneMatch(id -> id.endsWith("_legs"))) {
				player.displayClientMessage(Component.translatable("message.implants_of_desire.need_leg_prosthetics"), true);
				return;
			}
			player.setAttached(data, current.withSlot(slot, implant.implantId));
			stack.shrink(1);
		}
		player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
		broadcast(player, state(player));
	}

	private static void cool(ServerPlayer player) {
		ImplantData current = get(player);
		if (Movement.clinging(player)) {
			// The boots cost 2 heat a second while holding on, on top of the other active implants.
			float heat = Math.min(Stats.maxHeat(current.slots()), current.heat() + 2.0F / 20.0F);
			player.setAttached(data, current.withHeat(heat, Math.max(current.coolDelay(), 60)));
			if ((int) Math.ceil(heat) != (int) Math.ceil(current.heat())) {
				broadcast(player, state(player));
			}
			if (heat >= Stats.maxHeat(current.slots())) {
				Movement.boots(player, false);
			}
			current = get(player);
		}
		boolean camo = Social.CAMO.contains(player.getUUID());
		boolean silent = Social.PANELS.contains(player.getUUID());
		if (camo && !current.slots().contains(CAMO)) {
			Social.camoOff(player);
			return;
		}
		if (silent && !current.slots().contains(SILENT)) {
			Social.silentOff(player);
			return;
		}
		if (camo || silent) {
			// Camouflage costs 3 heat a second, the face panel 1 heat every 3 seconds.
			float gain = (camo ? 3.0F / 20.0F : 0.0F) + (silent ? 1.0F / 60.0F : 0.0F);
			float heat = Math.min(Stats.maxHeat(current.slots()), current.heat() + gain);
			player.setAttached(data, current.withHeat(heat, 0));
			if ((int) Math.ceil(heat) != (int) Math.ceil(current.heat())) {
				broadcast(player, state(player));
			}
			if (heat >= Stats.maxHeat(current.slots())) {
				player.displayClientMessage(Component.translatable(camo ? "message.implants_of_desire.overheat"
						: "message.implants_of_desire.silent_overheat"), true);
				Social.camoOff(player);
				Social.silentOff(player);
			}
			return;
		}
		if (Movement.clinging(player)) {
			return;
		}
		if (current.heat() <= 0.0F) {
			return;
		}
		if (current.coolDelay() > 0) {
			player.setAttached(data, current.withHeat(current.heat(), current.coolDelay() - 1));
			return;
		}
		float heat = Math.max(0.0F, Math.min(current.heat(), Stats.maxHeat(current.slots()))
				- Stats.coolingPerSecond(current.slots()) / 20.0F);
		player.setAttached(data, current.withHeat(heat, 0));
		if ((int) Math.ceil(heat) != (int) Math.ceil(current.heat())) {
			broadcast(player, state(player));
		}
	}

	/** A heavy blow from a creature starts the accelerator and does no damage. */
	private static boolean emergency(ServerPlayer player, DamageSource source, float amount) {
		if (amount <= 6.0F || source.getEntity() == null && source.getDirectEntity() == null
				|| player.isInvulnerableTo(source) || player.getAbilities().invulnerable || !Archon.activate(player)) {
			return false;
		}
		player.invulnerableTime = 20;
		return true;
	}

	private static boolean isRanged(DamageSource source) {
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			return false;
		}
		Entity direct = source.getDirectEntity();
		Entity attacker = source.getEntity();
		if (attacker instanceof LivingEntity shooter) {
			String mod = BuiltInRegistries.ITEM.getKey(shooter.getMainHandItem().getItem()).getNamespace();
			if (mod.equals("pointblank") || mod.equals("tacz")) {
				return true;
			}
		}
		return source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypes.INDIRECT_MAGIC)
				|| direct != null && attacker != null && direct != attacker;
	}

	public static boolean hasDodged(Player player, Entity projectile) {
		Roll roll = ROLLS.get(projectile);
		return roll != null && roll.dodged() && roll.player().equals(player.getUUID());
	}

	/** Called when a projectile is about to hit: true means it flies through. */
	public static boolean dodgeProjectile(ServerPlayer player, Projectile projectile) {
		return projectile.getOwner() != player && !player.isSpectator() && roll(player, projectile);
	}

	private static boolean tryDodge(ServerPlayer player, DamageSource source) {
		return isRanged(source) && !player.isInvulnerableTo(source) && roll(player, source.getDirectEntity());
	}

	private static boolean roll(ServerPlayer player, Entity projectile) {
		ImplantData current = get(player);
		if (!current.slots().contains(SIXTH_SENSE)) {
			return false;
		}
		Roll last = projectile == null ? null : ROLLS.get(projectile);
		if (last != null && last.player().equals(player.getUUID())) {
			return last.dodged();
		}
		// Right after a hit the game ignores damage anyway, and an overheated system does not respond.
		if (player.invulnerableTime > 10 || current.heat() + DODGE_HEAT > Stats.maxHeat(current.slots())) {
			return false;
		}
		boolean failed = current.humanity() <= Stats.PSYCHOSIS_HUMANITY
				&& player.getRandom().nextFloat() < PSYCHOSIS_FAIL_CHANCE;
		if (failed) {
			player.displayClientMessage(Component.translatable("message.implants_of_desire.psychosis_fail")
					.withStyle(ChatFormatting.DARK_RED), true);
		}
		boolean dodged = !failed && player.getRandom().nextFloat() < DODGE_CHANCE;
		if (projectile != null) {
			ROLLS.put(projectile, new Roll(player.getUUID(), dodged));
		}
		if (dodged) {
			int delay = 60 + player.getRandom().nextInt(61);
			player.setAttached(data, current.withHeat(current.heat() + DODGE_HEAT, delay));
			broadcast(player, state(player));
			broadcast(player, new Network.Dodge(player.getUUID()));
			player.level().playSound(null, player.blockPosition(), ImplantsOfDesire.DODGE_SOUND, SoundSource.PLAYERS, 0.8F, 1.0F);
		}
		return dodged;
	}
}
