package com.example.cerdascermat.client;

import com.example.cerdascermat.client.screen.AnswerScreen;
import com.example.cerdascermat.client.screen.HostScreen;
import com.example.cerdascermat.client.screen.ManageScreen;
import com.example.cerdascermat.client.screen.QuizScreen;
import com.example.cerdascermat.quiz.QuizSession.Phase;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Menentukan layar mana yang sesuai dengan peran pemain saat ini. */
public final class ScreenRouter {
	private ScreenRouter() {}

	public static UUID me(Minecraft mc) {
		return mc.player == null ? null : mc.player.getUUID();
	}

	public static Screen screenFor(Minecraft mc) {
		UUID me = me(mc);
		Phase ph = ClientQuizState.phase();
		if (ClientQuizState.isHost(me)) return new HostScreen();
		if (ClientQuizState.isParticipant(me) && (ph == Phase.QUESTION || ph == Phase.JUDGING)) return new AnswerScreen();
		return new ManageScreen();
	}

	/** Tombol F7. */
	public static void openMenu(Minecraft mc) {
		if (mc.player == null) return;
		mc.setScreen(screenFor(mc));
	}

	/** Dipanggil setelah sinkronisasi: buka layar otomatis saat pertanyaan mulai / waktu habis. */
	public static void onSync(Minecraft mc, Phase prev) {
		Phase now = ClientQuizState.phase();
		if (now == prev) return;
		if (now == Phase.QUESTION && prev != Phase.QUESTION) AnswerScreen.lastSent = "";
		if (now != Phase.QUESTION && now != Phase.JUDGING) return;

		UUID me = me(mc);
		if (me == null || !(ClientQuizState.isHost(me) || ClientQuizState.isParticipant(me))) return;

		Screen target = screenFor(mc);
		if (mc.screen != null && mc.screen.getClass() == target.getClass()) return;
		mc.setScreen(target);
	}

	/** Pastikan ada layar kuis terbuka supaya efek (konfeti/tomat) terlihat. */
	public static void ensureOpen(Minecraft mc) {
		if (mc.player == null || mc.screen instanceof QuizScreen) return;
		mc.setScreen(screenFor(mc));
	}
}
