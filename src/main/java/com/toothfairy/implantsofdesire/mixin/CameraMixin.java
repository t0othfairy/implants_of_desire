package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.SurfaceView;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The view turns with the surface under the player's feet. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private Vec3 position;
	@Shadow
	@Final
	private Quaternionf rotation;
	@Shadow
	@Final
	private Vector3f forwards;
	@Shadow
	@Final
	private Vector3f up;
	@Shadow
	@Final
	private Vector3f left;
	@Shadow
	private float eyeHeight;
	@Shadow
	private float eyeHeightOld;

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Inject(method = "setup", at = @At("TAIL"))
	private void implants$surface(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick,
			CallbackInfo info) {
		if (!(entity instanceof Player player)) {
			return;
		}
		SurfaceView.View view = SurfaceView.of(player);
		if (view.flat()) {
			return;
		}
		double height = Mth.lerp(partialTick, eyeHeightOld, eyeHeight);
		Vec3 base = player.getPosition(partialTick);
		// Keep the third person distance, but turned.
		Vector3f offset = view.rotation.transform(new Vector3f((float) (position.x - base.x),
				(float) (position.y - base.y - height), (float) (position.z - base.z)));
		Vector3f eye = view.rotation.transform(new Vector3f(0, (float) height, 0));
		Vec3 wanted = base.add(view.feet).add(eye.x + offset.x, eye.y + offset.y, eye.z + offset.z);
		// Do not let the eyes end up inside a block.
		Vec3 centre = base.add(0, player.getBbHeight() / 2, 0);
		HitResult hit = level.clip(new ClipContext(centre, wanted, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.MISS) {
			wanted = hit.getLocation().add(centre.subtract(hit.getLocation()).normalize().scale(0.15));
		}
		setPosition(wanted);
		rotation.premul(view.rotation);
		view.rotation.transform(forwards);
		view.rotation.transform(up);
		view.rotation.transform(left);
	}
}
