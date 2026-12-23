package com.toothfairy.implantsofdesire;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ImplantsOfDesire implements ModInitializer {
	public static final String MOD_ID = "implants_of_desire";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Implants of Desire loaded");
	}
}
