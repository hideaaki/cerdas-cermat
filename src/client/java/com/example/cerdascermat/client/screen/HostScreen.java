package com.example.cerdascermat.client.screen;

import com.example.cerdascermat.client.ClientQuizState;
import com.example.cerdascermat.net.QuizPayloads.AnswerEntry;
import com.example.cerdascermat.net.QuizPayloads.EndQuestionC2S;
import com.example.cerdascermat.net.QuizPayloads.EndQuizC2S;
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

	private static final int ROW = 22;
	private static final int BOTTOM_RESERVED = 62; // dua baris tombol di bawah

	private int page;
	private Button startBtn;

	public HostScreen() {
		super("Cerdas Cermat - Panel Host");
	}

	@Override
	protected boolean showsCountdown() { return true; }

	/** Rapat atas daftar peserta; menyesuaikan jumlah baris pertanyaan. */
	private int rowsTop() {
		int lines = Math.min(4, font.split(Component.literal(ClientQuizState.question()), 360).size());
		return dy() + Math.max(100, 72 + Math.max(1, lines) * LINE + 8);
	}

	private int rowsPerPage() {
		return Math.max(1, (height - BOTTOM_RESERVED - rowsTop()) / ROW);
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
		int row2 = height - 28; // baris tombol bawah
		int row1 = height - 52; // baris tombol atas
		Phase ph = ClientQuizState.phase();
		startBtn = null;

		List<PlayerEntry> ps = ClientQuizState.participantEntries();
		int perPage = rowsPerPage();
		int pages = Math.max(1, (ps.size() + perPage - 1) / perPage);
		page = Math.max(0, Math.min(page, pages - 1));

		// Baris atas: paging + atur peserta + akhiri kuis
		Button prev = Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); })
				.bounds(cx - 205, row1, 30, 20).build();
		prev.active = page > 0 && ph != Phase.LOBBY && ph != Phase.IDLE;
		addRenderableWidget(prev);

		Button next = Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); })
				.bounds(cx - 170, row1, 30, 20).build();
		next.active = page < pages - 1 && ph != Phase.LOBBY && ph != Phase.IDLE;
		addRenderableWidget(next);

		Button manage = Button.builder(Component.literal("Atur Peserta"),
				b -> minecraft.setScreen(new ManageScreen())).bounds(cx - 135, row1, 100, 20).build();
		manage.active = ph == Phase.LOBBY || ph == Phase.IDLE;
		addRenderableWidget(manage);

		addRenderableWidget(Button.builder(Component.literal("Akhiri Kuis"),
				b -> ClientPlayNetworking.send(new EndQuizC2S()))
				.bounds(cx - 30, row1, 100, 20).build());

		// Baris bawah: tutup + aksi utama sesuai fase
		addRenderableWidget(Button.builder(Component.literal("Tutup"), b -> onClose())
				.bounds(cx - 205, row2, 100, 20).build());

		if (ph == Phase.LOBBY || ph == Phase.IDLE) {
			startBtn = Button.builder(Component.literal("Mulai Pertanyaan"),
					b -> ClientPlayNetworking.send(new StartQuestionC2S(draftQuestion.strip(), parseSeconds())))
					.bounds(cx + 5, row2, 200, 20).build();
			addRenderableWidget(startBtn);

			EditBox q = new EditBox(font, cx - 150, 62 + dy(), 300, 20, Component.literal("Pertanyaan"));
			q.setMaxLength(QuizSession.MAX_QUESTION_LEN);
			q.setHint(Component.literal("Ketik pertanyaan di sini..."));
			q.setValue(draftQuestion);
			q.setResponder(s -> { draftQuestion = s; refreshStart(); });
			addRenderableWidget(q);
			setInitialFocus(q);

			EditBox secs = new EditBox(font, cx - 150, 102 + dy(), 60, 20, Component.literal("Detik"));
			secs.setMaxLength(3);
			secs.setFilter(s -> s.matches("\\d{0,3}"));
			secs.setValue(draftSeconds);
			secs.setResponder(s -> draftSeconds = s);
			addRenderableWidget(secs);
			refreshStart();
		} else if (ph == Phase.QUESTION) {
			addRenderableWidget(Button.builder(Component.literal("Akhiri Sekarang"),
					b -> ClientPlayNetworking.send(new EndQuestionC2S()))
					.bounds(cx + 5, row2, 200, 20).build());
		} else { // JUDGING
			addRenderableWidget(Button.builder(Component.literal("Ronde Berikutnya"),
					b -> ClientPlayNetworking.send(new NextRoundC2S()))
					.bounds(cx + 5, row2, 200, 20).build());

			int top = rowsTop();
			for (int i = 0; i < perPage && page * perPage + i < ps.size(); i++) {
				PlayerEntry e = ps.get(page * perPage + i);
				AnswerEntry a = ClientQuizState.answerOf(e.id());
				boolean judged = a != null && a.judged();
				int y = top + i * ROW;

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
		int oy = dy();
		Phase ph = ClientQuizState.phase();

		if (ph == Phase.LOBBY || ph == Phase.IDLE) {
			g.drawCenteredString(font, "Panel Host", cx, 10 + oy, WHITE);
			long parts = ClientQuizState.participantEntries().size();
			g.drawCenteredString(font, "Peserta: " + parts + (parts == 0 ? "  (tambahkan dulu lewat Atur Peserta)" : ""),
					cx, 26 + oy, parts == 0 ? RED : GOLD);
			g.drawString(font, "Pertanyaan:", cx - 150, 50 + oy, GRAY);
			g.drawString(font, "Waktu menjawab (detik):", cx - 150, 90 + oy, GRAY);
			return;
		}

		// QUESTION / JUDGING: pertanyaan + baris peserta (berhalaman)
		drawWrapped(g, ClientQuizState.question(), cx - 180, 72 + oy, 360, GOLD);
		if (ph == Phase.JUDGING) {
			g.drawCenteredString(font, "Waktu habis. Nilai jawaban tiap peserta:", cx, 10 + oy, WHITE);
		}

		List<PlayerEntry> ps = ClientQuizState.participantEntries();
		int perPage = rowsPerPage();
		int pages = Math.max(1, (ps.size() + perPage - 1) / perPage);
		int top = rowsTop();
		for (int i = 0; i < perPage && page * perPage + i < ps.size(); i++) {
			PlayerEntry e = ps.get(page * perPage + i);
			AnswerEntry a = ClientQuizState.answerOf(e.id());
			boolean has = a != null && !a.answer().isEmpty();
			String ans = has ? a.answer() : "(belum menjawab)";
			int color = a != null && a.judged() ? GRAY : has ? WHITE : RED;
			String line = e.name() + ": " + ans;
			g.drawString(font, font.plainSubstrByWidth(line, ph == Phase.JUDGING ? 270 : 360),
					cx - 180, top + i * ROW + 6, color);
		}
		if (pages > 1) {
			g.drawString(font, "Halaman " + (page + 1) + "/" + pages, cx + 80, height - 46, GRAY);
		}
	}
}
