package com.toothfairy.implantsofdesire;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class ImplantItem extends Item {
	/** Level 1..5, 6 means the secret omega level. It is only informational. */
	private static final int[] COLORS = {0xFFFFFF, 0x55FF55, 0x5588FF, 0xAA44FF, 0xFFA020, 0x8B0000};

	public final String implantId;
	public final int level;
	public final PartType part;
	/** How much humanity the implant takes away. */
	public final int cost;

	public ImplantItem(String implantId, int level, PartType part, int cost) {
		super(new Item.Properties().stacksTo(1));
		this.implantId = implantId;
		this.level = level;
		this.part = part;
		this.cost = cost;
	}

	@Override
	public Component getName(ItemStack stack) {
		return super.getName(stack).copy().withStyle(style -> style.withColor(COLORS[level - 1]));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("tooltip.implants_of_desire.level", level == 6 ? "Ω" : String.valueOf(level))
				.withStyle(style -> style.withColor(COLORS[level - 1])));
		lines.add(Component.translatable("tooltip.implants_of_desire.slot",
				Component.translatable("part.implants_of_desire." + part.name().toLowerCase(Locale.ROOT)))
				.withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		lines.add(Component.translatable(cost < 0 ? "tooltip.implants_of_desire.humanity_bonus"
				: "tooltip.implants_of_desire.humanity", Math.abs(cost)).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		// Omega implants keep their secret: black, scrambled text.
		lines.add(Component.translatable("tooltip.implants_of_desire." + implantId).withStyle(level == 6
				? new ChatFormatting[] {ChatFormatting.BLACK, ChatFormatting.OBFUSCATED, ChatFormatting.ITALIC}
				: new ChatFormatting[] {ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC}));
	}
}
