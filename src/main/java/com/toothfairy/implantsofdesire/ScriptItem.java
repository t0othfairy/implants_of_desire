package com.toothfairy.implantsofdesire;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class ScriptItem extends Item {
	public final Script script;

	public ScriptItem(Script script) {
		super(new Item.Properties().stacksTo(16));
		this.script = script;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("tooltip.implants_of_desire.script_" + script.id())
				.withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		lines.add(Component.translatable("tooltip.implants_of_desire.script", script.ram)
				.withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
	}
}
