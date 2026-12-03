package com.example.cerdascermat.client.screen;

import com.example.cerdascermat.client.ClientQuizState;
import com.example.cerdascermat.net.QuizPayloads.AnswerEntry;
import com.example.cerdascermat.net.QuizPayloads.EndQuestionC2S;
import com.example.cerdascermat.net.QuizPayloads.JudgeC2S;
import com.example.cerdascermat.net.QuizPayloads.NextRoundC2S;
import com.example.cerdascermat.net.QuizPayloads.PlayerEntry;
import com.example.cerdascermat.net.QuizPayloads.StartQuestionC2S;
import com.example.cerdascermat.quiz.QuizSession;
import com.example.cerdascermat.quiz.QuizSession.Phase;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Panel host: tulis pertanyaan + waktu, pantau jawaban, lalu nilai Benar / Salah. */
public class HostScreen extends QuizScreen {
	// Disimpan static supaya tidak hilang saat layar dibangun ulang / dibuka lagi.
	private static String draftQuestion = "";
	private static String draftSeconds = "30";

	private static final int ROWS_TOP = 112;
	private static final int ROW = 22;

	private Button startBtn;

	public HostScreen() {
		super("Cerdas Cermat - Panel Host");
	}

	@Override
	protected boolean showsCountdown() { return true; }

	private int maxRows() {
		return Math.max(1, (height - 44 - ROWS_TOP) / ROW);
	}

	private static int parseSeconds() {
		try {
			int s = Integer.parseInt(draftSeconds.trim());
			return Math.max(QuizSession.MIN_SECONDS, Math.min(QuizSession.MAX_SECONDS, s));
		} catch (NumberFormatException e) {
			return 30;
		}
	}

	private void refreshStart() {
		if (startBtn != null) {
			startBtn.active = !draftQuestion.isBlank() && !ClientQuizState.participantEntries().isEmpty();
		}
	}

	@Override
	protected void build() {
		int cx = width / 2;
		int by = height - 28;
		Phase ph = ClientQuizState.phase();
		startBtn = null;

		addRenderableWidget(Button.builder(Component.literal("Tutup"), b -> onClose())
				.bounds(cx - 205, by, 100, 20).build());

		Button manage = Button.builder(Component.literal("Atur Peserta"),
				b -> minecraft.setScreen(new ManageScreen())).bounds(cx - 100, by, 100, 20).build();
		manage.active = ph == Phase.LOBBY || ph == Phase.IDLE;
		addRenderableWidget(manage);

		if (ph == Phase.LOBBY || ph == Phase.IDLE) {
			startBtn = Button.builder(Component.literal("Mulai Pertanyaan"),
					b -> ClientPlayNetworking.send(new StartQuestionC2S(draftQuestion.strip(), parseSeconds())))
					.bounds(cx + 5, by, 200, 20).build();
			addRenderableWidget(startBtn);

			EditBox q = new EditBox(font, cx - 150, 62, 300, 20, Component.literal("Pertanyaan"));
			q.setMaxLength(QuizSession.MAX_QUESTION_LEN);
			q.setHint(Component.literal("Ketik pertanyaan di sini..."));
			q.setValue(draftQuestion);
			q.setResponder(s -> { draftQuestion = s; refreshStart(); });
			addRenderableWidget(q);
			setInitialFocus(q);

			EditBox secs = new EditBox(font, cx - 150, 102, 60, 20, Component.literal("Detik"));
			secs.setMaxLength(3);
			secs.setFilter(s -> s.matches("\\d{0,3}"));
			secs.setValue(draftSeconds);
			secs.setResponder(s -> draftSeconds = s);
			addRenderableWidget(secs);
			refreshStart();
		} else if (ph == Phase.QUESTION) {
			addRenderableWidget(Button.builder(Component.literal("Akhiri Sekarang"),
					b -> ClientPlayNetworking.send(new EndQuestionC2S()))
					.bounds(cx + 5, by, 200, 20).build());
		} else { // JUDGING
			addRenderableWidget(Button.builder(Component.literal("Ronde Berikutnya"),
					b -> ClientPlayNetworking.send(new NextRoundC2S()))
					.bounds(cx + 5, by, 200, 20).build());

			List<PlayerEntry> ps = ClientQuizState.participantEntries();
			for (int i = 0; i < ps.size() && i < maxRows(); i++) {
				PlayerEntry e = ps.get(i);
				AnswerEntry a = ClientQuizState.answerOf(e.id());
				boolean judged = a != null && a.judged();
				int y = ROWS_TOP + i * ROW;

				Button ok = Button.builder(Component.literal("Benar"),
						b -> ClientPlayNetworking.send(new JudgeC2S(e.id(), true)))
						.bounds(cx + 85, y, 55, 20).build();
				ok.active = !judged;
				addRenderableWidget(ok);

				Button no = Button.builder(Component.literal("Salah"),
						b -> ClientPlayNetworking.send(new JudgeC2S(e.id(), false)))
						.bounds(cx + 145, y, 55, 20).build();
				no.active = !judged;
				addRenderableWidget(no);
			}
		}
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY) {
		int cx = width / 2;
		Phase ph = ClientQuizState.phase();

		if (ph == Phase.LOBBY || ph == Phase.IDLE) {
			g.drawCenteredString(font, "Panel Host", cx, 10, WHITE);
			long parts = ClientQuizState.participantEntries().size();
			g.drawCenteredString(font, "Peserta: " + parts + (parts == 0 ? "  (tambahkan dulu lewat Atur Peserta)" : ""),
					cx, 26, parts == 0 ? RED : GOLD);
			g.drawString(font, "Pertanyaan:", cx - 150, 50, GRAY);
			g.drawString(font, "Waktu menjawab (detik):", cx - 150, 90, GRAY);
			return;
		}

		// QUESTION / JUDGING: pertanyaan + baris peserta
		int qy = 72;
		int h = drawWrapped(g, ClientQuizState.question(), cx - 180, qy, 360, GOLD);
		if (ph == Phase.JUDGING) {
			g.drawCenteredString(font, "Waktu habis. Nilai jawaban tiap peserta:", cx, 10, WHITE);
		}

		List<PlayerEntry> ps = ClientQuizState.participantEntries();
		int max = maxRows();
		int rowsTop = Math.max(ROWS_TOP, qy + h + 8);
		for (int i = 0; i < ps.size() && i < max; i++) {
			PlayerEntry e = ps.get(i);
			AnswerEntry a = ClientQuizState.answerOf(e.id());
			String ans = a == null || a.answer().isEmpty() ? "(belum menjawab)" : a.answer();
			boolean has = a != null && !a.answer().isEmpty();
			int y = rowsTop + i * ROW + 6;
			String line = e.name() + ": " + ans;
			int color = a != null && a.judged() ? GRAY : has ? WHITE : RED;
			g.drawString(font, font.plainSubstrByWidth(line, ph == Phase.JUDGING ? 270 : 360), cx - 180, y, color);
		}
		if (ps.size() > max) {
			g.drawString(font, "+" + (ps.size() - max) + " peserta lagi (layar terlalu kecil)", cx - 180,
					rowsTop + max * ROW + 6, GRAY);
		}
	}
}
