package com.toothfairy.implantsofdesire.voice;

import com.toothfairy.implantsofdesire.Calls;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import java.util.UUID;

/** Loaded by Simple Voice Chat only: sends a caller's voice to the other side of the call. */
public class SimpleVoiceBridge implements VoicechatPlugin {
	@Override
	public String getPluginId() {
		return ImplantsOfDesire.MOD_ID;
	}

	@Override
	public void registerEvents(EventRegistration registration) {
		registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
	}

	private void onMicrophone(MicrophonePacketEvent event) {
		VoicechatConnection sender = event.getSenderConnection();
		if (sender == null) {
			return;
		}
		UUID speaker = sender.getPlayer().getUuid();
		VoicechatServerApi api = event.getVoicechat();
		for (UUID listener : Calls.listeners(speaker)) {
			Calls.spoke(speaker);
			VoicechatConnection target = api.getConnectionOf(listener);
			if (target != null) {
				api.sendStaticSoundPacketTo(target, event.getPacket().staticSoundPacketBuilder().build());
			}
		}
	}
}
