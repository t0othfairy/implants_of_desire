package com.toothfairy.implantsofdesire.client.terminal;

import java.util.ArrayList;
import java.util.List;

public final class TerminalApps {
	private static final List<TerminalApp> APPS = new ArrayList<>();

	static {
		register(() -> "contacts");
		register(() -> "messages");
		register(new CallsApp());
		register(new MapApp());
		register(new HackingApp());
		register(() -> "surveillance");
		register(() -> "devices");
		register(new CyberwareApp());
		register(() -> "databank");
		register(() -> "settings");
	}

	public static void register(TerminalApp app) {
		APPS.add(app);
	}

	static List<TerminalApp> all() {
		return APPS;
	}
}
