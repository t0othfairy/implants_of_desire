package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Surface;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Turns smoothly from one surface to another, the same for camera and model. */
public final class SurfaceView {
	public static final class View {
		public final Quaternionf rotation = new Quaternionf();
		public Vec3 feet = Vec3.ZERO;
		private long time = Util.getMillis();

		public boolean flat() {
			return feet.lengthSqr() < 0.0004 && Math.abs(rotation.w) > 0.9999F;
		}
	}

	private static final Map<Player, View> VIEWS = new WeakHashMap<>();

	public static View of(Player player) {
		View view = VIEWS.computeIfAbsent(player, key -> new View());
		long now = Util.getMillis();
		float step = 1.0F - (float) Math.exp(-(now - view.time) / 90.0);
		view.time = now;
		int surface = Surface.of(player);
		view.rotation.slerp(Surface.rotation(surface), step);
		view.feet = view.feet.lerp(Surface.feet(player, surface), step);
		return view;
	}
}
