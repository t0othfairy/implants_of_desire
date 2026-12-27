package com.toothfairy.implantsofdesire;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

public class VirusItem extends Item {
	public VirusItem() {
		super(new Item.Properties().stacksTo(1));
	}

	public static ItemStack of(Item item, String id) {
		ItemStack stack = new ItemStack(item);
		CompoundTag tag = new CompoundTag();
		tag.putString("program", id);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	/** Null for a virus without contents. */
	public static Program program(ItemStack stack) {
		return Program.of(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString("program"));
	}

	@Override
	public Component getName(ItemStack stack) {
		Program program = program(stack);
		return program == null ? super.getName(stack)
				: Component.literal(program.name()).withColor(ScriptItem.COLORS[program.level() - 1]);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		Program program = program(stack);
		if (program == null) {
			return;
		}
		for (Virus.Module module : Virus.modules(program.mask())) {
			lines.add(Component.translatable("virus.implants_of_desire." + module.name().toLowerCase(Locale.ROOT))
					.withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		}
		lines.add(Component.translatable("tooltip.implants_of_desire.script_stats", program.ram(),
				program.uploadTicks() / 20.0F, program.cooldownTicks() / 20).withStyle(ChatFormatting.DARK_GRAY));
	}
}
