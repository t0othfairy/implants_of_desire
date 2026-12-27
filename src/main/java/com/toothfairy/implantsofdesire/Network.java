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

	public record Social(UUID player, boolean camo, boolean silent, long eyes, int call, long callEyes) implements CustomPacketPayload {
		public static final Type<Social> TYPE = new Type<>(ImplantsOfDesire.id("social"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Social> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Social::player,
				ByteBufCodecs.BOOL, Social::camo,
				ByteBufCodecs.BOOL, Social::silent,
				ByteBufCodecs.VAR_LONG, Social::eyes,
				ByteBufCodecs.VAR_INT, Social::call,
				ByteBufCodecs.VAR_LONG, Social::callEyes,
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

	public record DeckState(int ram, int maxRam, List<String> scripts, int uploadLeft, int uploadTotal,
			List<Integer> cooldowns)
			implements CustomPacketPayload {
		public static final Type<DeckState> TYPE = new Type<>(ImplantsOfDesire.id("deck"));
		public static final StreamCodec<RegistryFriendlyByteBuf, DeckState> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, DeckState::ram,
				ByteBufCodecs.VAR_INT, DeckState::maxRam,
				ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), DeckState::scripts,
				ByteBufCodecs.VAR_INT, DeckState::uploadLeft,
				ByteBufCodecs.VAR_INT, DeckState::uploadTotal,
				ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), DeckState::cooldowns,
				DeckState::new);

		@Override
		public Type<DeckState> type() {
			return TYPE;
		}
	}

	/** target is an entity id, pos a device's packed block position; unused ones are 0. */
	public record Hack(String script, int target, long pos) implements CustomPacketPayload {
		public static final Type<Hack> TYPE = new Type<>(ImplantsOfDesire.id("hack"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Hack> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Hack::script, ByteBufCodecs.VAR_INT, Hack::target,
				ByteBufCodecs.VAR_LONG, Hack::pos, Hack::new);

		@Override
		public Type<Hack> type() {
			return TYPE;
		}
	}

	public record DeckEdit(boolean install, int value) implements CustomPacketPayload {
		public static final Type<DeckEdit> TYPE = new Type<>(ImplantsOfDesire.id("deck_edit"));
		public static final StreamCodec<RegistryFriendlyByteBuf, DeckEdit> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, DeckEdit::install, ByteBufCodecs.VAR_INT, DeckEdit::value, DeckEdit::new);

		@Override
		public Type<DeckEdit> type() {
			return TYPE;
		}
	}

	public record NetState(String json) implements CustomPacketPayload {
		public static final Type<NetState> TYPE = new Type<>(ImplantsOfDesire.id("net_state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, NetState> CODEC = StreamCodec.composite(
				ByteBufCodecs.stringUtf8(262144), NetState::json, NetState::new);

		@Override
		public Type<NetState> type() {
			return TYPE;
		}
	}

	public record NetAction(String action, String first, String second) implements CustomPacketPayload {
		public static final Type<NetAction> TYPE = new Type<>(ImplantsOfDesire.id("net_action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, NetAction> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, NetAction::action,
				ByteBufCodecs.STRING_UTF8, NetAction::first,
				ByteBufCodecs.STRING_UTF8, NetAction::second, NetAction::new);

		@Override
		public Type<NetAction> type() {
			return TYPE;
		}
	}

	public record Targets(List<Integer> entities) implements CustomPacketPayload {
		public static final Type<Targets> TYPE = new Type<>(ImplantsOfDesire.id("targets"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Targets> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Targets::entities, Targets::new);

		@Override
		public Type<Targets> type() {
			return TYPE;
		}
	}

	public record CallEyes(long mask) implements CustomPacketPayload {
		public static final Type<CallEyes> TYPE = new Type<>(ImplantsOfDesire.id("call_eyes"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CallEyes> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_LONG, CallEyes::mask, CallEyes::new);

		@Override
		public Type<CallEyes> type() {
			return TYPE;
		}
	}

	public record Devices(List<Long> positions) implements CustomPacketPayload {
		public static final Type<Devices> TYPE = new Type<>(ImplantsOfDesire.id("devices"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Devices> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), Devices::positions, Devices::new);

		@Override
		public Type<Devices> type() {
			return TYPE;
		}
	}

	/** Something a script does to the receiving player's screen. */
	public record Effect(int kind, int entity, int ticks) implements CustomPacketPayload {
		public static final int REVEAL = 0;
		public static final int HIDE = 1;
		public static final int PSYCHOSIS = 2;
		public static final int QUERY = 3;
		public static final int GLITCH = 4;
		public static final Type<Effect> TYPE = new Type<>(ImplantsOfDesire.id("effect"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Effect> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Effect::kind, ByteBufCodecs.VAR_INT, Effect::entity,
				ByteBufCodecs.VAR_INT, Effect::ticks, Effect::new);

		@Override
		public Type<Effect> type() {
			return TYPE;
		}
	}

	/** How a player looks and stands: visor offset and which surface the feet are on. */
	public record Look(UUID player, int visorX, int visorY, boolean boots, int surface) implements CustomPacketPayload {
		public static final Type<Look> TYPE = new Type<>(ImplantsOfDesire.id("look"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Look::player, ByteBufCodecs.VAR_INT, Look::visorX, ByteBufCodecs.VAR_INT, Look::visorY,
				ByteBufCodecs.BOOL, Look::boots, ByteBufCodecs.VAR_INT, Look::surface, Look::new);

		@Override
		public Type<Look> type() {
			return TYPE;
		}
	}

	/** kind: MOVE_HOOK, MOVE_BOOTS, MOVE_SURFACE (value) or MOVE_VISOR (value = x + 100 * y). */
	public record Move(int kind, int value) implements CustomPacketPayload {
		public static final int HOOK = 0;
		public static final int BOOTS = 1;
		public static final int SURFACE = 2;
		public static final int VISOR = 3;
		public static final int HOOK_END = 4;
		public static final Type<Move> TYPE = new Type<>(ImplantsOfDesire.id("move"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Move> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, Move::kind, ByteBufCodecs.VAR_INT, Move::value, Move::new);

		@Override
		public Type<Move> type() {
			return TYPE;
		}
	}

	/** The hook caught a block at this point; face is the side of the block that was hit. */
	public record Rope(double x, double y, double z, int face) implements CustomPacketPayload {
		public static final Type<Rope> TYPE = new Type<>(ImplantsOfDesire.id("rope"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Rope> CODEC = StreamCodec.composite(
				ByteBufCodecs.DOUBLE, Rope::x, ByteBufCodecs.DOUBLE, Rope::y, ByteBufCodecs.DOUBLE, Rope::z,
				ByteBufCodecs.VAR_INT, Rope::face, Rope::new);

		@Override
		public Type<Rope> type() {
			return TYPE;
		}
	}

	public record VirusCreate(String name, int mask) implements CustomPacketPayload {
		public static final Type<VirusCreate> TYPE = new Type<>(ImplantsOfDesire.id("virus_create"));
		public static final StreamCodec<RegistryFriendlyByteBuf, VirusCreate> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, VirusCreate::name, ByteBufCodecs.VAR_INT, VirusCreate::mask, VirusCreate::new);

		@Override
		public Type<VirusCreate> type() {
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
