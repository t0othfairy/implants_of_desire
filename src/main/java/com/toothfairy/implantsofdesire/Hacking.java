package com.toothfairy.implantsofdesire;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Server side of cyberdecks: memory, installed scripts, uploads and what scripts do. */
public final class Hacking {
	static final String AUGMENTED = "implants_of_desire.augmented";
	private static final double RANGE = 40.0;
	/** One unit of memory in five seconds. */
	private static final float RAM_PER_TICK = 0.2F / 20.0F;

	private static final class State {
		float ram = -1;
		String shown = "";
		Program script;
		int target;
		BlockPos pos = BlockPos.ZERO;
		int left;
		int total;
		int spent;
		final Map<String, Long> ready = new HashMap<>();
		long iceReady;
		long managerReady;
		long queryUntil;
		List<BlockPos> network = List.of();
	}

	/** A script that works for some time on a target. */
	private static final class Running {
		final Script script;
		final LivingEntity target;
		int ticks;
		float damage;

		Running(Script script, LivingEntity target, int ticks, float damage) {
			this.script = script;
			this.target = target;
			this.ticks = ticks;
			this.damage = damage;
		}
	}

	private record Trace(ServerPlayer hacker, LivingEntity target, long due) {
	}

	private record Blind(UUID hacker, long until) {
	}

	private static final Map<UUID, State> STATES = new HashMap<>();
	private static final List<Running> RUNNING = new ArrayList<>();
	private static final List<Trace> TRACES = new ArrayList<>();
	private static final Map<UUID, Blind> AMNESIA = new HashMap<>();
	private static final Set<UUID> FRIENDLY = new HashSet<>();
	private static AttachmentType<Map<String, List<String>>> installed;

	static void register() {
		installed = AttachmentRegistry.<Map<String, List<String>>>builder()
				.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()))
				.copyOnDeath()
				.buildAndRegister(ImplantsOfDesire.id("scripts_v2"));
		PayloadTypeRegistry.playS2C().register(Network.DeckState.TYPE, Network.DeckState.CODEC);
		PayloadTypeRegistry.playS2C().register(Network.Devices.TYPE, Network.Devices.CODEC);
		PayloadTypeRegistry.playS2C().register(Network.Effect.TYPE, Network.Effect.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.VirusCreate.TYPE, Network.VirusCreate.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.VirusCreate.TYPE, (payload, context) -> create(context.player(), payload));
		PayloadTypeRegistry.playC2S().register(Network.Hack.TYPE, Network.Hack.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.DeckEdit.TYPE, Network.DeckEdit.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.Hack.TYPE, (payload, context) -> start(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(Network.DeckEdit.TYPE, (payload, context) -> edit(context.player(), payload));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			STATES.remove(handler.player.getUUID());
			FRIENDLY.remove(handler.player.getUUID());
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			FRIENDLY.remove(entity.getUUID());
			AMNESIA.remove(entity.getUUID());
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			server.getPlayerList().getPlayers().forEach(Hacking::tick);
			effects();
		});
	}

	/** Used by the Security Craft sentry. */
	public static boolean isFriendly(LivingEntity entity) {
		return FRIENDLY.contains(entity.getUUID());
	}

	/** Is this attacker under amnesia towards the target? */
	public static boolean forgot(LivingEntity attacker, LivingEntity target) {
		Blind blind = AMNESIA.get(attacker.getUUID());
		return blind != null && blind.hacker().equals(target.getUUID()) && attacker.level().getGameTime() < blind.until();
	}

	/** A value between low and high that stays the same for one player and implant. */
	private static float roll(ServerPlayer player, String implant, float low, float high) {
		return low + (high - low) * new java.util.Random(player.getUUID().hashCode() * 31L + implant.hashCode()).nextFloat();
	}

	private static List<String> implants(ServerPlayer player) {
		return ImplantLogic.get(player).slots();
	}

	private static Deck deck(ServerPlayer player) {
		return Deck.of(implants(player));
	}

	private static int maxRam(ServerPlayer player, Deck deck) {
		List<String> slots = implants(player);
		int ram = deck.ram;
		if (slots.contains("extra_ram")) {
			ram += Math.round(roll(player, "extra_ram", 1, 2));
		}
		if (slots.contains("black_ice")) {
			ram += Math.round(roll(player, "black_ice", 1, 2));
		}
		return ram + (slots.contains("megadisk") ? 4 : 0) + (slots.contains("memory_manager") ? 2 : 0);
	}

	private static List<String> scripts(ServerPlayer player, Deck deck) {
		return player.getAttachedOrElse(installed, Map.of()).getOrDefault(deck.id, List.of());
	}

	private static void save(ServerPlayer player, Deck deck, List<String> scripts) {
		Map<String, List<String>> copy = new HashMap<>(player.getAttachedOrElse(installed, Map.of()));
		copy.put(deck.id, List.copyOf(scripts));
		player.setAttached(installed, copy);
		state(player).shown = "";
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new State());
	}

	/** Sends the deck's state when something the player sees has changed. */
	private static void send(ServerPlayer player, State state) {
		Deck deck = deck(player);
		List<String> scripts = deck == null ? List.of() : scripts(player, deck);
		long now = player.server.overworld().getGameTime();
		List<Integer> cooldowns = scripts.stream()
				.map(id -> (int) Math.max(0, state.ready.getOrDefault(id, 0L) - now)).toList();
		int max = deck == null ? 0 : maxRam(player, deck);
		String key = (int) Math.max(0, state.ram) + "/" + max + scripts + (state.script == null)
				+ cooldowns.stream().map(ticks -> (ticks + 19) / 20).toList();
		if (!key.equals(state.shown)) {
			state.shown = key;
			ServerPlayNetworking.send(player, new Network.DeckState((int) Math.max(0, state.ram), max, scripts,
					state.script == null ? 0 : state.left, state.script == null ? 0 : state.total, cooldowns));
		}
	}

	private static void tick(ServerPlayer player) {
		State state = state(player);
		Deck deck = deck(player);
		long now = player.server.overworld().getGameTime();
		if (deck == null) {
			FRIENDLY.remove(player.getUUID());
			state.script = null;
		} else {
			int max = maxRam(player, deck);
			float regen = RAM_PER_TICK + (implants(player).contains("extra_ram") ? roll(player, "extra_ram", 0.05F, 0.2F) / 20.0F : 0);
			state.ram = state.ram < 0 ? max : Math.min(max, state.ram + regen);
			if (implants(player).contains("memory_manager") && state.ram <= max * 0.2F && now >= state.managerReady) {
				state.ram += max * roll(player, "memory_manager", 0.20F, 0.23F);
				state.managerReady = now + 1600;
				ServerPlayNetworking.send(player, new Network.Cooldown("memory_manager", 1600, 1600));
			}
			if (player.tickCount % 10 == 0) {
				network(player, state);
			}
		}
		if (state.script != null && --state.left <= 0) {
			finish(player, state);
		}
		send(player, state);
	}

	/** Tells the client what it may hack right now. */
	private static void network(ServerPlayer player, State state) {
		List<Integer> targets = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
				player.getCamera().getBoundingBox().inflate(RANGE), entity -> entity != player && hackable(entity))
				.stream().map(Entity::getId).toList();
		ServerPlayNetworking.send(player, new Network.Targets(targets));
		state.network = LocalNetwork.around(player.serverLevel(), player.getCamera().blockPosition());
		ServerPlayNetworking.send(player, new Network.Devices(state.network.stream().map(BlockPos::asLong).toList()));
	}

	/** Only what has implants can be hacked. */
	private static boolean hackable(LivingEntity entity) {
		return entity instanceof ServerPlayer player
				? !player.isSpectator() && implants(player).stream().anyMatch(slot -> !slot.isEmpty())
				: entity.getTags().contains(AUGMENTED);
	}

	/** Seen from where the player is looking: their own eyes or a camera. */
	private static LivingEntity target(ServerPlayer player, State state, int id) {
		Entity entity = player.serverLevel().getEntity(id);
		if (!(entity instanceof LivingEntity living) || living == player || !living.isAlive() || !hackable(living)) {
			return null;
		}
		Entity camera = player.getCamera();
		if (camera.distanceTo(living) > RANGE) {
			return null;
		}
		boolean query = player.server.overworld().getGameTime() < state.queryUntil;
		Vec3 from = camera.getEyePosition();
		boolean visible = player.serverLevel().clip(new net.minecraft.world.level.ClipContext(from, living.getEyePosition(),
				net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player))
				.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
		return query || visible ? living : null;
	}

	private static void start(ServerPlayer player, Network.Hack request) {
		Deck deck = deck(player);
		Program script = Program.of(request.script());
		State state = state(player);
		long now = player.server.overworld().getGameTime();
		if (deck == null || script == null || state.script != null || player.isSpectator() || deck.level < script.level()
				|| !scripts(player, deck).contains(script.id()) || now < state.ready.getOrDefault(script.id(), 0L)) {
			return;
		}
		LivingEntity target = null;
		BlockPos pos = BlockPos.of(request.pos());
		if (script.kind() == Script.Kind.ENEMY) {
			target = target(player, state, request.target());
			if (target == null) {
				tell(player, "hack_failed");
				return;
			}
		} else if (script.kind() == Script.Kind.DEVICE && !state.network.contains(pos)) {
			tell(player, "hack_failed");
			return;
		}
		int augments = target instanceof ServerPlayer other
				? (int) implants(other).stream().filter(slot -> !slot.isEmpty()).count() : 0;
		int cost = script.cost(target == null ? 20.0F : target.getMaxHealth(), augments);
		if (state.ram < cost) {
			tell(player, "hack_ram");
			return;
		}
		state.ram -= cost;
		state.spent = cost;
		state.script = script;
		state.target = request.target();
		state.pos = pos;
		float speed = implants(player).contains("megadisk") ? 0.8F : 1.0F;
		state.total = state.left = Math.max(1, Math.round(script.uploadTicks() * speed));
		state.ready.put(script.id(), now + state.total + script.cooldownTicks());
		if (target != null && !script.undetectable()) {
			// The victim can trace the sender 25 seconds after the upload began.
			TRACES.add(new Trace(player, target, now + 500));
			if (target instanceof ServerPlayer victim) {
				victim.displayClientMessage(Component.translatable("message.implants_of_desire.hack_detected",
						Component.literal("???")).withStyle(ChatFormatting.RED), true);
			}
		}
	}

	private static void finish(ServerPlayer player, State state) {
		Program script = state.script;
		state.script = null;
		if (script.kind() == Script.Kind.SELF) {
			if (script.script() == Script.FRIENDLY_MODE) {
				FRIENDLY.add(player.getUUID());
				tell(player, "friendly");
			} else {
				state.queryUntil = player.server.overworld().getGameTime() + 240;
				ServerPlayNetworking.send(player, new Network.Effect(Network.Effect.QUERY, 0, 240));
				tell(player, "hack_done");
			}
			return;
		}
		if (script.kind() == Script.Kind.DEVICE) {
			tell(player, camera(player, state.pos) ? "hack_done" : "no_camera");
			return;
		}
		LivingEntity target = target(player, state, state.target);
		if (target == null) {
			tell(player, "hack_failed");
			return;
		}
		if (script.script() != null) {
			apply(player, script.script(), target, state.spent);
		} else if (!ice(player, target)) {
			infect(player, script, target, state.spent);
		}
		player.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.6F);
	}

	/** Mounts a Security Craft camera through the block's own method. */
	private static boolean camera(ServerPlayer player, BlockPos pos) {
		Object block = player.serverLevel().getBlockState(pos).getBlock();
		for (java.lang.reflect.Method method : block.getClass().getMethods()) {
			if (method.getName().equals("mountCamera") && method.getParameterCount() == 3) {
				try {
					method.invoke(block, player.serverLevel(), pos, player);
					return true;
				} catch (ReflectiveOperationException | RuntimeException e) {
					ImplantsOfDesire.LOGGER.warn("Cannot mount camera", e);
				}
			}
		}
		return false;
	}

	/** ICE swallows one incoming script and then recharges. */
	private static boolean ice(ServerPlayer player, LivingEntity target) {
		if (!(target instanceof ServerPlayer victim) || !implants(victim).contains("black_ice")) {
			return false;
		}
		State state = state(victim);
		long now = victim.server.overworld().getGameTime();
		if (now < state.iceReady) {
			return false;
		}
		state.iceReady = now + 900;
		ServerPlayNetworking.send(victim, new Network.Cooldown("black_ice", 900, 900));
		tell(victim, "ice");
		tell(player, "blocked");
		return true;
	}

	/** Up to two more hackable creatures near the first; never the sender. */
	private static List<LivingEntity> spread(ServerPlayer player, LivingEntity from, double radius) {
		return from.level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(radius),
				entity -> entity != from && entity != player && entity.isAlive() && hackable(entity)
						&& entity.distanceTo(from) <= radius).stream().limit(2).toList();
	}

	/** Runs every effect of a virus, on one victim or, if it spreads, on up to three. */
	private static void infect(ServerPlayer player, Program virus, LivingEntity target, int spent) {
		List<LivingEntity> victims = new ArrayList<>(List.of(target));
		if ((virus.mask() & Virus.Module.SPREAD.bit()) != 0) {
			victims.addAll(spread(player, target, 8.0));
		}
		for (LivingEntity victim : victims) {
			for (Virus.Module module : Virus.modules(virus.mask())) {
				if (module == Virus.Module.POISON) {
					victim.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0), player);
				} else if (module.effect != null) {
					apply(player, module.effect, victim, spent);
				}
			}
		}
		tell(player, "hack_done");
	}

	private static void create(ServerPlayer player, Network.VirusCreate request) {
		String name = request.name().replace(":", "").trim();
		if (name.isEmpty() || name.length() > 20 || !Virus.valid(request.mask())) {
			return;
		}
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).is(BuiltInRegistries.ITEM.get(ImplantsOfDesire.id("blank_script")))) {
				inventory.getItem(i).shrink(1);
				inventory.placeItemBackInInventory(VirusItem.of(ImplantsOfDesire.VIRUS, Program.virusId(request.mask(), name)));
				tell(player, "virus_made");
				return;
			}
		}
		tell(player, "need_blank");
	}

	private static void apply(ServerPlayer player, Script script, LivingEntity target, int spent) {
		if (ice(player, target)) {
			return;
		}
		tell(player, "hack_done");
		switch (script) {
			case SHORT_CIRCUIT -> RUNNING.add(new Running(script, target, 80, 1.0F));
			case CONTAGION -> {
				List<LivingEntity> victims = new ArrayList<>(List.of(target));
				victims.addAll(spread(player, target, 8.0));
				for (LivingEntity victim : victims) {
					if (victim != target && ice(player, victim)) {
						continue;
					}
					// A second dose makes it stronger, no further.
					int level = victim.hasEffect(MobEffects.POISON) ? 1 : 0;
					victim.addEffect(new MobEffectInstance(MobEffects.POISON, 120, level), player);
				}
			}
			case OVERHEAT -> {
				target.igniteForSeconds(2.0F);
				RUNNING.add(new Running(script, target, 40, 1.0F));
			}
			case SYNAPSE_MELT -> {
				float total = 10.0F * (1.0F + Math.min(1.5F, spent * 0.1F));
				RUNNING.add(new Running(script, target, (int) Math.ceil(total / 2.0F) * 20, 2.0F));
			}
			case MIND_DESTRUCTION -> {
				List<LivingEntity> victims = new ArrayList<>(List.of(target));
				victims.addAll(spread(player, target, 10.0));
				for (LivingEntity victim : victims) {
					if (victim == target || !ice(player, victim)) {
						victim.invulnerableTime = 0;
						victim.hurt(player.damageSources().indirectMagic(player, player), 1000.0F);
					}
				}
			}
			case CYBERPSYCHOSIS -> {
				if (target instanceof ServerPlayer victim) {
					ServerPlayNetworking.send(victim, new Network.Effect(Network.Effect.PSYCHOSIS, 0, 400));
				} else if (target instanceof Mob mob) {
					// A creature in psychosis attacks whoever is nearest.
					target.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(16.0),
							other -> other != target && other != player && other.isAlive()).stream()
							.min(java.util.Comparator.comparingDouble(target::distanceTo)).ifPresent(mob::setTarget);
				}
			}
			case AMNESIA -> {
				AMNESIA.put(target.getUUID(), new Blind(player.getUUID(), target.level().getGameTime() + 180));
				if (target instanceof ServerPlayer victim) {
					ServerPlayNetworking.send(victim, new Network.Effect(Network.Effect.HIDE, player.getId(), 180));
				} else if (target instanceof Mob mob) {
					mob.setTarget(null);
					mob.setLastHurtByMob(null);
					mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
				}
			}
			case DISTRACTION -> distract(target);
			default -> {
			}
		}
	}

	private static void distract(LivingEntity target) {
		SoundEvent[] sounds = {SoundEvents.ZOMBIE_AMBIENT, SoundEvents.SKELETON_AMBIENT, SoundEvents.CREEPER_PRIMED,
				SoundEvents.SPIDER_AMBIENT, SoundEvents.ENDERMAN_SCREAM};
		SoundEvent sound = sounds[target.getRandom().nextInt(sounds.length)];
		Vec3 behind = target.position().subtract(Vec3.directionFromRotation(0, target.getYHeadRot()).scale(4.0));
		if (target instanceof ServerPlayer victim) {
			// Only the victim hears it.
			victim.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
					SoundSource.HOSTILE, behind.x, behind.y, behind.z, 1.0F, 1.0F, target.getRandom().nextLong()));
		} else if (target instanceof Mob mob) {
			mob.setTarget(null);
			mob.getNavigation().moveTo(behind.x, behind.y, behind.z, 1.0);
			mob.getLookControl().setLookAt(behind.x, behind.y + 1.5, behind.z);
		}
	}

	private static void effects() {
		for (Iterator<Running> it = RUNNING.iterator(); it.hasNext();) {
			Running running = it.next();
			LivingEntity target = running.target;
			if (!target.isAlive() || target.isRemoved() || running.ticks-- <= 0) {
				it.remove();
				continue;
			}
			ServerLevel level = (ServerLevel) target.level();
			if (running.script == Script.SHORT_CIRCUIT && running.ticks % 4 == 0) {
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.6,
						target.getZ(), 8, 0.3, 0.5, 0.3, 0.1);
			}
			if (running.script == Script.OVERHEAT && target instanceof ServerPlayer victim) {
				// 20 heat a second on the victim's implants.
				ImplantData data = ImplantLogic.get(victim);
				ImplantLogic.set(victim, data.withHeat(Math.min(Stats.maxHeat(data.slots()), data.heat() + 1.0F), 80));
			}
			if (running.ticks % 20 == 0) {
				target.invulnerableTime = 0;
				// Plain magic has no attacker, so it pushes nobody back.
				target.hurt(target.damageSources().magic(), running.damage);
				if (running.script == Script.SHORT_CIRCUIT) {
					level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.2F, 2.0F);
					if (target instanceof ServerPlayer victim) {
						ServerPlayNetworking.send(victim, new Network.Effect(Network.Effect.GLITCH, 0, 0));
					}
				}
			}
		}
		TRACES.removeIf(trace -> {
			if (!trace.target().isAlive() || trace.hacker().isRemoved()) {
				return true;
			}
			if (trace.hacker().server.overworld().getGameTime() < trace.due()) {
				return false;
			}
			if (trace.target() instanceof ServerPlayer victim) {
				ServerPlayNetworking.send(victim, new Network.Effect(Network.Effect.REVEAL, trace.hacker().getId(), 200));
			} else if (trace.target() instanceof Mob mob) {
				mob.setTarget(trace.hacker());
			}
			return true;
		});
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
			Program program = stack.getItem() instanceof ScriptItem item ? Program.of(item.script.id())
					: stack.getItem() instanceof VirusItem ? VirusItem.program(stack) : null;
			if (program == null || list.size() >= deck.slots || deck.level < program.level() || list.contains(program.id())) {
				return;
			}
			list.add(program.id());
			stack.shrink(1);
			save(player, deck, list);
		} else if (value >= 0 && value < list.size()) {
			String removed = list.remove(value);
			save(player, deck, list);
			if (removed.equals(Script.FRIENDLY_MODE.id())) {
				FRIENDLY.remove(player.getUUID());
			}
			Program program = Program.of(removed);
			if (program != null && program.script() == null) {
				player.getInventory().placeItemBackInInventory(VirusItem.of(ImplantsOfDesire.VIRUS, removed));
			} else {
				BuiltInRegistries.ITEM.getOptional(ImplantsOfDesire.id("script_" + removed))
						.ifPresent(item -> player.getInventory().placeItemBackInInventory(new ItemStack(item)));
			}
		}
	}

	private static void tell(ServerPlayer player, String key) {
		player.displayClientMessage(Component.translatable("message.implants_of_desire." + key), true);
	}
}
