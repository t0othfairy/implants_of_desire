package com.toothfairy.implantsofdesire;

import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.fabricmc.api.ModInitializer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ImplantsOfDesire implements ModInitializer {
	public static final String MOD_ID = "implants_of_desire";
	public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);

	public static final Block IMPLANT_CHAIR = new ImplantChairBlock(
			BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion());

	public static final ImplantItem SIXTH_SENSE =
			new ImplantItem(ImplantLogic.SIXTH_SENSE, 4, PartType.NERVOUS_SYSTEM, 20);

	public static final ImplantItem RADIATOR =
			new ImplantItem(ImplantLogic.RADIATOR, 2, PartType.SKIN, 6);

	public static final ImplantItem CAMO =
			new ImplantItem(ImplantLogic.CAMO, 4, PartType.SKIN, 18);
	public static final ImplantItem EYES =
			new ImplantItem(ImplantLogic.EYES, 1, PartType.FACE, 3);

	public static final ImplantItem ARCHON =
			new ImplantItem(ImplantLogic.ARCHON, 6, PartType.NERVOUS_SYSTEM, 35);

	public static final ImplantItem SILENT =
			new ImplantItem(ImplantLogic.SILENT, 6, PartType.FACE, 20);

	public static final ImplantItem CHIP_SLOT =
			new ImplantItem("chip_slot", 1, PartType.FRONTAL_LOBE, 2);

	public static final ImplantItem ACCELERATOR =
			new ImplantItem("emergency_accelerator", 1, PartType.CIRCULATORY_SYSTEM, 5);
	public static final ImplantItem JOINTS = new ImplantItem("bionic_joints", 2, PartType.SKELETON, 7);
	public static final ImplantItem BONES = new ImplantItem("titanium_bones", 1, PartType.SKELETON, 5);

	public static final ImplantItem SECOND_HEART = new ImplantItem("second_heart", 4, PartType.CIRCULATORY_SYSTEM, 30);
	public static final ImplantItem JOTUN = new ImplantItem("jotun_blood", 6, PartType.CIRCULATORY_SYSTEM, 20);
	public static final ImplantItem ANKLES = new ImplantItem("reinforced_ankles", 1, PartType.LEGS, 5);
	public static final ImplantItem TENDONS = new ImplantItem("reinforced_tendons", 2, PartType.LEGS, 8);
	public static final ImplantItem HARMONIZER = new ImplantItem("neural_harmonizer", 4, PartType.NERVOUS_SYSTEM, -75);

	public static final ImplantItem SIMPLE_ARMS = new ImplantItem("simple_arms", 1, PartType.ARMS, 4);
	public static final ImplantItem SIMPLE_LEGS = new ImplantItem("simple_legs", 1, PartType.LEGS, 4);
	public static final ImplantItem COPPER_ARMS = new ImplantItem("copper_arms", 1, PartType.ARMS, 4);
	public static final ImplantItem COPPER_LEGS = new ImplantItem("copper_legs", 1, PartType.LEGS, 4);
	public static final ImplantItem STEEL_ARMS = new ImplantItem("steel_arms", 1, PartType.ARMS, 4);
	public static final ImplantItem STEEL_LEGS = new ImplantItem("steel_legs", 1, PartType.LEGS, 4);

	public static final ImplantItem DECK_BASIC =
			new ImplantItem(Deck.BASIC.id, 1, PartType.OPERATING_SYSTEM, 8);
	public static final ImplantItem DECK_ADVANCED =
			new ImplantItem(Deck.ADVANCED.id, 3, PartType.OPERATING_SYSTEM, 14);

	public static final ImplantItem DECK_PSI = new ImplantItem("cyberdeck_psi", 5, PartType.OPERATING_SYSTEM, 20);
	public static final ImplantItem EXTRA_RAM = new ImplantItem("extra_ram", 1, PartType.FRONTAL_LOBE, 5);
	public static final ImplantItem ICE = new ImplantItem("black_ice", 3, PartType.FRONTAL_LOBE, 10);
	public static final ImplantItem MEGADISK = new ImplantItem("megadisk", 3, PartType.FRONTAL_LOBE, 10);
	public static final ImplantItem MANAGER = new ImplantItem("memory_manager", 4, PartType.FRONTAL_LOBE, 12);

	public static Item VIRUS;
	public static final ImplantItem HOOK = new ImplantItem("palm_hook", 2, PartType.PALMS, 5);
	public static final ImplantItem GRAVITY = new ImplantItem("gravity_feet", 4, PartType.LEGS, 14);
	public static final ImplantItem MONOVISOR = new ImplantItem("monovisor", 1, PartType.FACE, 3);

	public static final SoundEvent DEFLECT_SOUND = SoundEvent.createVariableRangeEvent(id("deflect"));

	public static final Map<String, ImplantItem> IMPLANTS = index(HOOK, GRAVITY, MONOVISOR,
			DECK_PSI, EXTRA_RAM, ICE, MEGADISK, MANAGER,
			DECK_BASIC, DECK_ADVANCED, SIXTH_SENSE, RADIATOR, CAMO, EYES, ARCHON, SILENT,
			CHIP_SLOT, ACCELERATOR, JOINTS, BONES, SECOND_HEART, JOTUN, ANKLES, TENDONS, HARMONIZER,
			SIMPLE_ARMS, SIMPLE_LEGS, COPPER_ARMS, COPPER_LEGS, STEEL_ARMS, STEEL_LEGS);

	private static Map<String, ImplantItem> index(ImplantItem... implants) {
		Map<String, ImplantItem> map = new java.util.LinkedHashMap<>();
		for (ImplantItem implant : implants) {
			map.put(implant.implantId, implant);
		}
		return map;
	}

	public static final SoundEvent HEART_SOUND = SoundEvent.createVariableRangeEvent(id("second_heart"));

	public static final SoundEvent ARCHON_SOUND = SoundEvent.createVariableRangeEvent(id("archon"));
	public static final SoundEvent DODGE_SOUND = SoundEvent.createVariableRangeEvent(id("dodge"));
	public static final SoundEvent CAMO_SOUND = SoundEvent.createVariableRangeEvent(id("camo"));

	/** Client side: should projectiles visually pass through this player. */
	public static Predicate<Player> clientPassThrough = player -> false;

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	private static void tab(String name, Item icon, Consumer<CreativeModeTab.Output> items) {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id(name), FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.implants_of_desire." + name))
				.icon(() -> new ItemStack(icon))
				.displayItems((parameters, output) -> items.accept(output))
				.build());
	}

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.BLOCK, id("implant_chair"), IMPLANT_CHAIR);
		Item item = Registry.register(BuiltInRegistries.ITEM, id("implant_chair"),
				new BlockItem(IMPLANT_CHAIR, new Item.Properties()));

		IMPLANTS.forEach((name, implant) -> Registry.register(BuiltInRegistries.ITEM, id(name), implant));
		tab("implants", SIXTH_SENSE, output -> IMPLANTS.values().forEach(output::accept));
		tab("blocks", item, output -> output.accept(item));
		Registry.register(BuiltInRegistries.SOUND_EVENT, id("dodge"), DODGE_SOUND);
		Registry.register(BuiltInRegistries.SOUND_EVENT, id("camo"), CAMO_SOUND);
		Registry.register(BuiltInRegistries.SOUND_EVENT, id("archon"), ARCHON_SOUND);
		Registry.register(BuiltInRegistries.SOUND_EVENT, id("second_heart"), HEART_SOUND);
		java.util.List<Item> scripts = new java.util.ArrayList<>();
		for (Script script : Script.values()) {
			scripts.add(Registry.register(BuiltInRegistries.ITEM, id("script_" + script.id()), new ScriptItem(script)));
		}
		scripts.add(Registry.register(BuiltInRegistries.ITEM, id("blank_script"), new Item(new Item.Properties())));
		VIRUS = Registry.register(BuiltInRegistries.ITEM, id("virus"), new VirusItem());
		tab("scripts", scripts.get(0), output -> scripts.forEach(output::accept));
		Registry.register(BuiltInRegistries.SOUND_EVENT, id("deflect"), DEFLECT_SOUND);
		ImplantLogic.register();
		Movement.register();
		Net.register();
		if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("plasmovoice")) {
			com.toothfairy.implantsofdesire.voice.PlasmoVoiceBridge.load();
		}
	}
}
