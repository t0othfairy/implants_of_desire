package com.toothfairy.implantsofdesire;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class ScriptItem extends Item {
	/** The same colours as implant levels. */
	public static final int[] COLORS = {0xFFFFFF, 0x55FF55, 0x5588FF, 0xAA44FF, 0xFFA020};
	public final Script script;

	public ScriptItem(Script script) {
		super(new Item.Properties().stacksTo(16));
		this.script = script;
	}

	@Override
	public Component getName(ItemStack stack) {
		return super.getName(stack).copy().withStyle(style -> style.withColor(COLORS[script.level - 1]));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("tooltip.implants_of_desire.script_type_" + script.type).append(" · ")
				.append(Component.translatable("tooltip.implants_of_desire.script_level", script.level))
				.withStyle(style -> style.withColor(COLORS[script.level - 1])));
		lines.add(Component.translatable("tooltip.implants_of_desire.script_" + script.id())
				.withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		lines.add(Component.translatable("tooltip.implants_of_desire.script_stats", script.ram,
				script.uploadTicks / 20.0F, script.cooldownTicks / 20).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		if (script.undetectable) {
			lines.add(Component.translatable("tooltip.implants_of_desire.script_hidden").withStyle(ChatFormatting.DARK_AQUA));
		}
	}
}
