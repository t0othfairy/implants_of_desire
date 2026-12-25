package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/** Devices that talk or hold energy are on the local network; links reach 30 blocks. */
final class LocalNetwork {
	private static final double LINK = 30.0;
	private static final Object ENERGY = energy();

	/** The energy lookup of Team Reborn Energy, used by most Fabric tech mods, if present. */
	private static Object energy() {
		try {
			return Class.forName("team.reborn.energy.api.EnergyStorage").getField("SIDED").get(null);
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	@SuppressWarnings("unchecked")
	static boolean isDevice(ServerLevel level, BlockEntity entity) {
		String mod = BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).getNamespace();
		if (mod.equals("securitycraft") || mod.equals("vista")) {
			return true;
		}
		if (ENERGY != null) {
			BlockApiLookup<Object, Direction> lookup = (BlockApiLookup<Object, Direction>) ENERGY;
			for (Direction side : Direction.values()) {
				if (lookup.find(level, entity.getBlockPos(), entity.getBlockState(), entity, side) != null) {
					return true;
				}
			}
		}
		return false;
	}

	/** The network reachable from here: devices within 30 blocks, then their neighbours, and so on. */
	static List<BlockPos> around(ServerLevel level, BlockPos from) {
		List<BlockPos> candidates = new ArrayList<>();
		int cx = from.getX() >> 4;
		int cz = from.getZ() >> 4;
		for (int x = cx - 6; x <= cx + 6; x++) {
			for (int z = cz - 6; z <= cz + 6; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					if (isDevice(level, entity)) {
						candidates.add(entity.getBlockPos());
					}
				}
			}
		}
		List<BlockPos> network = new ArrayList<>();
		List<BlockPos> frontier = new ArrayList<>(List.of(from));
		for (int i = 0; i < frontier.size() && network.size() < 200; i++) {
			BlockPos node = frontier.get(i);
			candidates.removeIf(device -> {
				if (device.distSqr(node) > LINK * LINK) {
					return false;
				}
				network.add(device);
				frontier.add(device);
				return true;
			});
		}
		return network;
	}
}
