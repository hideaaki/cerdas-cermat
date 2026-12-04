package com.example.cerdascermat.client.screen;

import com.example.cerdascermat.client.ClientQuizState;
import com.example.cerdascermat.client.ScreenRouter;
import com.example.cerdascermat.net.QuizPayloads.SubmitAnswerC2S;
import com.example.cerdascermat.quiz.QuizSession;
import com.example.cerdascermat.quiz.QuizSession.Phase;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Layar peserta: baca pertanyaan, lihat countdown, ketik dan kirim jawaban. */
public class AnswerScreen extends QuizScreen {
	/** Jawaban terakhir yang terkirim di ronde ini (direset saat pertanyaan baru mulai). */
	public static String lastSent = "";

	private EditBox box;
	private Button sendBtn;

	public AnswerScreen() {
		super("Cerdas Cermat");
	}

	@Override
	protected boolean showsCountdown() { return true; }

	// Jangan bangun ulang widget saat status berubah, supaya ketikan peserta tidak hilang.
	@Override
	protected boolean rebuildOnChange() { return false; }

	@Override
	protected void build() {
		int cx = width / 2;
		int oy = dy();

		box = new EditBox(font, cx - 150, 130 + oy, 300, 20, Component.literal("Jawaban"));
		box.setMaxLength(QuizSession.MAX_ANSWER_LEN);
		box.setHint(Component.literal("Ketik jawabanmu di sini..."));
		box.setValue(lastSent);
		addRenderableWidget(box);
		setInitialFocus(box);

		sendBtn = Button.builder(Component.literal("Kirim Jawaban"), b -> submit())
				.bounds(cx - 75, 156 + oy, 150, 20).build();
		addRenderableWidget(sendBtn);

		addRenderableWidget(Button.builder(Component.literal("Tutup"), b -> onClose())
				.bounds(cx - 50, height - 28, 100, 20).build());
	}

	/** Kirim jawaban; dipanggil tombol Kirim maupun tombol Enter. */
	public void submit() {
		if (ClientQuizState.phase() != Phase.QUESTION) return;
		String s = box.getValue().strip();
		if (s.isEmpty()) return;
		ClientPlayNetworking.send(new SubmitAnswerC2S(s));
		lastSent = s;
	}

	@Override
	public void tick() {
		super.tick();
		boolean open = ClientQuizState.phase() == Phase.QUESTION;
		if (sendBtn != null) sendBtn.active = open;
		if (box != null) box.setEditable(open);
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY) {
		int cx = width / 2;
		int oy = dy();
		Phase ph = ClientQuizState.phase();

		if (ph == Phase.QUESTION || ph == Phase.JUDGING) {
			g.drawCenteredString(font, "Pertanyaan:", cx, 64 + oy, GRAY);
			drawWrapped(g, ClientQuizState.question(), cx - 180, 76 + oy, 360, GOLD);
		} else {
			g.drawCenteredString(font, "Menunggu pertanyaan berikutnya...", cx, 76 + oy, GRAY);
		}

		String status;
		int color;
		if (ph == Phase.QUESTION) {
			status = lastSent.isEmpty() ? "Belum menjawab" : "Terkirim: " + lastSent;
			color = lastSent.isEmpty() ? RED : GREEN;
		} else if (ph == Phase.JUDGING) {
			status = "Waktu habis! Menunggu penilaian host...";
			color = GOLD;
		} else {
			status = "";
			color = GRAY;
		}
		if (!status.isEmpty()) g.drawCenteredString(font, font.plainSubstrByWidth(status, 380), cx, 186 + oy, color);

		var me = ScreenRouter.me(minecraft);
		g.drawCenteredString(font, "Skor kamu: " + ClientQuizState.scoreOf(me), cx, 200 + oy, WHITE);
	}
}
