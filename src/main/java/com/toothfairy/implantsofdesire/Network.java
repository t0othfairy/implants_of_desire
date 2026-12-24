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

	public record Social(UUID player, boolean camo, boolean silent, long eyes) implements CustomPacketPayload {
		public static final Type<Social> TYPE = new Type<>(ImplantsOfDesire.id("social"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Social> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Social::player,
				ByteBufCodecs.BOOL, Social::camo,
				ByteBufCodecs.BOOL, Social::silent,
				ByteBufCodecs.VAR_LONG, Social::eyes,
				Social::new);

		@Override
		public Type<Social> type() {
			return TYPE;
		}
	}

	/** ticks 0 means the effect has ended. */
	public record Archon(UUID player, int ticks) implements CustomPacketPayload {
		public static final Type<Archon> TYPE = new Type<>(ImplantsOfDesire.id("archon"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Archon> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Archon::player,
				ByteBufCodecs.VAR_INT, Archon::ticks,
				Archon::new);

		@Override
		public Type<Archon> type() {
			return TYPE;
		}
	}

	public record Disrupt(UUID player) implements CustomPacketPayload {
		public static final Type<Disrupt> TYPE = new Type<>(ImplantsOfDesire.id("disrupt"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Disrupt> CODEC =
				StreamCodec.composite(UUIDUtil.STREAM_CODEC, Disrupt::player, Disrupt::new);

		@Override
		public Type<Disrupt> type() {
			return TYPE;
		}
	}

	public record Use(int action) implements CustomPacketPayload {
		public static final Type<Use> TYPE = new Type<>(ImplantsOfDesire.id("use"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Use> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, Use::action, Use::new);

		@Override
		public Type<Use> type() {
			return TYPE;
		}
	}

	/** A user knocked projectiles (entity ids) away. */
	public record Deflect(UUID player, List<Integer> projectiles) implements CustomPacketPayload {
		public static final Type<Deflect> TYPE = new Type<>(ImplantsOfDesire.id("deflect"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Deflect> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Deflect::player,
				ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Deflect::projectiles,
				Deflect::new);

		@Override
		public Type<Deflect> type() {
			return TYPE;
		}
	}

	public record Eyes(long mask) implements CustomPacketPayload {
		public static final Type<Eyes> TYPE = new Type<>(ImplantsOfDesire.id("eyes"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Eyes> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_LONG, Eyes::mask, Eyes::new);

		@Override
		public Type<Eyes> type() {
			return TYPE;
		}
	}

	public record Mirage() implements CustomPacketPayload {
		public static final Mirage INSTANCE = new Mirage();
		public static final Type<Mirage> TYPE = new Type<>(ImplantsOfDesire.id("mirage"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mirage> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<Mirage> type() {
			return TYPE;
		}
	}

	/** The client used a leg implant to jump. */
	public record Jump(int kind) implements CustomPacketPayload {
		public static final int LEAP = 0;
		public static final int DOUBLE = 1;
		public static final Type<Jump> TYPE = new Type<>(ImplantsOfDesire.id("jump"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Jump> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, Jump::kind, Jump::new);

		@Override
		public Type<Jump> type() {
			return TYPE;
		}
	}

	/** An implant started recharging; times are in ticks. */
	public record Cooldown(String implant, int left, int total) implements CustomPacketPayload {
		public static final Type<Cooldown> TYPE = new Type<>(ImplantsOfDesire.id("cooldown"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Cooldown> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Cooldown::implant,
				ByteBufCodecs.VAR_INT, Cooldown::left,
				ByteBufCodecs.VAR_INT, Cooldown::total,
				Cooldown::new);

		@Override
		public Type<Cooldown> type() {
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
