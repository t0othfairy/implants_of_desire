package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.Script;
import com.toothfairy.implantsofdesire.ScriptItem;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A translucent overlay while the player keeps walking and aiming: wheel picks a script, click runs it. */
public final class ScriptMode {
	private static boolean active;
	private static int selected;

	public static boolean active() {
		return active && Minecraft.getInstance().screen == null;
	}

	static void toggle() {
		active = !active && ClientState.deck().maxRam() > 0;
	}

	private static List<Script> scripts() {
		return ClientState.deck().scripts().stream().map(Script::byId).filter(Objects::nonNull).toList();
	}

	public static void scroll(double amount) {
		int count = scripts().size();
		if (count > 0 && amount != 0) {
			selected = Math.floorMod(selected - (int) Math.signum(amount), count);
		}
	}

	/** The hackable creature closest to the crosshair. */
	private static LivingEntity target() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return null;
		}
		Entity camera = client.getCameraEntity();
		Vec3 eye = camera.getEyePosition();
		Vec3 look = camera.getViewVector(1.0F);
		LivingEntity best = null;
		double bestDot = 0.96;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof LivingEntity living && ClientState.isTarget(entity.getId()) && living.isAlive()
					&& living != camera && (ClientState.querying() || visible(eye, living))) {
				double dot = living.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
				if (dot > bestDot) {
					bestDot = dot;
					best = living;
				}
			}
		}
		return best;
	}

	/** The network device closest to the crosshair. */
	private static BlockPos device() {
		Minecraft client = Minecraft.getInstance();
		Entity camera = client.getCameraEntity();
		if (client.level == null || camera == null) {
			return null;
		}
		Vec3 eye = camera.getEyePosition();
		Vec3 look = camera.getViewVector(1.0F);
		BlockPos best = null;
		double bestDot = 0.96;
		for (BlockPos pos : ClientState.devices()) {
			Vec3 to = Vec3.atCenterOf(pos).subtract(eye);
			double dot = to.normalize().dot(look);
			if (dot > bestDot && to.length() < 64) {
				bestDot = dot;
				best = pos;
			}
		}
		return best;
	}

	private static boolean visible(Vec3 eye, LivingEntity target) {
		Minecraft client = Minecraft.getInstance();
		return client.level.clip(new ClipContext(eye, target.getEyePosition(), ClipContext.Block.VISUAL,
				ClipContext.Fluid.NONE, client.player)).getType() == HitResult.Type.MISS;
	}

	/** Returns true if the click was used up by the script mode. */
	static boolean click() {
		if (!active()) {
			return false;
		}
		List<Script> scripts = scripts();
		if (selected >= scripts.size()) {
			return true;
		}
		Script script = scripts.get(selected);
		LivingEntity target = script.kind == Script.Kind.ENEMY ? target() : null;
		BlockPos pos = script.kind == Script.Kind.DEVICE ? device() : null;
		if (script.kind == Script.Kind.SELF || target != null || pos != null) {
			ClientPlayNetworking.send(new Network.Hack(script.id(), target == null ? 0 : target.getId(),
					pos == null ? 0L : pos.asLong()));
		}
		return true;
	}

	/** Creatures to outline: the hackable ones in sight, everything while querying, and a traced hacker. */
	static boolean highlighted(Entity entity) {
		if (ClientState.revealed(entity.getId())) {
			return true;
		}
		LocalPlayer player = Minecraft.getInstance().player;
		return ClientState.isTarget(entity.getId()) && player != null
				&& (ClientState.querying() || active() && player.hasLineOfSight(entity));
	}

	static boolean highlighted(Entity entity) {
		return active() && ClientState.isTarget(entity.getId());
	}

	public static boolean isHighlighted(Entity entity) {
		return highlighted(entity);
	}

	/** Red translucent fill over creatures (their thin outline is the game's glow) and boxes around devices. */
	@SuppressWarnings("unchecked")
	static void renderWorld(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || context.consumers() == null) {
			return;
		}
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.camera().getPosition();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !highlighted(entity)) {
				continue;
			}
			Vec3 at = living.getPosition(partial).subtract(camera);
			EntityRenderer<LivingEntity> renderer =
					(EntityRenderer<LivingEntity>) client.getEntityRenderDispatcher().getRenderer(living);
			ResourceLocation texture = renderer.getTextureLocation(living);
			ModelCapture model = ModelCapture.of(renderer, living, texture, partial, new PoseStack(), 0, 0, 0);
			model.draw(context.consumers().getBuffer(RenderType.entityTranslucentEmissive(texture)),
					at.x, at.y, at.z, 0x80FF1028, 0, 0);
		}
		if (!active() && !ClientState.querying()) {
			return;
		}
		PoseStack pose = new PoseStack();
		for (BlockPos pos : ClientState.devices()) {
			AABB box = new AABB(pos).inflate(0.01).move(camera.scale(-1));
			DebugRenderer.renderFilledBox(pose, context.consumers(), box, 1.0F, 0.06F, 0.16F, 0.25F);
			if (ClientState.querying()) {
				outlineThroughWalls(box);
			} else {
				LevelRenderer.renderLineBox(pose, context.consumers().getBuffer(RenderType.lines()), box, 1.0F, 0.06F, 0.16F, 1.0F);
			}
		}
	}

	private static void outlineThroughWalls(AABB box) {
		BufferBuilder lines = Tesselator.getInstance().begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
		double[][] corners = {{box.minX, box.minY, box.minZ}, {box.maxX, box.minY, box.minZ}, {box.maxX, box.minY, box.maxZ},
				{box.minX, box.minY, box.maxZ}};
		for (int i = 0; i < 4; i++) {
			double[] a = corners[i];
			double[] b = corners[(i + 1) % 4];
			for (double y : new double[] {box.minY, box.maxY}) {
				lines.addVertex((float) a[0], (float) y, (float) a[2]).setColor(0xFFFF1028);
				lines.addVertex((float) b[0], (float) y, (float) b[2]).setColor(0xFFFF1028);
			}
			lines.addVertex((float) a[0], (float) box.minY, (float) a[2]).setColor(0xFFFF1028);
			lines.addVertex((float) a[0], (float) box.maxY, (float) a[2]).setColor(0xFFFF1028);
		}
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		RenderSystem.disableDepthTest();
		BufferUploader.drawWithShader(lines.buildOrThrow());
		RenderSystem.enableDepthTest();
	}

	static void renderHud(GuiGraphics graphics) {
		if (!active()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		Network.DeckState deck = ClientState.deck();
		int width = graphics.guiWidth();
		graphics.drawCenteredString(client.font,
				Component.translatable("screen.implants_of_desire.ram", deck.ram(), deck.maxRam()), width / 2, 24, 0xFFFF4055);
		Bars.draw(graphics, width / 2 - 70, 35, 140, 10, Math.max(1, deck.maxRam()),
				deck.ram() / (float) Math.max(1, deck.maxRam()), i -> 0xFF35D1C5);
		LivingEntity target = target();
		graphics.drawCenteredString(client.font, target == null ? Component.translatable("hud.implants_of_desire.no_target")
				: target.getDisplayName().copy().append("  " + Math.round(target.getHealth()) + " / "
						+ Math.round(target.getMaxHealth())), width / 2, 50, 0xFF35D1C5);
		List<Script> scripts = scripts();
		int y = graphics.guiHeight() / 2 - scripts.size() * 11;
		graphics.drawString(client.font, Component.translatable("screen.implants_of_desire.quickhacks"), 8, y - 12, 0xFF35D1C5);
		for (int i = 0; i < scripts.size(); i++) {
			Script script = scripts.get(i);
			int cost = script.cost(target == null ? 20.0F : target.getMaxHealth(), 0);
			boolean chosen = i == selected;
			int x = chosen ? 14 : 8;
			List<Integer> cooldowns = deck.cooldowns();
			int wait = i < cooldowns.size() ? (cooldowns.get(i) + 19) / 20 : 0;
			graphics.fill(x, y, x + 150, y + 20, chosen ? 0x90105058 : 0x60100306);
			graphics.renderOutline(x, y, 150, 20, chosen ? 0xC035D1C5 : 0x90FF2A45);
			graphics.blit(ImplantsOfDesire.id("textures/item/script_" + script.id() + ".png"), x + 2, y + 2, 0, 0, 16, 16, 16, 16);
			graphics.drawString(client.font, client.font.plainSubstrByWidth(
					Component.translatable("script.implants_of_desire." + script.id()).getString(), wait > 0 ? 92 : 112),
					x + 21, y + 6, deck.ram() >= cost && wait == 0 ? 0xFF000000 | ScriptItem.COLORS[script.level - 1] : 0xFF907078);
			if (wait > 0) {
				graphics.drawString(client.font, wait + "s", x + 115, y + 6, 0xFF907078);
			}
			graphics.drawString(client.font, String.valueOf(cost), x + 136, y + 6, deck.ram() >= cost ? 0xFF35D1C5 : 0xFFFF2038);
			y += 23;
		}
		graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.script_help"), 8, y + 2, 0xFF906068);
	}
}
