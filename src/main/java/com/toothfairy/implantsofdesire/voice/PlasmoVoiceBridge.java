package com.toothfairy.implantsofdesire.voice;

import com.toothfairy.implantsofdesire.Calls;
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
@Addon(id = "implants-of-desire", name = "Implants of Desire calls", version = "0.4.0", authors = {"t0othfairy"})
public class PlasmoVoiceBridge implements AddonInitializer {
	@InjectPlasmoVoice
	private PlasmoVoiceServer server;
	private ServerSourceLine line;
	/** One source per speaker, remade when the listener changes. */
	private final Map<UUID, Link> links = new ConcurrentHashMap<>();

	private record Link(UUID listener, ServerDirectSource source) {
	}

	public static void load() {
		PlasmoVoiceServer.getAddonsLoader().load(new PlasmoVoiceBridge());
	}

	@Override
	public void onAddonInitialize() {
		links.clear();
		line = server.getSourceLineManager().createBuilder(this, "implants_call", "screen.implants_of_desire.contacts",
				"plasmovoice:textures/icons/speaker_priority.png", 10).build();
	}

	private ServerDirectSource source(VoicePlayer speaker) {
		UUID id = speaker.getInstance().getUuid();
		UUID partner = Calls.talkingTo(id);
		if (partner == null || line == null) {
			return null;
		}
		Link link = links.get(id);
		if (link != null && link.listener().equals(partner)) {
			return link.source();
		}
		VoicePlayer listener = server.getPlayerManager().getPlayerById(partner).orElse(null);
		if (listener == null) {
			return null;
		}
		ServerDirectSource source = line.createDirectSource(listener, false);
		source.setSender(speaker);
		links.put(id, new Link(partner, source));
		return source;
	}

	@EventSubscribe
	public void onSpeak(PlayerSpeakEvent event) {
		ServerDirectSource source = source(event.getPlayer());
		if (source != null) {
			source.sendAudioFrame(event.getPacket().getData(), event.getPacket().getSequenceNumber());
		}
	}

	@EventSubscribe
	public void onSpeakEnd(PlayerSpeakEndEvent event) {
		ServerDirectSource source = source(event.getPlayer());
		if (source != null) {
			source.sendAudioEnd(event.getPacket().getSequenceNumber());
		}
	}
}
