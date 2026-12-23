package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantChairBlock;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.toothfairy.implantsofdesire.Network;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.RenderType;

public class ImplantsOfDesireClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockRenderLayerMap.INSTANCE.putBlock(ImplantsOfDesire.IMPLANT_CHAIR, RenderType.cutout());
		ImplantChairBlock.openScreen = pos -> Minecraft.getInstance().setScreen(new ImplantScreen(pos));

		ClientPlayNetworking.registerGlobalReceiver(Network.State.TYPE, (payload, context) -> ClientState.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(Network.Dodge.TYPE, (payload, context) -> ClientState.dodge(payload.player()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.clear());
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof PauseScreen) {
				Screens.getButtons(screen).add(Button.builder(
						Component.translatable("screen.implants_of_desire.eyes_button"),
						button -> client.setScreen(new EyeScreen(screen))).bounds(4, 4, 90, 20).build());
			}
		});
		ImplantsOfDesire.clientPassThrough = player ->
				ClientState.slots(player.getUUID()).contains(ImplantsOfDesire.SIXTH_SENSE.implantId);
		HudRenderCallback.EVENT.register(ImplantHud::render);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerRenderer playerRenderer) {
				helper.register(new AfterimageLayer(playerRenderer));
			}
		});
	}
}
