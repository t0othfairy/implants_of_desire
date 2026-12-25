package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.Script;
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
		Vec3 eye = client.player.getEyePosition();
		Vec3 look = client.player.getViewVector(1.0F);
		LivingEntity best = null;
		double bestDot = 0.96;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof LivingEntity living && ClientState.isTarget(entity.getId()) && living.isAlive()
					&& client.player.hasLineOfSight(living)) {
				double dot = living.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
				if (dot > bestDot) {
					bestDot = dot;
					best = living;
				}
			}
		}
		return best;
	}

	/** Returns true if the click was used up by the script mode. */
	static boolean click() {
		if (!active()) {
			return false;
		}
		LivingEntity target = target();
		List<Script> scripts = scripts();
		if (target != null && selected < scripts.size()) {
			ClientPlayNetworking.send(new Network.Hack(scripts.get(selected).id(), target.getId()));
		}
		return true;
	}

	static boolean highlighted(Entity entity) {
		return active() && ClientState.isTarget(entity.getId());
	}

	public static boolean isHighlighted(Entity entity) {
		return highlighted(entity);
	}

	/** A translucent red fill over every hackable creature; the thin outline is the game's glow. */
	@SuppressWarnings("unchecked")
	static void renderWorld(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (!active() || client.level == null || context.consumers() == null) {
			return;
		}
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.camera().getPosition();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !ClientState.isTarget(entity.getId())) {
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
			graphics.fill(x, y, x + 150, y + 20, chosen ? 0x90105058 : 0x60100306);
			graphics.renderOutline(x, y, 150, 20, chosen ? 0xC035D1C5 : 0x90FF2A45);
			graphics.drawString(client.font, Component.translatable("script.implants_of_desire." + script.id()),
					x + 6, y + 6, deck.ram() >= cost ? 0xFFE8F8F8 : 0xFF907078);
			graphics.drawString(client.font, String.valueOf(cost), x + 136, y + 6, deck.ram() >= cost ? 0xFF35D1C5 : 0xFFFF2038);
			y += 23;
		}
		graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.script_help"), 8, y + 2, 0xFF906068);
	}
}
