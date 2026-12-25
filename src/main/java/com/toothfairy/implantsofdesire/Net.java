package com.toothfairy.implantsofdesire;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** The server's side of contacts, messages, groups and calls. Saved with the world. */
public final class Net {
	private static final Gson GSON = new Gson();

	private static class User {
		String name = "";
		Set<String> friends = new LinkedHashSet<>();
		Set<String> requests = new LinkedHashSet<>();
		Set<String> blocked = new LinkedHashSet<>();
		Map<String, Integer> unread = new HashMap<>();
	}

	private static class Group {
		String name;
		Set<String> members = new LinkedHashSet<>();
	}

	private static class Data {
		Map<String, User> users = new HashMap<>();
		Map<String, Group> groups = new HashMap<>();
		Map<String, List<String>> chats = new HashMap<>();
	}

	private static Data data = new Data();
	/** The chat each player is looking at. */
	private static final Map<UUID, String> OPEN = new HashMap<>();
	private static final Set<UUID> LOOKING = new LinkedHashSet<>();
	private static final Map<UUID, String> SENT = new HashMap<>();

	private static Path file(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve("implants_of_desire_net.json");
	}

	static void register() {
		PayloadTypeRegistry.playS2C().register(Network.NetState.TYPE, Network.NetState.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.NetAction.TYPE, Network.NetAction.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.NetAction.TYPE,
				(payload, context) -> action(context.player(), payload.action(), payload.first(), payload.second()));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			data = new Data();
			Calls.clear();
			OPEN.clear();
			LOOKING.clear();
			SENT.clear();
			try {
				if (Files.exists(file(server))) {
					data = GSON.fromJson(Files.readString(file(server)), Data.class);
				}
			} catch (IOException | RuntimeException e) {
				ImplantsOfDesire.LOGGER.warn("Cannot read contacts", e);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(Net::save);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				user(handler.player.getUUID().toString()).name = handler.player.getGameProfile().getName());
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			leave(server, handler.player.getUUID());
			LOOKING.remove(handler.player.getUUID());
			SENT.remove(handler.player.getUUID());
		});
		ServerTickEvents.END_SERVER_TICK.register(Net::tick);
	}

	private static void save(MinecraftServer server) {
		try {
			Files.writeString(file(server), GSON.toJson(data));
		} catch (IOException e) {
			ImplantsOfDesire.LOGGER.warn("Cannot save contacts", e);
		}
	}

	private static User user(String id) {
		return data.users.computeIfAbsent(id, key -> new User());
	}

	private static ServerPlayer online(MinecraftServer server, String id) {
		return server.getPlayerList().getPlayer(UUID.fromString(id));
	}

	private static boolean eyes(ServerPlayer player) {
		return player != null && ImplantLogic.get(player).slots().contains(ImplantLogic.EYES);
	}

	private static void tell(ServerPlayer player, String key, Object... args) {
		if (player != null) {
			player.displayClientMessage(Component.translatable("message.implants_of_desire." + key, args), true);
		}
	}

	/** Two friends share the chat d:smaller:larger, groups use g:number. */
	private static String direct(String a, String b) {
		return a.compareTo(b) < 0 ? "d:" + a + ":" + b : "d:" + b + ":" + a;
	}

	/** Members of a chat, empty if this player has no right to it. */
	private static List<String> members(String self, String chat) {
		if (chat.startsWith("d:")) {
			for (String friend : user(self).friends) {
				if (direct(self, friend).equals(chat)) {
					return List.of(self, friend);
				}
			}
			return List.of();
		}
		Group group = data.groups.get(chat);
		return group != null && group.members.contains(self) ? new ArrayList<>(group.members) : List.of();
	}

	private static void action(ServerPlayer player, String action, String first, String second) {
		if (!eyes(player) || first.length() > 200 || second.length() > 200) {
			return;
		}
		MinecraftServer server = player.server;
		String self = player.getUUID().toString();
		User me = user(self);
		switch (action) {
			case "look" -> LOOKING.add(player.getUUID());
			case "stop" -> {
				LOOKING.remove(player.getUUID());
				OPEN.remove(player.getUUID());
			}
			case "add" -> add(server, player, first.trim());
			case "accept" -> {
				if (me.requests.remove(first)) {
					me.friends.add(first);
					user(first).friends.add(self);
				}
			}
			case "decline" -> me.requests.remove(first);
			case "remove", "block" -> {
				if (data.users.containsKey(first)) {
					me.friends.remove(first);
					me.requests.remove(first);
					user(first).friends.remove(self);
					user(first).requests.remove(self);
					if (action.equals("block")) {
						me.blocked.add(first);
					}
					OPEN.remove(player.getUUID());
				}
			}
			case "unblock" -> me.blocked.remove(first);
			case "open" -> {
				if (!members(self, first).isEmpty()) {
					OPEN.put(player.getUUID(), first);
					me.unread.remove(first);
				}
			}
			case "say" -> say(server, player, first, second.trim());
			case "group_new" -> {
				if (!first.isBlank() && data.groups.values().stream().filter(g -> g.members.contains(self)).count() < 10) {
					Group group = new Group();
					group.name = first.trim();
					group.members.add(self);
					String id = "g:" + UUID.randomUUID();
					data.groups.put(id, group);
					OPEN.put(player.getUUID(), id);
				}
			}
			case "group_add" -> {
				Group group = data.groups.get(first);
				if (group != null && group.members.contains(self) && me.friends.contains(second) && group.members.size() < 10) {
					group.members.add(second);
				}
			}
			case "group_leave" -> {
				Group group = data.groups.get(first);
				if (group != null && group.members.remove(self)) {
					OPEN.remove(player.getUUID());
					if (group.members.isEmpty()) {
						data.groups.remove(first);
						data.chats.remove(first);
					}
				}
			}
			case "call" -> call(server, player, first);
			case "answer" -> {
				Calls.Call call = Calls.CALLS.get(player.getUUID());
				if (call != null && call.ringing.remove(player.getUUID())) {
					call.joined.add(player.getUUID());
					changed(server, call);
				}
			}
			case "hangup" -> leave(server, player.getUUID());
			default -> {
			}
		}
		SENT.remove(player.getUUID());
	}

	private static void add(MinecraftServer server, ServerPlayer player, String name) {
		String self = player.getUUID().toString();
		String other = data.users.entrySet().stream().filter(e -> e.getValue().name.equalsIgnoreCase(name))
				.map(Map.Entry::getKey).findFirst().orElse(null);
		if (other == null || other.equals(self) || user(other).blocked.contains(self)) {
			tell(player, "not_found");
			return;
		}
		User me = user(self);
		me.blocked.remove(other);
		if (me.requests.remove(other)) {
			me.friends.add(other);
			user(other).friends.add(self);
		} else if (!me.friends.contains(other)) {
			user(other).requests.add(self);
			tell(online(server, other), "request", player.getName());
		}
	}

	private static void say(MinecraftServer server, ServerPlayer player, String chat, String text) {
		String self = player.getUUID().toString();
		List<String> members = members(self, chat);
		if (text.isEmpty() || members.isEmpty()) {
			return;
		}
		List<String> lines = data.chats.computeIfAbsent(chat, key -> new ArrayList<>());
		lines.add(player.getGameProfile().getName() + ": " + text);
		while (lines.size() > 30) {
			lines.remove(0);
		}
		for (String member : members) {
			if (!member.equals(self) && !user(member).blocked.contains(self)) {
				ServerPlayer other = online(server, member);
				if (other == null || !chat.equals(OPEN.get(other.getUUID()))) {
					user(member).unread.merge(chat, 1, Integer::sum);
					tell(other, "new_message", player.getName());
				}
				if (other != null) {
					SENT.remove(other.getUUID());
				}
			}
		}
	}

	private static void call(MinecraftServer server, ServerPlayer player, String chat) {
		String self = player.getUUID().toString();
		if (Calls.CALLS.containsKey(player.getUUID())) {
			return;
		}
		Calls.Call call = new Calls.Call();
		call.joined.add(player.getUUID());
		for (String member : members(self, chat)) {
			ServerPlayer other = online(server, member);
			if (other != player && eyes(other) && !user(member).blocked.contains(self)
					&& !Calls.CALLS.containsKey(other.getUUID())) {
				call.ringing.add(other.getUUID());
			}
		}
		if (call.ringing.isEmpty()) {
			tell(player, "no_answer");
			return;
		}
		call.everyone().forEach(id -> Calls.CALLS.put(id, call));
		changed(server, call);
	}

	private static void leave(MinecraftServer server, UUID id) {
		Calls.Call call = Calls.CALLS.remove(id);
		if (call == null) {
			return;
		}
		call.joined.remove(id);
		call.ringing.remove(id);
		Set<UUID> told = call.everyone();
		told.add(id);
		// A call needs somebody to talk to.
		if (call.joined.isEmpty() || call.joined.size() + call.ringing.size() < 2) {
			call.everyone().forEach(Calls.CALLS::remove);
			call.joined.clear();
			call.ringing.clear();
		}
		Calls.route();
		told.forEach(player -> refresh(server, player));
	}

	private static void changed(MinecraftServer server, Calls.Call call) {
		Calls.route();
		call.everyone().forEach(player -> refresh(server, player));
	}

	/** Call state is visible to others too: their marked pixels blink. */
	private static void refresh(MinecraftServer server, UUID id) {
		ServerPlayer player = server.getPlayerList().getPlayer(id);
		if (player != null) {
			SENT.remove(id);
			Social.sync(player);
			send(player);
		}
	}

	private static NetView.Entry entry(MinecraftServer server, String id) {
		NetView.Entry entry = new NetView.Entry();
		entry.id = id;
		entry.name = user(id).name;
		ServerPlayer player = online(server, id);
		entry.status = player == null ? 0 : eyes(player) ? 2 : 1;
		return entry;
	}

	private static void send(ServerPlayer player) {
		MinecraftServer server = player.server;
		String self = player.getUUID().toString();
		User me = user(self);
		NetView view = new NetView();
		for (String friend : me.friends) {
			NetView.Entry entry = entry(server, friend);
			entry.unread = me.unread.getOrDefault(direct(self, friend), 0);
			view.contacts.add(entry);
		}
		me.requests.forEach(id -> view.requests.add(entry(server, id)));
		me.blocked.forEach(id -> view.blocked.add(entry(server, id)));
		data.groups.forEach((id, group) -> {
			if (group.members.contains(self)) {
				NetView.Entry entry = new NetView.Entry();
				entry.id = id;
				entry.name = group.name;
				entry.unread = me.unread.getOrDefault(id, 0);
				view.groups.add(entry);
			}
		});
		Calls.Call call = Calls.CALLS.get(player.getUUID());
		if (call != null) {
			for (UUID id : call.everyone()) {
				if (!id.equals(player.getUUID())) {
					NetView.Entry entry = entry(server, id.toString());
					entry.speaking = Calls.speaking(id);
					entry.ringing = call.ringing.contains(id);
					view.call.add(entry);
				}
			}
		}
		String chat = OPEN.getOrDefault(player.getUUID(), "");
		List<String> members = chat.isEmpty() ? List.of() : members(self, chat);
		if (!members.isEmpty()) {
			view.chat = chat;
			view.chatTitle = chat.startsWith("g:") ? data.groups.get(chat).name + " (" + members.size() + ")"
					: user(members.get(1)).name;
			view.messages = data.chats.getOrDefault(chat, List.of());
		}
		String json = GSON.toJson(view);
		if (!json.equals(SENT.put(player.getUUID(), json))) {
			ServerPlayNetworking.send(player, new Network.NetState(json));
		}
	}

	private static void tick(MinecraftServer server) {
		for (Calls.Call call : new ArrayList<>(new LinkedHashSet<>(Calls.CALLS.values()))) {
			for (UUID id : call.everyone()) {
				ServerPlayer player = server.getPlayerList().getPlayer(id);
				if (player == null || !player.isAlive() || !eyes(player)) {
					leave(server, id);
				}
			}
			if (!call.ringing.isEmpty() && --call.ringTicks <= 0) {
				new ArrayList<>(call.ringing).forEach(id -> leave(server, id));
			}
		}
		if (server.getTickCount() % 5 == 0) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (LOOKING.contains(player.getUUID()) || Calls.CALLS.containsKey(player.getUUID())) {
					send(player);
				}
			}
		}
		if (server.getTickCount() % 1200 == 0) {
			save(server);
		}
	}
}
