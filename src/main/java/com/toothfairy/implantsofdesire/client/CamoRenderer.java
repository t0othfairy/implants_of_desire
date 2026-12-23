package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws camouflaged players as a distortion of the picture behind them. */
public final class CamoRenderer {
	/** True while the world is drawn, so that menus still show the player. */
	public static boolean renderingWorld;

	private static ShaderInstance shader;
	private static RenderTarget copy;
	/** When each player last moved sharply. */
	private static final Map<UUID, Long> SHARP = new HashMap<>();

	static void register() {
		CoreShaderRegistrationCallback.EVENT.register(context -> context.register(ImplantsOfDesire.id("camo"),
				DefaultVertexFormat.NEW_ENTITY, program -> shader = program));
		WorldRenderEvents.START.register(context -> renderingWorld = true);
		WorldRenderEvents.END.register(context -> renderingWorld = false);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(CamoRenderer::render);
	}

	private static void render(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (shader == null || client.level == null) {
			return;
		}
		boolean copied = false;
		for (AbstractClientPlayer player : client.level.players()) {
			if (!ClientState.hidden(player.getUUID()) || player.isInvisible() || player.isSpectator()
					|| player == client.getCameraEntity() && !context.camera().isDetached()) {
				continue;
			}
			if (!copied) {
				copyScreen(client.getMainRenderTarget());
				copied = true;
			}
			draw(context, player, (PlayerRenderer) client.getEntityRenderDispatcher().getRenderer(player));
		}
	}

	private static void copyScreen(RenderTarget main) {
		if (copy == null || copy.width != main.width || copy.height != main.height) {
			if (copy != null) {
				copy.destroyBuffers();
			}
			copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
		}
		GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
		GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
		GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, 16384, 9728);
		main.bindWrite(false);
	}

	private static void draw(WorldRenderContext context, AbstractClientPlayer player, PlayerRenderer renderer) {
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.camera().getPosition();
		Vec3 position = player.getPosition(partial);
		float bodyYaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
		float headYaw = Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot) - bodyYaw;

		PlayerModel<AbstractClientPlayer> model = renderer.getModel();
		model.setAllVisible(true);
		model.young = false;
		model.crouching = player.isCrouching();
		model.riding = player.isPassenger();
		model.attackTime = player.getAttackAnim(partial);
		float swing = player.walkAnimation.position(partial);
		float amount = Math.min(1.0F, player.walkAnimation.speed(partial));
		model.prepareMobModel(player, swing, amount, partial);
		model.setupAnim(player, swing, amount, player.tickCount + partial, headYaw, player.getViewXRot(partial));

		PoseStack pose = new PoseStack();
		pose.translate(position.x - camera.x, position.y - camera.y - (player.isCrouching() ? 0.125 : 0.0), position.z - camera.z);
		pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
		pose.scale(-0.9375F, -0.9375F, 0.9375F);
		pose.translate(0.0F, -1.501F, 0.0F);

		// Calm: barely visible. Moving: stronger. Sharp movement: the outline shows for a moment.
		double speed = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo).length();
		float motion = (float) Math.min(1.0, speed * 3.0);
		long now = Util.getMillis();
		if (speed > 0.34 || player.swinging || Math.abs(Mth.wrapDegrees(player.yHeadRot - player.yHeadRotO)) > 25.0F) {
			SHARP.put(player.getUUID(), now);
		}
		float sharp = Math.max(0.0F, 1.0F - (now - SHARP.getOrDefault(player.getUUID(), 0L)) / 350.0F);
		float fade = Math.min(1.0F, ClientState.camoAge(player.getUUID()) / (float) ClientState.CAMO_FADE_MILLIS);
		float solid = ClientState.camo(player.getUUID()) ? 1.0F - fade : fade;
		float damage = ClientState.damage(player.getUUID());

		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
		model.renderToBuffer(pose, builder, 15728880, OverlayTexture.NO_OVERLAY, -1);

		shader.safeGetUniform("Strength").set(0.008F + 0.022F * motion);
		shader.safeGetUniform("Motion").set(motion);
		shader.safeGetUniform("Reveal").set(Math.max(solid, sharp * 0.22F));
		shader.safeGetUniform("Damage").set(damage);
		RenderSystem.setShader(() -> shader);
		RenderSystem.setShaderTexture(0, copy.getColorTextureId());
		RenderSystem.setShaderTexture(1, player.getSkin().texture());
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		RenderSystem.disableCull();
		BufferUploader.drawWithShader(builder.buildOrThrow());
		RenderSystem.enableCull();
	}
}
