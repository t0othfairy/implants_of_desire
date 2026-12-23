package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantChairBlock;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;

public class ImplantsOfDesireClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockRenderLayerMap.INSTANCE.putBlock(ImplantsOfDesire.IMPLANT_CHAIR, RenderType.cutout());
		ImplantChairBlock.openScreen = () -> Minecraft.getInstance().setScreen(new ImplantScreen());
	}
}
