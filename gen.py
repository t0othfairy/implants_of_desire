import json,pathlib,shutil
P=pathlib.Path; ID='implants_of_desire'
def w(f,s): p=P(f); p.parent.mkdir(parents=True,exist_ok=True); p.write_text(s)
def j(f,o): w(f,json.dumps(o,ensure_ascii=False,indent=2)+'\n')
def sub(f,a,b):
    s=P(f).read_text(); assert a in s,(f,a); P(f).write_text(s.replace(a,b,1))
sub('gradle.properties','version=0.2.0','version=0.3.0')
A=f'src/main/resources/assets/{ID}'; U='/mnt/user-data/uploads/'
shutil.copy(U+'Радиаторная_пластина.png',A+'/textures/item/radiator_plate.png')
shutil.copy(U+'Радиатор_body_layer.png',A+'/textures/implant/radiator_plate.png')
j(A+'/models/item/radiator_plate.json',{"parent":"minecraft:item/generated","textures":{"layer0":f"{ID}:item/radiator_plate"}})
keys=[f"item.{ID}.radiator_plate",f"tooltip.{ID}.radiator_plate",f"tooltip.{ID}.sixth_sense_stimulator",f"tooltip.{ID}.humanity",f"hud.{ID}.humanity",f"message.{ID}.failure",f"itemGroup.{ID}.implants",f"itemGroup.{ID}.blocks",f"button.{ID}.eyes",f"screen.{ID}.eyes",f"button.{ID}.incoming",f"button.{ID}.outgoing",f"button.{ID}.active",f"button.{ID}.clear"]
for lang,v in [('ru_ru',["Радиаторная пластина","Сброс тепла 4/с вместо 2/с, максимум тепла 110","85% шанс уклониться от дистанционного урона. Нагрев +4","Человечность: −%s","Человечность","Отказ импланта: %s","Импланты","Блоки Implants of Desire","Глаза","Отметьте пиксели глаз","Входящий","Исходящий","Разговор","Очистить"]),('en_us',["Radiator Plate","Cooling 4/s instead of 2/s, maximum heat 110","85% chance to dodge ranged damage. Heat +4","Humanity: −%s","Humanity","Implant failure: %s","Implants","Implants of Desire blocks","Eyes","Mark your eye pixels","Incoming","Outgoing","Active","Clear"])]:
    f=f'{A}/lang/{lang}.json'; d=json.load(open(f)); d.update(dict(zip(keys,v))); j(f,d)
j(f'src/main/resources/{ID}.mixins.json',{"required":True,"package":"com.toothfairy.implantsofdesire.mixin","compatibilityLevel":"JAVA_21","mixins":["ProjectileMixin"],"injectors":{"defaultRequire":1}})
m=json.load(open('src/main/resources/fabric.mod.json'))
m['mixins']=[f"{ID}.mixins.json",{"config":f"{ID}.client.mixins.json","environment":"client"}]
m['suggests']={"entity_texture_features":"*","entity_model_features":"*"}
j('src/main/resources/fabric.mod.json',m)
J='src/main/java/com/toothfairy/implantsofdesire'; C=J+'/client'; H='package com.toothfairy.implantsofdesire'

f=J+'/ImplantItem.java'
sub(f,'public ImplantItem(String implantId, int level, PartType part) {','''public final int humanity;

	public ImplantItem(String implantId, int level, PartType part, int humanity) {''')
sub(f,'this.part = part;','this.part = part;\n		this.humanity = humanity;')
sub(f,'Component.translatable("part.implants_of_desire." + part.name().toLowerCase(Locale.ROOT))));','''Component.translatable("part.implants_of_desire." + part.name().toLowerCase(Locale.ROOT)))
				.withStyle(ChatFormatting.DARK_GRAY));
		lines.add(Component.translatable("tooltip.implants_of_desire.humanity", humanity).withStyle(ChatFormatting.DARK_GRAY));''')
sub(f,'lines.add(Component.translatable("tooltip.implants_of_desire." + implantId));','lines.add(Component.translatable("tooltip.implants_of_desire." + implantId).withStyle(ChatFormatting.DARK_GRAY));')
sub(f,'import java.util.Locale;','import java.util.Locale;\nimport net.minecraft.ChatFormatting;')

f=J+'/ImplantsOfDesire.java'
s=P(f).read_text()
a=s.index('		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)'); b=s.index('		ImplantLogic.register();')
s=s[:a]+'''		IMPLANTS.forEach((name, implant) -> Registry.register(BuiltInRegistries.ITEM, id(name), implant));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("implants"), FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.implants_of_desire.implants"))
				.icon(() -> new ItemStack(SIXTH_SENSE))
				.displayItems((parameters, output) -> IMPLANTS.values().forEach(output::accept))
				.build());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("blocks"), FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.implants_of_desire.blocks"))
				.icon(() -> new ItemStack(item))
				.displayItems((parameters, output) -> output.accept(item))
				.build());
'''+s[b:]
a=s.index('	public static final ImplantItem SIXTH_SENSE'); b=s.index('	public static ResourceLocation id(')
s=s[:a]+'''	public static final ImplantItem SIXTH_SENSE =
			new ImplantItem(ImplantLogic.SIXTH_SENSE, 4, PartType.NERVOUS_SYSTEM, 20);
	public static final ImplantItem RADIATOR =
			new ImplantItem(ImplantLogic.RADIATOR, 2, PartType.SKIN, 6);

	public static final Map<String, ImplantItem> IMPLANTS =
			Map.of(SIXTH_SENSE.implantId, SIXTH_SENSE, RADIATOR.implantId, RADIATOR);

	/** Client side: should projectiles visually pass through this player. */
	public static BiPredicate<Player, Entity> clientPassThrough = (player, projectile) -> false;

'''+s[b:]
s=s.replace('import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;','import java.util.function.BiPredicate;\nimport net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;\nimport net.minecraft.network.chat.Component;\nimport net.minecraft.world.entity.Entity;\nimport net.minecraft.world.entity.player.Player;\nimport net.minecraft.world.item.ItemStack;').replace('import net.minecraft.world.item.CreativeModeTabs;\n','')
P(f).write_text(s)

f=J+'/ImplantData.java'
sub(f,'int coolDelay) {','int coolDelay, int humanityOverride) {')
sub(f,'0.0F, 0);','0.0F, 0, -1);')
sub(f,'Codec.INT.fieldOf("cool_delay").forGetter(ImplantData::coolDelay)','''Codec.INT.fieldOf("cool_delay").forGetter(ImplantData::coolDelay),
			Codec.INT.optionalFieldOf("humanity_override", -1).forGetter(ImplantData::humanityOverride)''')
sub(f,'return new ImplantData(List.copyOf(copy), heat, coolDelay);','''ImplantData result = new ImplantData(List.copyOf(copy), heat, coolDelay, humanityOverride);
		return result.withHeat(Math.min(heat, result.maxHeat()), coolDelay);''')
sub(f,'	public String slot(int slot) {','''	public ImplantData withHeat(float newHeat, int delay) {
		return new ImplantData(slots, newHeat, delay, humanityOverride);
	}

	public float maxHeat() {
		return slots.contains(ImplantLogic.RADIATOR) ? 110.0F : 100.0F;
	}

	public float coolingPerTick() {
		return (slots.contains(ImplantLogic.RADIATOR) ? 4.0F : 2.0F) / 20.0F;
	}

	/** 100 without implants; an operator command can override it for testing. */
	public int humanity() {
		if (humanityOverride >= 0) {
			return humanityOverride;
		}
		int cost = 0;
		for (String slot : slots) {
			ImplantItem implant = ImplantsOfDesire.IMPLANTS.get(slot);
			if (implant != null) {
				cost += implant.humanity;
			}
		}
		return Math.max(0, 100 - cost);
	}

	public String slot(int slot) {''')

f=J+'/Network.java'
sub(f,'float heat) implements CustomPacketPayload {','float heat, float maxHeat, int humanity) implements CustomPacketPayload {')
sub(f,'ByteBufCodecs.FLOAT, State::heat,','ByteBufCodecs.FLOAT, State::heat,\n				ByteBufCodecs.FLOAT, State::maxHeat,\n				ByteBufCodecs.VAR_INT, State::humanity,')
sub(f,'	/** inventorySlot -1','''	public record Glitch() implements CustomPacketPayload {
		public static final Glitch INSTANCE = new Glitch();
		public static final Type<Glitch> TYPE = new Type<>(ImplantsOfDesire.id("glitch"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Glitch> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<Glitch> type() {
			return TYPE;
		}
	}

	/** inventorySlot -1''')

f=J+'/ImplantLogic.java'
sub(f,'public static final String SIXTH_SENSE = "sixth_sense_stimulator";','''public static final String SIXTH_SENSE = "sixth_sense_stimulator";
	public static final String RADIATOR = "radiator_plate";
	public static final int PSYCHOSIS_HUMANITY = 10;''')
sub(f,'	private static final float MAX_HEAT = 100.0F;\n','')
sub(f,'DODGE_HEAT = 8.0F','DODGE_HEAT = 4.0F')
sub(f,'DODGE_CHANCE = 0.7F','DODGE_CHANCE = 0.85F')
sub(f,'	private static final float COOLING_PER_TICK = 2.0F / 20.0F;\n','')
s=P(f).read_text(); a=s.index('	/** The last projectile rolled'); b=s.index('	static void register()')
s=s[:a]+'''	/** One roll per projectile. */
	private static final Map<Entity, Roll> ROLLS = new WeakHashMap<>();
	/** Ticks until the next psychosis glitch. */
	private static final Map<UUID, Integer> GLITCHES = new HashMap<>();

	private record Roll(UUID player, boolean dodged) {
	}

'''+s[b:]
a=s.index('	private static boolean tryDodge(')
s=s[:a]+'''	public static boolean hasDodged(Player player, Entity projectile) {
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
		if (player.invulnerableTime > 10 || current.heat() + DODGE_HEAT > current.maxHeat()) {
			return false;
		}
		boolean dodged = player.getRandom().nextFloat() < DODGE_CHANCE;
		if (dodged && current.humanity() <= PSYCHOSIS_HUMANITY && player.getRandom().nextFloat() < 0.05F) {
			dodged = false;
			player.displayClientMessage(Component.translatable("message.implants_of_desire.failure",
					Component.translatable("item.implants_of_desire." + SIXTH_SENSE)).withStyle(ChatFormatting.RED), true);
		}
		if (projectile != null) {
			ROLLS.put(projectile, new Roll(player.getUUID(), dodged));
		}
		if (dodged) {
			int delay = 60 + player.getRandom().nextInt(61);
			player.setAttached(data, current.withHeat(current.heat() + DODGE_HEAT, delay));
			broadcast(player, state(player));
			broadcast(player, new Network.Dodge(player.getUUID()));
			player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.4F, 1.8F);
		}
		return dodged;
	}

	private static void psychosis(ServerPlayer player) {
		if (get(player).humanity() > PSYCHOSIS_HUMANITY) {
			GLITCHES.remove(player.getUUID());
			return;
		}
		// Between 30 and 500 seconds.
		int left = GLITCHES.computeIfAbsent(player.getUUID(), id -> 600 + player.getRandom().nextInt(9401)) - 1;
		if (left <= 0) {
			ServerPlayNetworking.send(player, Network.Glitch.INSTANCE);
			GLITCHES.remove(player.getUUID());
		} else {
			GLITCHES.put(player.getUUID(), left);
		}
	}

	private static int setHumanity(ServerPlayer player, int value) {
		ImplantData current = get(player);
		player.setAttached(data, new ImplantData(current.slots(), current.heat(), current.coolDelay(), value));
		GLITCHES.remove(player.getUUID());
		broadcast(player, state(player));
		return 1;
	}

	private static void registerCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
				Commands.literal("implants").requires(source -> source.hasPermission(2))
						.then(Commands.literal("humanity")
								.then(Commands.literal("reset").executes(c -> setHumanity(c.getSource().getPlayerOrException(), -1)))
								.then(Commands.argument("value", IntegerArgumentType.integer(0, 100)).executes(c ->
										setHumanity(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "value")))))
						.then(Commands.literal("glitch").executes(c -> {
							ServerPlayNetworking.send(c.getSource().getPlayerOrException(), Network.Glitch.INSTANCE);
							return 1;
						}))));
	}
}
'''
s=s.replace('current.slots(), current.heat());','current.slots(), current.heat(), current.maxHeat(), current.humanity());')
s=s.replace('new ImplantData(current.slots(), 0.0F, 0)','current.withHeat(0.0F, 0)')
s=s.replace('new ImplantData(current.slots(), current.heat(), current.coolDelay() - 1)','current.withHeat(current.heat(), current.coolDelay() - 1)')
s=s.replace('current.heat() - COOLING_PER_TICK','current.heat() - current.coolingPerTick()').replace('new ImplantData(current.slots(), heat, 0)','current.withHeat(heat, 0)')
s=s.replace('forEach(ImplantLogic::cool));','''forEach(player -> {
			cool(player);
			psychosis(player);
		}));
		PayloadTypeRegistry.playS2C().register(Network.Glitch.TYPE, Network.Glitch.CODEC);
		registerCommands();''')
s=s.replace('import java.util.UUID;','''import java.util.UUID;
import java.util.WeakHashMap;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;''')
P(f).write_text(s)

w(J+'/mixin/ProjectileMixin.java',H+'''.mixin;

import com.toothfairy.implantsofdesire.ImplantLogic;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public class ProjectileMixin {
	@Inject(method = "canHitEntity", at = @At("RETURN"), cancellable = true)
	private void implants$ignoreDodger(Entity target, CallbackInfoReturnable<Boolean> info) {
		Projectile self = (Projectile) (Object) this;
		if (info.getReturnValueZ() && target instanceof Player player
				&& (player.level().isClientSide
						? ImplantsOfDesire.clientPassThrough.test(player, self)
						: ImplantLogic.hasDodged(player, self))) {
			info.setReturnValue(false);
		}
	}

	@Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
	private void implants$dodge(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> info) {
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof ServerPlayer player
				&& ImplantLogic.dodgeProjectile(player, (Projectile) (Object) this)) {
			info.setReturnValue(ProjectileDeflection.NONE);
		}
	}
}
''')

f=C+'/ClientState.java'
sub(f,'DODGE_MILLIS = 350','DODGE_MILLIS = 220')
sub(f,'	static void clear() {','''	private static final long GLITCH_MILLIS = 450;
	private static long glitchStart;

	static void glitch() {
		glitchStart = Util.getMillis();
	}

	static float glitchProgress() {
		long passed = Util.getMillis() - glitchStart;
		return passed < GLITCH_MILLIS ? passed / (float) GLITCH_MILLIS : -1.0F;
	}

	static float maxHeat(UUID player) {
		Network.State state = STATES.get(player);
		return state == null ? 100.0F : state.maxHeat();
	}

	static int humanity(UUID player) {
		Network.State state = STATES.get(player);
		return state == null ? 100 : state.humanity();
	}

	static void clear() {
		glitchStart = 0;''')

f=C+'/AfterimageLayer.java'
sub(f,'0.45F + 0.45F * progress','0.22F + 0.18F * progress')
sub(J+'/mixin/PlayerRendererMixin.java','shift = Math.sin(progress * Math.PI * 2) * 0.35','shift = Math.sin(progress * Math.PI * 2) * 0.22')

f=C+'/ImplantHud.java'
s=P(f).read_text(); a=s.index('		// Red flash at'); b=s.index('		int heat = Mth.ceil')
s=s[:a]+'''		float glitch = ClientState.glitchProgress();
		if (glitch >= 0) {
			// The pattern changes a few times during one glitch.
			RandomSource random = RandomSource.create((int) (glitch * 9) * 341L);
			for (int i = 0; i < 9; i++) {
				int y = random.nextInt(height);
				int bar = 1 + random.nextInt(5);
				int shift = random.nextInt(30) - 15;
				graphics.fill(shift, y, width + shift, y + bar, 0x38FF0030);
				graphics.fill(-shift, y + bar, width - shift, y + bar + 1, 0x4000E5FF);
				int x = random.nextInt(width);
				graphics.fill(x, y, x + 10 + random.nextInt(60), y + bar + 2, 0x70100008);
			}
		}

		float dodge = ClientState.dodgeProgress(client.player.getUUID());
		if (dodge >= 0) {
			float fade = 1.0F - dodge;
			// Soft red vignette at both sides.
			int edge = width / 7;
			for (int i = 0; i < 16; i++) {
				float near = 1.0F - i / 16.0F;
				int color = (int) (120 * fade * near * near) << 24 | 0xB00018;
				int from = edge * i / 16;
				int to = edge * (i + 1) / 16;
				graphics.fill(from, 0, to, height, color);
				graphics.fill(width - to, 0, width - from, height, color);
			}
			// Thin speed lines sliding outwards.
			RandomSource random = RandomSource.create(7);
			for (int i = 0; i < 18; i++) {
				int y = random.nextInt(height);
				int length = 20 + random.nextInt(width / 6);
				int x = (int) (width / 4.0F * fade) - length / 2 + random.nextInt(20);
				int color = (int) (200 * fade) << 24 | (i % 3 == 0 ? 0xFFD0D4 : 0xFF2038);
				graphics.fill(x, y, x + length, y + 1, color);
				graphics.fill(width - x - length, y, width - x, y + 1, color);
			}
		}

'''+s[b:]
s=s.replace('heat / 100.0F','heat / ClientState.maxHeat(client.player.getUUID())').replace('" " + heat + "/100"','" " + heat + "/" + (int) ClientState.maxHeat(client.player.getUUID())')
s=s.replace('import net.minecraft.util.Mth;','import net.minecraft.util.Mth;\nimport net.minecraft.util.RandomSource;')
P(f).write_text(s)

f=C+'/SkinComposer.java'
sub(f,'	public static PlayerSkin apply(','''	/** True while the implant screen draws the player without clothes. */
	static boolean mannequin;

	public static PlayerSkin apply(''')
sub(f,'if (implants.isEmpty() || !','if (implants.isEmpty() && !mannequin || !')
sub(f,'String key = skin.texture() + "|" + String.join(",", implants);','''boolean bare = mannequin;
		String key = skin.texture() + "|" + bare + "|" + String.join(",", implants);''')
sub(f,'compose(skin.texture(), implants)','compose(skin.texture(), implants, bare)')
sub(f,'if (texture.equals(skin.texture())) {','''if (bare) {
			return new PlayerSkin(texture, null, null, null, skin.model(), skin.secure());
		}
		if (texture.equals(skin.texture())) {''')
sub(f,'List<String> implants) {\n		Minecraft','List<String> implants, boolean bare) {\n		Minecraft')
sub(f,'		for (String implant : implants) {','''		if (bare) {
			undress(result);
		}
		for (String implant : implants) {''')
sub(f,'	private static void paint(','''	/** Keeps the head, paints the rest in the face's skin colour with dark shorts. */
	private static void undress(NativeImage skin) {
		int tone = skin.getPixelRGBA(9, 13) | 0xFF000000;
		int shorts = 0xFF1C1A1A;
		skin.fillRect(0, 16, 64, 48, 0);
		skin.fillRect(16, 16, 24, 16, tone);
		skin.fillRect(40, 16, 16, 16, tone);
		skin.fillRect(0, 16, 16, 16, tone);
		skin.fillRect(16, 48, 16, 16, tone);
		skin.fillRect(32, 48, 16, 16, tone);
		skin.fillRect(16, 29, 24, 3, shorts);
		skin.fillRect(0, 20, 16, 4, shorts);
		skin.fillRect(16, 52, 16, 4, shorts);
	}

	private static void paint(''')

f=C+'/ImplantScreen.java'
sub(f,'	private BodyPart selected;','	private BodyPart selected;\n	private float spin;\n	private boolean rotating;')
sub(f,'player.yBodyRot = 180.0F;\n		player.setYRot(180.0F);','player.yBodyRot = 180.0F + spin;\n		player.setYRot(180.0F + spin);')
sub(f,'player.yHeadRot = 180.0F;\n		player.yHeadRotO = 180.0F;','''player.yHeadRot = 180.0F + spin;
		player.yHeadRotO = 180.0F + spin;

		// Hide armour and held items for this picture only.
		Inventory inventory = player.getInventory();
		List<ItemStack> armor = new ArrayList<>(inventory.armor);
		ItemStack held = inventory.items.get(inventory.selected);
		ItemStack offhand = inventory.offhand.get(0);
		for (int i = 0; i < armor.size(); i++) {
			inventory.armor.set(i, ItemStack.EMPTY);
		}
		inventory.items.set(inventory.selected, ItemStack.EMPTY);
		inventory.offhand.set(0, ItemStack.EMPTY);
		SkinComposer.mannequin = true;''')
sub(f,'new Vector3f(focusX, focusY, 0.0F)','new Vector3f(focusX * Mth.cos(spin * Mth.DEG_TO_RAD), focusY, 0.0F)')
sub(f,'		graphics.disableScissor();\n','''		graphics.disableScissor();

		SkinComposer.mannequin = false;
		for (int i = 0; i < armor.size(); i++) {
			inventory.armor.set(i, armor.get(i));
		}
		inventory.items.set(inventory.selected, held);
		inventory.offhand.set(0, offhand);
''')
sub(f,'		graphics.drawCenteredString(font, caption, screenX(836), screenY(830) - font.lineHeight, 0xFFFF4055);','''		graphics.drawCenteredString(font, caption, screenX(836), screenY(135), 0xFFFF4055);

		if (minecraft.player != null) {
			int humanity = ClientState.humanity(minecraft.player.getUUID());
			int barLeft = screenX(636);
			int barRight = screenX(1036);
			int barTop = screenY(836);
			int color = humanity <= 10 ? 0xFFFF2038 : 0xFFC9A0A8;
			graphics.fill(barLeft - 1, barTop - 1, barRight + 1, barTop + 5, 0xFF501018);
			graphics.fill(barLeft, barTop, barLeft + Math.round((barRight - barLeft) * humanity / 100.0F), barTop + 4, color);
			graphics.drawCenteredString(font, Component.translatable("hud.implants_of_desire.humanity")
					.append(" " + humanity + "/100"), screenX(836), barTop + 7, color);
		}''')
sub(f,'		return super.mouseClicked(mouseX, mouseY, button);','''		if (button == 0 && px >= 560 && px <= 1115 && py >= 121 && py <= 829) {
			rotating = true;
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);''')
sub(f,'	@Override\n	public boolean isPauseScreen','''	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (rotating) {
			spin = (spin + (float) dragX * 1.5F) % 360.0F;
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		rotating = false;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean isPauseScreen''')

w(C+'/EyeScreen.java',H+'''.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Lets the player mark which pixels of the face are eyes. One bit per pixel of the 8x8 face. */
public class EyeScreen extends Screen {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("implants_of_desire_eyes.txt");
	private static final int CELL = 16;

	private final Screen parent;
	private long pixels = load();
	private boolean adding;
	private int preview = 0xFF9B37;

	public EyeScreen(Screen parent) {
		super(Component.translatable("screen.implants_of_desire.eyes"));
		this.parent = parent;
	}

	private static long load() {
		try {
			return Long.parseUnsignedLong(Files.readString(FILE).trim());
		} catch (IOException | NumberFormatException e) {
			return 0L;
		}
	}

	private int gridLeft() {
		return width / 2 - 4 * CELL;
	}

	private int gridTop() {
		return Math.max(24, height / 2 - 4 * CELL - 24);
	}

	@Override
	protected void init() {
		int y = gridTop() + 8 * CELL + 8;
		String[] names = {"incoming", "outgoing", "active"};
		int[] colors = {0xFF9B37, 0xF2FF00, 0x35D1C5};
		for (int i = 0; i < 3; i++) {
			int color = colors[i];
			addRenderableWidget(Button.builder(Component.translatable("button.implants_of_desire." + names[i])
					.withStyle(style -> style.withColor(color)), button -> preview = color)
					.bounds(width / 2 - 123 + i * 82, y, 80, 20).build());
		}
		addRenderableWidget(Button.builder(Component.translatable("button.implants_of_desire.clear"), button -> pixels = 0L)
				.bounds(width / 2 - 102, y + 24, 100, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
				.bounds(width / 2 + 2, y + 24, 100, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, gridTop() - 14, 0xFFFFFFFF);
		if (minecraft.player == null) {
			return;
		}
		ResourceLocation skin = minecraft.player.getSkin().texture();
		int left = gridLeft();
		int top = gridTop();
		graphics.blit(skin, left, top, 8 * CELL, 8 * CELL, 8, 8, 8, 8, 64, 64);
		graphics.blit(skin, left, top, 8 * CELL, 8 * CELL, 40, 8, 8, 8, 64, 64);
		boolean lit = Util.getMillis() % 900 < 600;
		for (int i = 0; i < 64; i++) {
			if ((pixels >>> i & 1L) != 0) {
				int x = left + i % 8 * CELL;
				int y = top + i / 8 * CELL;
				graphics.renderOutline(x, y, CELL, CELL, 0xFFFFFFFF);
				if (lit) {
					graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xFF000000 | preview);
				}
			}
		}
	}

	private int cellAt(double mouseX, double mouseY) {
		int x = (int) Math.floor((mouseX - gridLeft()) / CELL);
		int y = (int) Math.floor((mouseY - gridTop()) / CELL);
		return x >= 0 && x < 8 && y >= 0 && y < 8 ? y * 8 + x : -1;
	}

	private void paint(int cell) {
		pixels = adding ? pixels | 1L << cell : pixels & ~(1L << cell);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int cell = cellAt(mouseX, mouseY);
		if (cell >= 0) {
			adding = (pixels >>> cell & 1L) == 0;
			paint(cell);
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		int cell = cellAt(mouseX, mouseY);
		if (cell >= 0) {
			paint(cell);
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public void onClose() {
		try {
			Files.writeString(FILE, Long.toUnsignedString(pixels));
		} catch (IOException e) {
			com.toothfairy.implantsofdesire.ImplantsOfDesire.LOGGER.warn("Cannot save eye pixels", e);
		}
		minecraft.setScreen(parent);
	}
}
''')

f=C+'/ImplantsOfDesireClient.java'
sub(f,'		HudRenderCallback.EVENT.register','''		ClientPlayNetworking.registerGlobalReceiver(Network.Glitch.TYPE, (payload, context) -> ClientState.glitch());
		ImplantsOfDesire.clientPassThrough = (player, projectile) ->
				ClientState.slots(player.getUUID()).contains(ImplantLogic.SIXTH_SENSE);
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof PauseScreen) {
				Screens.getButtons(screen).add(Button.builder(Component.translatable("button.implants_of_desire.eyes"),
						button -> client.setScreen(new EyeScreen(screen))).bounds(4, 4, 70, 20).build());
			}
		});
		HudRenderCallback.EVENT.register''')
sub(f,'import net.fabricmc.api.ClientModInitializer;','''import com.toothfairy.implantsofdesire.ImplantLogic;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;''')
