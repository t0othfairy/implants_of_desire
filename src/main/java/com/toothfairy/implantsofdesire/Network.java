package com.toothfairy.implantsofdesire;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Network {
	public record State(UUID player, List<String> slots, float heat, int humanity) implements CustomPacketPayload {
		public static final Type<State> TYPE = new Type<>(ImplantsOfDesire.id("state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, State::player,
				ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), State::slots,
				ByteBufCodecs.FLOAT, State::heat,
				ByteBufCodecs.VAR_INT, State::humanity,
				State::new);

		@Override
		public Type<State> type() {
			return TYPE;
		}
	}

	public record Dodge(UUID player) implements CustomPacketPayload {
		public static final Type<Dodge> TYPE = new Type<>(ImplantsOfDesire.id("dodge"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Dodge> CODEC =
				StreamCodec.composite(UUIDUtil.STREAM_CODEC, Dodge::player, Dodge::new);

		@Override
		public Type<Dodge> type() {
			return TYPE;
		}
	}

	/** inventorySlot -1 removes the implant from the slot. */
	public record Install(BlockPos chair, int slot, int inventorySlot) implements CustomPacketPayload {
		public static final Type<Install> TYPE = new Type<>(ImplantsOfDesire.id("install"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Install> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Install::chair,
				ByteBufCodecs.VAR_INT, Install::slot,
				ByteBufCodecs.VAR_INT, Install::inventorySlot,
				Install::new);

		@Override
		public Type<Install> type() {
			return TYPE;
		}
	}
}
