package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The chip slots of the inventory. Chips will be the items in the tag implants_of_desire:chips. */
public final class Chips {
	public static final int COUNT = 2;
	public static final int X = 128;
	public static final int Y = 62;
	private static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, ImplantsOfDesire.id("chips"));
	/** Replaced on the client for its own players. */
	public static Predicate<Player> clientHasSlots = player -> false;
	private static AttachmentType<List<ItemStack>> stored;

	static void register() {
		stored = AttachmentRegistry.<List<ItemStack>>builder()
				.persistent(ItemStack.OPTIONAL_CODEC.listOf().xmap(ArrayList::new, list -> list))
				.copyOnDeath()
				.buildAndRegister(ImplantsOfDesire.id("chips"));
	}

	private static List<ItemStack> items(Player player) {
		List<ItemStack> list = player.getAttachedOrCreate(stored, ArrayList::new);
		while (list.size() < COUNT) {
			list.add(ItemStack.EMPTY);
		}
		return list;
	}

	public static Slot slot(Player player, int index) {
		return new Slot(new Store(player), index, X + index * 18, Y) {
			@Override
			public boolean isActive() {
				if (player.isCreative()) {
					return false;
				}
				return player instanceof ServerPlayer server
						? ImplantLogic.get(server).slots().contains("chip_slot")
						: clientHasSlots.test(player);
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return isActive() && stack.is(TAG);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		};
	}

	private record Store(Player player) implements Container {
		@Override
		public int getContainerSize() {
			return COUNT;
		}

		@Override
		public boolean isEmpty() {
			return items(player).stream().allMatch(ItemStack::isEmpty);
		}

		@Override
		public ItemStack getItem(int slot) {
			return items(player).get(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			return items(player).get(slot).split(amount);
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			ItemStack stack = items(player).get(slot);
			items(player).set(slot, ItemStack.EMPTY);
			return stack;
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			items(player).set(slot, stack);
		}

		@Override
		public void setChanged() {
		}

		@Override
		public boolean stillValid(Player who) {
			return true;
		}

		@Override
		public void clearContent() {
			items(player).clear();
		}
	}
}
