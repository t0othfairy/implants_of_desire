package com.toothfairy.implantsofdesire.voice;

import com.toothfairy.implantsofdesire.Calls;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import su.plo.voice.api.addon.AddonInitializer;
import su.plo.voice.api.addon.InjectPlasmoVoice;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.event.EventSubscribe;
import su.plo.voice.api.server.PlasmoVoiceServer;
import su.plo.voice.api.server.audio.line.ServerSourceLine;
import su.plo.voice.api.server.audio.source.ServerDirectSource;
import su.plo.voice.api.server.event.audio.source.PlayerSpeakEndEvent;
import su.plo.voice.api.server.event.audio.source.PlayerSpeakEvent;
import su.plo.voice.api.server.player.VoicePlayer;

/** Loaded only when Plasmo Voice is installed. */
@Addon(id = "implants-of-desire", name = "Implants of Desire calls", version = "0.12.0", authors = {"t0othfairy"})
public class PlasmoVoiceBridge implements AddonInitializer {
	@InjectPlasmoVoice
	private PlasmoVoiceServer server;
	private ServerSourceLine line;
	/** One source for every pair of speaker and listener. */
	private final Map<String, ServerDirectSource> sources = new ConcurrentHashMap<>();

	public static void load() {
		PlasmoVoiceServer.getAddonsLoader().load(new PlasmoVoiceBridge());
	}

	@Override
	public void onAddonInitialize() {
		sources.clear();
		line = server.getSourceLineManager().createBuilder(this, "implants_call", "app.implants_of_desire.calls",
				"plasmovoice:textures/icons/speaker_priority.png", 10).build();
	}

	private List<ServerDirectSource> sources(VoicePlayer speaker) {
		UUID id = speaker.getInstance().getUuid();
		List<ServerDirectSource> found = new ArrayList<>();
		for (UUID listenerId : Calls.listeners(id)) {
			VoicePlayer listener = server.getPlayerManager().getPlayerById(listenerId).orElse(null);
			if (listener != null && line != null) {
				found.add(sources.computeIfAbsent(id + ">" + listenerId, key -> {
					ServerDirectSource source = line.createDirectSource(listener, false);
					source.setSender(speaker);
					return source;
				}));
			}
		}
		return found;
	}

	@EventSubscribe
	public void onSpeak(PlayerSpeakEvent event) {
		for (ServerDirectSource source : sources(event.getPlayer())) {
			Calls.spoke(event.getPlayer().getInstance().getUuid());
			source.sendAudioFrame(event.getPacket().getData(), event.getPacket().getSequenceNumber());
		}
	}

	@EventSubscribe
	public void onSpeakEnd(PlayerSpeakEndEvent event) {
		for (ServerDirectSource source : sources(event.getPlayer())) {
			source.sendAudioEnd(event.getPacket().getSequenceNumber());
		}
	}
}
