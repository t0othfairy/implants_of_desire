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
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.lwjgl.opengl.GL11;

/**
 * Draws a camouflaged player as a distortion of the picture behind them. It happens at the moment the game
 * draws the player, into whatever picture is being made, so that camera mods see it too.
 */
public final class CamoRenderer {
	/** True while a menu draws the player, which then looks as usual. */
	public static boolean inMenu;

	private static ShaderInstance shader;
	private static RenderTarget copy;
	/** When each player last moved sharply. */
	private static final Map<UUID, Long> SHARP = new HashMap<>();

	private record Pending(ModelCapture model, ResourceLocation skin, Matrix4f view, Matrix4f projection,
			float strength, float motion, float reveal, float damage) {
	}

	private static final List<Pending> PENDING = new ArrayList<>();

	/** Called after the world, with its shader pack, has been drawn. */
	public static void drawPending() {
		if (PENDING.isEmpty() || shader == null) {
			PENDING.clear();
			return;
		}
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		main.bindWrite(true);
		copyScreen(main.frameBufferId, main.width, main.height);
		Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorting sorting = RenderSystem.getVertexSorting();
		Matrix4fStack view = RenderSystem.getModelViewStack();
		for (Pending pending : PENDING) {
			view.pushMatrix();
			view.set(pending.view());
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(pending.projection(), VertexSorting.DISTANCE_TO_ORIGIN);
			BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
			pending.model().draw(builder, 0, 0, 0, -1, 0, 0);
			shader.safeGetUniform("Strength").set(pending.strength());
			shader.safeGetUniform("Motion").set(pending.motion());
			shader.safeGetUniform("Reveal").set(pending.reveal());
			shader.safeGetUniform("Damage").set(pending.damage());
			RenderSystem.setShader(() -> shader);
			RenderSystem.setShaderTexture(0, copy.getColorTextureId());
			RenderSystem.setShaderTexture(1, pending.skin());
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
			RenderSystem.disableBlend();
			RenderSystem.enableDepthTest();
			RenderSystem.disableCull();
			// The pack's depth may differ a little from ours.
			RenderSystem.enablePolygonOffset();
			RenderSystem.polygonOffset(-1.0F, -10.0F);
			BufferUploader.drawWithShader(builder.buildOrThrow());
			RenderSystem.polygonOffset(0.0F, 0.0F);
			RenderSystem.disablePolygonOffset();
			RenderSystem.enableCull();
			view.popMatrix();
			RenderSystem.applyModelViewMatrix();
		}
		RenderSystem.setProjectionMatrix(projection, sorting);
		PENDING.clear();
	}

	static void register() {
		CoreShaderRegistrationCallback.EVENT.register(context -> context.register(ImplantsOfDesire.id("camo"),
				DefaultVertexFormat.NEW_ENTITY, program -> shader = program));
	}

	public static void draw(AbstractClientPlayer player, double x, double y, double z, float partial,
			PoseStack pose, MultiBufferSource buffers) {
		if (shader == null || player.isInvisible() || player.isSpectator() || Shaderpacks.shadowPass()) {
			return;
		}
		PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
		ModelCapture model = ModelCapture.of(renderer, player, partial, pose, x, y, z);
		if (model.isEmpty()) {
			return;
		}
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

		boolean mainView = Minecraft.getInstance().getEntityRenderDispatcher().camera
				== Minecraft.getInstance().gameRenderer.getMainCamera();
		if (Shaderpacks.inUse() && mainView) {
			// Shader packs replace custom shaders while the world is drawn, so wait until they are done.
			PENDING.add(new Pending(model, player.getSkin().texture(), new Matrix4f(RenderSystem.getModelViewMatrix()),
					new Matrix4f(RenderSystem.getProjectionMatrix()), 0.008F + 0.022F * motion, motion,
					Math.max(solid, sharp * 0.22F), damage));
			return;
		}
		if (Shaderpacks.inUse()) {
			// Shader packs replace custom shaders, so draw a faint rippling ghost they understand.
			int alpha = Math.max(30, (int) (255 * Math.max(solid, 0.12F + 0.1F * motion + 0.2F * sharp + 0.4F * damage)));
			int tint = damage > 0 ? 0xFF8080 : solid > 0.5F ? 0xFFFFFF : 0xC0E8F0;
			model.draw(buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture())), 0, 0, 0,
					Math.min(255, alpha) << 24 | tint, 0.012F + 0.02F * motion, now / 130.0F);
			return;
		}

		// Everything drawn so far has to be on screen before we copy it.
		if (buffers instanceof MultiBufferSource.BufferSource source) {
			source.endBatch();
		}
		int target = GL11.glGetInteger(0x8CA6); // the framebuffer being drawn into
		int[] view = new int[4];
		GL11.glGetIntegerv(GL11.GL_VIEWPORT, view);
		if (view[2] <= 0 || view[3] <= 0) {
			return;
		}
		copyScreen(target, view[2], view[3]);

		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
		model.draw(builder, 0, 0, 0, -1, 0, 0);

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

	private static void copyScreen(int target, int width, int height) {
		if (copy == null || copy.width != width || copy.height != height) {
			if (copy != null) {
				copy.destroyBuffers();
			}
			copy = new TextureTarget(width, height, false, Minecraft.ON_OSX);
		}
		GlStateManager._glBindFramebuffer(36008, target);
		GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
		GlStateManager._glBlitFrameBuffer(0, 0, width, height, 0, 0, width, height, 16384, 9728);
		GlStateManager._glBindFramebuffer(36160, target);
		RenderSystem.viewport(0, 0, width, height);
	}
}
