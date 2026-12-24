package com.toothfairy.implantsofdesire;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Implants that only change the body's numbers. */
final class Passives {
	/** The speed rolled when the accelerator kicked in. */
	private static final Map<ServerPlayer, Double> ROLLS = new WeakHashMap<>();

	/** When a charged leap started; its landing does not hurt. */
	private static final Map<ServerPlayer, Long> LEAPS = new WeakHashMap<>();
	private static final int SECOND_HEART_COOLDOWN = 6000;
	private static AttachmentType<Long> heartReady;

	/** Players whose system hit the limit and still smokes. */
	private static final Map<ServerPlayer, Boolean> OVERHEATED = new WeakHashMap<>();

	private static void overheat(ServerPlayer player) {
		ImplantData data = ImplantLogic.get(player);
		float max = Stats.maxHeat(data.slots());
		ServerLevel level = player.serverLevel();
		if (data.heat() >= max - 0.01F && OVERHEATED.put(player, true) == null) {
			level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_BURN, SoundSource.PLAYERS, 0.4F, 1.0F);
		}
		if (!OVERHEATED.containsKey(player)) {
			return;
		}
		if (data.heat() <= max - 5.0F || !player.isAlive() || player.isSpectator()) {
			OVERHEATED.remove(player);
		} else if (player.tickCount % 3 == 0) {
			// Count 0 turns the offsets into a velocity: the smoke rises like from a campfire.
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getRandomX(0.6), player.getY() + 1.2,
					player.getRandomZ(0.6), 0, 0.0, 0.07, 0.0, 1.0);
		}
	}

	static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Archon.sendCooldown(handler.player);
			long left = handler.player.getAttachedOrElse(heartReady, 0L) - server.overworld().getGameTime();
			if (left > 0) {
				ServerPlayNetworking.send(handler.player,
						new Network.Cooldown("second_heart", (int) left, SECOND_HEART_COOLDOWN));
			}
		});
		heartReady = AttachmentRegistry.<Long>builder().persistent(Codec.LONG).copyOnDeath()
				.buildAndRegister(ImplantsOfDesire.id("second_heart_ready"));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player && restart(player, source)));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(source.is(DamageTypes.FALL)
				&& entity instanceof ServerPlayer player && LEAPS.remove(player) != null));
		PayloadTypeRegistry.playC2S().register(Network.Jump.TYPE, Network.Jump.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.Jump.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			List<String> slots = ImplantLogic.get(player).slots();
			if (payload.kind() == Network.Jump.LEAP && slots.contains("reinforced_ankles")) {
				LEAPS.put(player, player.level().getGameTime());
				piston(player);
			} else if (payload.kind() == Network.Jump.DOUBLE && slots.contains("reinforced_tendons")) {
				player.resetFallDistance();
				piston(player);
			}
		});
	}

	private static void piston(ServerPlayer player) {
		player.level().playSound(null, player.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.25F, 1.4F);
	}

	/** The second heart. It cannot help against the void or /kill. */
	private static boolean restart(ServerPlayer player, DamageSource source) {
		long now = player.server.overworld().getGameTime();
		if (!ImplantLogic.get(player).slots().contains("second_heart") || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| player.getAttachedOrElse(heartReady, 0L) > now) {
			return false;
		}
		player.setAttached(heartReady, now + SECOND_HEART_COOLDOWN);
		player.setHealth(player.getMaxHealth());
		ServerPlayNetworking.send(player, new Network.Cooldown("second_heart", SECOND_HEART_COOLDOWN, SECOND_HEART_COOLDOWN));
		player.clearFire();
		player.invulnerableTime = 40;
		player.level().playSound(null, player.blockPosition(), ImplantsOfDesire.HEART_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
		player.displayClientMessage(Component.translatable("message.implants_of_desire.second_heart"), true);
		return true;
	}

	static void tick(ServerPlayer player) {
		overheat(player);
		List<String> slots = ImplantLogic.get(player).slots();
		double speed = 0.0;
		float low = player.getMaxHealth() * 0.25F;
		if (slots.contains("emergency_accelerator") && player.isAlive() && player.getHealth() < low) {
			// 5-29% when it starts, growing by up to 10% more as health runs out.
			double roll = ROLLS.computeIfAbsent(player, p -> 0.05 + p.getRandom().nextInt(25) / 100.0);
			speed = roll + 0.10 * (1.0 - player.getHealth() / low);
		} else {
			ROLLS.remove(player);
		}
		modify(player, Attributes.MOVEMENT_SPEED, "accelerator", speed,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		modify(player, Attributes.FALL_DAMAGE_MULTIPLIER, "joints", slots.contains("bionic_joints") ? -0.2 : 0.0,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		// 3 blocks are safe without implants.
		modify(player, Attributes.SAFE_FALL_DISTANCE, "tendons", slots.contains("reinforced_tendons") ? 2.0 : 0.0,
				AttributeModifier.Operation.ADD_VALUE);
		Long jumped = LEAPS.get(player);
		if (jumped != null && player.onGround() && player.level().getGameTime() - jumped > 10) {
			LEAPS.remove(player);
		}
		modify(player, Attributes.ARMOR, "bones", slots.contains("titanium_bones") ? 2.0 : 0.0,
				AttributeModifier.Operation.ADD_VALUE);
	}

	private static void modify(ServerPlayer player, Holder<Attribute> attribute, String name, double amount,
			AttributeModifier.Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		ResourceLocation id = ImplantsOfDesire.id(name);
		AttributeModifier current = instance.getModifier(id);
		if (amount == 0.0) {
			if (current != null) {
				instance.removeModifier(id);
			}
		} else if (current == null || Math.abs(current.amount() - amount) > 0.001) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
		}
	}
}
