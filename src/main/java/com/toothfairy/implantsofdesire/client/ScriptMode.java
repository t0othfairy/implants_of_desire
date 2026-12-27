package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.Script;
import com.toothfairy.implantsofdesire.Program;
import com.toothfairy.implantsofdesire.ImplantData;
import com.toothfairy.implantsofdesire.PartType;
import net.minecraft.world.entity.player.Player;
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
		active = !active;
	}

	/** Without a deck the wheel keeps changing hotbar slots. */
	public static boolean canScroll() {
		return canHack();
	}

	static boolean canHack() {
		return ClientState.deck().maxRam() > 0;
	}

	private static List<Program> scripts() {
		return ClientState.deck().scripts().stream().map(Program::of).filter(Objects::nonNull).toList();
	}

	public static void scroll(double amount) {
		int count = scripts().size();
		if (count > 0 && amount != 0 && canHack()) {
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
		if (!active() || !canHack()) {
			return false;
		}
		List<Program> scripts = scripts();
		if (selected >= scripts.size()) {
			return true;
		}
		Program script = scripts.get(selected);
		LivingEntity target = script.kind() == Script.Kind.ENEMY ? target() : null;
		BlockPos pos = script.kind() == Script.Kind.DEVICE ? device() : null;
		if (script.kind() == Script.Kind.SELF || target != null || pos != null) {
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

	/** Any living thing under the crosshair can be scanned. */
	private static LivingEntity scanned() {
		Minecraft client = Minecraft.getInstance();
		Entity camera = client.getCameraEntity();
		if (client.level == null || camera == null) {
			return null;
		}
		Vec3 eye = camera.getEyePosition();
		Vec3 look = camera.getViewVector(1.0F);
		LivingEntity best = null;
		double bestDot = 0.97;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof LivingEntity living && living != camera && living.isAlive() && !living.isInvisible()
					&& living.distanceTo(camera) < 40) {
				double dot = living.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
				if (dot > bestDot && visible(eye, living)) {
					bestDot = dot;
					best = living;
				}
			}
		}
		return best;
	}

	static void renderHud(GuiGraphics graphics) {
		if (!active()) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		// The greenish tint of the scanner and its corner marks.
		graphics.fill(0, 0, width, height, 0x1830A060);
		for (int[] corner : new int[][] {{6, 6, 1, 1}, {width - 6, 6, -1, 1}, {6, height - 6, 1, -1}, {width - 6, height - 6, -1, -1}}) {
			graphics.fill(Math.min(corner[0], corner[0] + 24 * corner[2]), corner[1], Math.max(corner[0], corner[0] + 24 * corner[2]),
					corner[1] + 1, 0xC0FF2A45);
			graphics.fill(corner[0], Math.min(corner[1], corner[1] + 24 * corner[3]), corner[0] + 1,
					Math.max(corner[1], corner[1] + 24 * corner[3]), 0xC0FF2A45);
		}
		LivingEntity target = canHack() && target() != null ? target() : scanned();
		renderData(graphics, target);
		if (canHack()) {
			renderScripts(graphics, target);
		}
	}

	private static Component text(String key, Object... args) {
		return Component.translatable("scan.implants_of_desire." + key, args);
	}

	/** The data panel on the right. */
	private static void renderData(GuiGraphics graphics, LivingEntity target) {
		var font = Minecraft.getInstance().font;
		int panel = Math.min(150, graphics.guiWidth() / 3);
		int x = graphics.guiWidth() - panel - 10;
		int y = graphics.guiHeight() / 2 - 82;
		graphics.fill(x, y, x + panel, y + 164, 0xB0200810);
		graphics.renderOutline(x, y, panel, 164, 0xC0FF2A45);
		graphics.fill(x, y, x + 56, y + 14, 0xC0501018);
		graphics.drawString(font, text("data"), x + 5, y + 3, 0xFF35D1C5);
		if (canHack()) {
			graphics.drawString(font, text("hack"), x + 64, y + 3, 0xFFFF4055);
		}
		if (target == null) {
			graphics.drawString(font, text("no_target"), x + 6, y + 24, 0xFF906068);
			return;
		}
		List<String> slots = target instanceof Player player ? ClientState.slots(player.getUUID()) : List.of();
		long count = slots.stream().filter(slot -> !slot.isEmpty()).count();
		boolean military = slots.stream().map(slot -> ImplantsOfDesire.IMPLANTS.get(ImplantData.idOf(slot)))
				.anyMatch(implant -> implant != null && implant.level >= 5);
		// Mobs do not tell their implants; the network only says that they have some.
		boolean augmented = !(target instanceof Player) && ClientState.isTarget(target.getId());
		int percent = (int) Math.round(count * 100.0 / Math.max(1, PartType.TOTAL));
		float power = target.getMaxHealth() + target.getArmorValue() * 2 + count * 8;
		String danger = military || power >= 120 ? "extreme" : power >= 60 ? "high" : power >= 30 ? "medium" : "low";
		graphics.drawString(font, text("results"), x + 6, y + 20, 0xFF906068);
		graphics.drawString(font, font.plainSubstrByWidth(target.getDisplayName().getString(), panel - 12), x + 6, y + 31, 0xFFF2C14E);
		int line = y + 46;
		Component ware = military ? text("military", count) : count > 0 ? text("civil", count) : augmented ? text("unknown") : text("none");
		Object[][] rows = {{"health", Component.literal(Math.round(target.getHealth()) + " / " + Math.round(target.getMaxHealth()))},
				{"armor", Component.literal(String.valueOf(target.getArmorValue()))}, {"cyberware", ware},
				{"mods", Component.literal(percent + "%")}, {"danger", text(danger)}};
		for (Object[] row : rows) {
			graphics.drawString(font, text((String) row[0]), x + 6, line, 0xFFFF4055);
			graphics.drawString(font, font.plainSubstrByWidth(((Component) row[1]).getString(), panel - 14), x + 10, line + 10, 0xFFF2C14E);
			line += 22;
		}
		if (danger.equals("extreme")) {
			graphics.drawWordWrap(font, text("warning"), x, y + 168, panel, 0xFFFF2A45);
		}
	}

	/** Deck memory on top and the quickhacks on the left. */
	private static void renderScripts(GuiGraphics graphics, LivingEntity target) {
		var font = Minecraft.getInstance().font;
		Network.DeckState deck = ClientState.deck();
		int width = graphics.guiWidth();
		graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.ram", deck.ram(), deck.maxRam()),
				width / 2, 22, 0xFFFF4055);
		for (int i = 0; i < deck.maxRam(); i++) {
			int x = width / 2 - deck.maxRam() * 3 + i * 6;
			graphics.fill(x, 33, x + 4, 47, i < deck.ram() ? 0xD035D1C5 : 0x50FF2A45);
		}
		List<Program> scripts = scripts();
		int y = Math.max(30, graphics.guiHeight() / 2 - scripts.size() * 13);
		graphics.drawString(font, Component.translatable("screen.implants_of_desire.quickhacks"), 8, y - 12, 0xFF35D1C5);
		List<Integer> cooldowns = deck.cooldowns();
		for (int i = 0; i < scripts.size(); i++) {
			Program program = scripts.get(i);
			int cost = program.cost(target == null ? 20.0F : target.getMaxHealth(), 0);
			int wait = i < cooldowns.size() ? (cooldowns.get(i) + 19) / 20 : 0;
			boolean chosen = i == selected;
			boolean ready = deck.ram() >= cost && wait == 0;
			int x = chosen ? 14 : 8;
			graphics.fill(x, y, x + 156, y + 23, chosen ? 0xA0105860 : 0x70100306);
			graphics.renderOutline(x, y, 156, 23, chosen ? 0xE035D1C5 : 0x8035D1C5);
			String icon = program.script() == null ? "virus" : "script_" + program.id();
			graphics.blit(ImplantsOfDesire.id("textures/item/" + icon + ".png"), x + 137, y + 3, 0, 0, 16, 16, 16, 16);
			String name = program.script() == null ? program.name()
					: Component.translatable("script.implants_of_desire." + program.id()).getString();
			graphics.drawString(font, font.plainSubstrByWidth(name, 114), x + 5, y + 3,
					ready ? 0xFF000000 | ScriptItem.COLORS[program.level() - 1] : 0xFF907078);
			graphics.drawString(font, wait > 0 ? Component.literal(wait + "s") : ready ? text("ready") : Component.empty(),
					x + 5, y + 13, 0xFF35D1C5);
			graphics.drawString(font, String.valueOf(cost), x + 122, y + 8, ready ? 0xFF35D1C5 : 0xFFFF2038);
			y += 26;
		}
		graphics.drawString(font, Component.translatable("hud.implants_of_desire.script_help"), 8, y + 2, 0xFF906068);
	}
}
