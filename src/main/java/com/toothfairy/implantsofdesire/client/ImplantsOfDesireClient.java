package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantChairBlock;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.toothfairy.implantsofdesire.Network;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import com.toothfairy.implantsofdesire.Social;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;

public class ImplantsOfDesireClient implements ClientModInitializer {
	static KeyMapping radialKey;

	@Override
	public void onInitializeClient() {
		radialKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.implants_of_desire.radial",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.implants_of_desire"));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (radialKey.consumeClick()) {
				if (client.player == null || client.screen != null) {
					continue;
				}
				// Without any active implant there is nothing to show.
				if (!RadialScreen.installed(client.player.getUUID()).isEmpty()) {
					client.setScreen(new RadialScreen());
				}
			}
		});
		KeyMapping terminalKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.implants_of_desire.terminal",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.implants_of_desire"));
		KeyMapping scriptKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.implants_of_desire.scripts",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_CAPS_LOCK, "key.categories.implants_of_desire"));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (scriptKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					ScriptMode.toggle();
				}
			}
			while (terminalKey.consumeClick()) {
				if (client.player == null || client.screen != null) {
					continue;
				}
				if (com.toothfairy.implantsofdesire.ImplantData.hasEyes(ClientState.slots(client.player.getUUID()))) {
					client.setScreen(new com.toothfairy.implantsofdesire.client.terminal.TerminalScreen(terminalKey::matches));
				} else {
					client.player.displayClientMessage(net.minecraft.network.chat.Component
							.translatable("screen.implants_of_desire.need_eyes"), true);
				}
			}
		});
		WorldRenderEvents.AFTER_ENTITIES.register(ScriptMode::renderWorld);
		ClientPlayNetworking.registerGlobalReceiver(Network.Devices.TYPE, (payload, context) -> ClientState.devices(payload.positions()));
		ClientPlayNetworking.registerGlobalReceiver(Network.Effect.TYPE, (payload, context) -> {
			ClientState.effect(payload);
			if (payload.kind() == Network.Effect.PSYCHOSIS) {
				Mirages.burst(context.client());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Network.Targets.TYPE, (payload, context) -> ClientState.targets(payload.entities()));
		ClientPlayNetworking.registerGlobalReceiver(Network.NetState.TYPE, (payload, context) -> ClientState.net(payload.json()));
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> sender.sendPacket(new Network.CallEyes(EyeConfig.loadCalls())));
		ClientPlayNetworking.registerGlobalReceiver(Network.DeckState.TYPE, (payload, context) -> ClientState.deck(payload));
		KeyMapping hookKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.implants_of_desire.hook",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.implants_of_desire"));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (hookKey.consumeClick()) {
				if (client.player != null && client.screen == null
						&& ClientState.slots(client.player.getUUID()).contains("palm_hook")) {
					if (GrappleRope.active()) {
						GrappleRope.release(true);
					} else {
						ClientPlayNetworking.send(new Network.Move(Network.Move.HOOK, 0));
					}
				}
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Network.Look.TYPE, (payload, context) -> ClientState.look(payload));
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
				sender.sendPacket(new Network.Move(Network.Move.VISOR, EyeConfig.loadVisor())));
		com.toothfairy.implantsofdesire.Surface.client = player -> {
			if (player instanceof net.minecraft.client.player.LocalPlayer) {
				return GravityBoots.surface();
			}
			Network.Look look = ClientState.look(player.getUUID());
			return look == null ? 0 : look.surface();
		};
		ClientPlayNetworking.registerGlobalReceiver(Network.Rope.TYPE, (payload, context) -> GrappleRope.attach(payload));
		WorldRenderEvents.AFTER_ENTITIES.register(GrappleRope::render);
		CamoRenderer.register();
		ClientPlayNetworking.registerGlobalReceiver(Network.Cooldown.TYPE, (payload, context) -> ClientState.cooldown(payload));
		com.toothfairy.implantsofdesire.Chips.clientHasSlots = player ->
				ClientState.slots(player.getUUID()).contains("chip_slot");
		Mirages.register();
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> sender.sendPacket(new Network.Eyes(EyeConfig.load())));
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientState.tickClock());
		ClientPlayNetworking.registerGlobalReceiver(Network.Deflect.TYPE, (payload, context) -> {
			ClientState.deflect(payload);
			if (context.player().getUUID().equals(payload.player())) {
				DeflectSwing.play();
			}
		});
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
			if (ScriptMode.active() && ScriptMode.canHack()) {
				if (clicks > 0) {
					ScriptMode.click();
				}
				return true;
			}
			if (clicks > 0 && !player.isSpectator()
					&& ClientState.slots(player.getUUID()).contains(ImplantsOfDesire.ARCHON.implantId)) {
				DeflectSwing.clickedAt = net.minecraft.Util.getMillis();
				ClientPlayNetworking.send(new Network.Use(Social.DEFLECT));
			}
			return false;
		});
		ClientPlayNetworking.registerGlobalReceiver(Network.Archon.TYPE, (payload, context) -> ClientState.archon(payload));
		WorldRenderEvents.AFTER_ENTITIES.register(ArchonTrail::render);
		ClientPlayNetworking.registerGlobalReceiver(Network.Social.TYPE, (payload, context) -> ClientState.social(payload));
		ClientPlayNetworking.registerGlobalReceiver(Network.Disrupt.TYPE, (payload, context) -> ClientState.disrupt(payload.player()));
		BlockRenderLayerMap.INSTANCE.putBlock(ImplantsOfDesire.IMPLANT_CHAIR, RenderType.cutout());
		ImplantChairBlock.openScreen = pos -> Minecraft.getInstance().setScreen(new ImplantScreen(pos));

		ClientPlayNetworking.registerGlobalReceiver(Network.State.TYPE, (payload, context) -> ClientState.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(Network.Dodge.TYPE, (payload, context) -> ClientState.dodge(payload.player()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientState.clear();
			ArchonTrail.clear();
		});
		ImplantsOfDesire.clientPassThrough = player ->
				ClientState.slots(player.getUUID()).contains(ImplantsOfDesire.SIXTH_SENSE.implantId);
		HudRenderCallback.EVENT.register(ImplantHud::render);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerRenderer playerRenderer) {
				helper.register(new AfterimageLayer(playerRenderer));
				helper.register(new EyeGlitchLayer(playerRenderer));
			}
		});
	}
}
