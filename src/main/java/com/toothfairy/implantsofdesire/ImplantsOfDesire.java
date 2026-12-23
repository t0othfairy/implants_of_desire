package com.toothfairy.implantsofdesire;

import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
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
			new ImplantItem(ImplantLogic.SIXTH_SENSE, 4, PartType.NERVOUS_SYSTEM);

	public static final Map<String, ImplantItem> IMPLANTS = Map.of(SIXTH_SENSE.implantId, SIXTH_SENSE);

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.BLOCK, id("implant_chair"), IMPLANT_CHAIR);
		Item item = Registry.register(BuiltInRegistries.ITEM, id("implant_chair"),
				new BlockItem(IMPLANT_CHAIR, new Item.Properties()));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> entries.accept(item));

		IMPLANTS.forEach((name, implant) -> Registry.register(BuiltInRegistries.ITEM, id(name), implant));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> IMPLANTS.values().forEach(entries::accept));
		ImplantLogic.register();
	}
}
