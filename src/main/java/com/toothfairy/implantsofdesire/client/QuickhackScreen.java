package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.Script;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Pick a script for the creature under the crosshair. */
public class QuickhackScreen extends Screen {
	private static final int ROW = 24;
	private static final int WIDTH = 170;
	private LivingEntity target;

	public QuickhackScreen() {
		super(Component.translatable("screen.implants_of_desire.quickhacks"));
	}

	@Override
	protected void init() {
		Entity camera = minecraft.getCameraEntity();
		if (camera == null || target != null) {
			return;
		}
		Vec3 from = camera.getEyePosition();
		Vec3 reach = camera.getViewVector(1.0F).scale(40.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(camera, from, from.add(reach),
				camera.getBoundingBox().expandTowards(reach).inflate(1.0),
				entity -> entity instanceof LivingEntity && entity.isPickable(), 40.0 * 40.0);
		if (hit != null && minecraft.player.hasLineOfSight(hit.getEntity())) {
			target = (LivingEntity) hit.getEntity();
		}
	}

	private List<Script> scripts() {
		List<Script> list = new ArrayList<>();
		for (String id : ClientState.deck().scripts()) {
			Script script = Script.byId(id);
			if (script != null) {
				list.add(script);
			}
		}
		return list;
	}

	private int top() {
		return Math.max(40, height / 2 - scripts().size() * ROW / 2);
	}

	private int cost(Script script) {
		return script.cost(target == null ? 20.0F : target.getMaxHealth(), 0);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x50200008);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Network.DeckState deck = ClientState.deck();
		graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.ram", deck.ram(), deck.maxRam()),
				width / 2, 8, 0xFFFF4055);
		Bars.draw(graphics, width / 2 - 80, 19, 160, 12, Math.max(1, deck.maxRam()),
				deck.ram() / (float) Math.max(1, deck.maxRam()), i -> 0xFF35D1C5);
		graphics.drawString(font, title, 12, top() - 12, 0xFF35D1C5);
		int y = top();
		for (Script script : scripts()) {
			boolean ready = target != null && deck.ram() >= cost(script);
			boolean hover = mouseX >= 12 && mouseX < 12 + WIDTH && mouseY >= y && mouseY < y + ROW - 2;
			Bars.frame(graphics, 12, y, WIDTH, ROW - 2, hover && ready ? 0xFF35D1C5 : Bars.FRAME);
			graphics.drawString(font, Component.translatable("script.implants_of_desire." + script.id()), 18, y + 7,
					ready ? 0xFFE8F8F8 : 0xFF806068);
			graphics.drawString(font, String.valueOf(cost(script)), 12 + WIDTH - 14, y + 7, ready ? 0xFF35D1C5 : 0xFFFF2038);
			y += ROW;
		}
		Component name = target == null ? Component.translatable("screen.implants_of_desire.no_target")
				: target.getDisplayName().copy().append("  " + Math.round(target.getHealth()) + " / " + Math.round(target.getMaxHealth()));
		graphics.drawCenteredString(font, name, width / 2, height - 30, 0xFFFF8090);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int row = (int) Math.floor((mouseY - top()) / ROW);
		List<Script> scripts = scripts();
		if (button == 0 && target != null && mouseX >= 12 && mouseX < 12 + WIDTH && row >= 0 && row < scripts.size()) {
			ClientPlayNetworking.send(new Network.Hack(scripts.get(row).id(), target.getId()));
			onClose();
		}
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
