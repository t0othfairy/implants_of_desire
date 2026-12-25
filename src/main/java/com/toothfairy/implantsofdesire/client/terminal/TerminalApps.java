package com.toothfairy.implantsofdesire.client.terminal;

import com.toothfairy.implantsofdesire.client.ImplantScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class TerminalApps {
	private static final List<TerminalApp> APPS = new ArrayList<>();

	static {
		register(new ContactsApp());
		register(new MapApp());
		register(new TerminalApp() {
			@Override
			public String id() {
				return "cyberware";
			}

			@Override
			public boolean launch(TerminalScreen screen) {
				// The same view as in the chair, but nothing can be changed.
				Minecraft.getInstance().setScreen(new ImplantScreen(screen));
				return true;
			}
		});
		register(() -> "surveillance");
		register(new HackingApp());
		register(new CallsApp());
		register(() -> "settings");
		register(() -> "devices");
		register(new TerminalApp() {
			@Override
			public String id() {
				return "exit";
			}

			@Override
			public boolean launch(TerminalScreen screen) {
				screen.onClose();
				return true;
			}
		});
	}

	public static void register(TerminalApp app) {
		APPS.add(app);
	}

	static List<TerminalApp> all() {
		return APPS;
	}
}
