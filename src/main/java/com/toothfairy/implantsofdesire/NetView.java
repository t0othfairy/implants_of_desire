package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.List;

/** What one player's terminal shows; travels as JSON. */
public class NetView {
	public static class Entry {
		public String id;
		public String name;
		/** 0 offline, 1 online without cyber eyes, 2 reachable. */
		public int status;
		public int unread;
		public boolean speaking;
		public boolean ringing;
	}

	public List<Entry> contacts = new ArrayList<>();
	public List<Entry> requests = new ArrayList<>();
	public List<Entry> blocked = new ArrayList<>();
	public List<Entry> groups = new ArrayList<>();
	public List<Entry> call = new ArrayList<>();
	public String chat = "";
	public String chatTitle = "";
	/** Lines of the open chat, oldest first. */
	public List<String> messages = new ArrayList<>();
}
