package com.example.cerdascermat.quiz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Status kuis di server. Sengaja TIDAK meng-import kelas Minecraft supaya mudah dites.
 * Server adalah satu-satunya sumber kebenaran; client hanya menerima salinan.
 *
 * Alur fase: IDLE -> LOBBY -> QUESTION -> JUDGING -> LOBBY -> ...
 */
public final class QuizSession {
	public static final UUID NONE = new UUID(0L, 0L);
	public static final int MAX_QUESTION_LEN = 200;
	public static final int MAX_ANSWER_LEN = 100;
	public static final int MIN_SECONDS = 1;
	public static final int MAX_SECONDS = 600;

	public enum Phase { IDLE, LOBBY, QUESTION, JUDGING }

	private UUID host;
	private final Set<UUID> participants = new LinkedHashSet<>();
	private final Map<UUID, Integer> scores = new HashMap<>();
	private final Map<UUID, String> answers = new LinkedHashMap<>();
	private final Set<UUID> judged = new HashSet<>();
	private Phase phase = Phase.IDLE;
	private String question = "";
	private int totalTicks;
	private long endTick;

	public void reset() {
		host = null;
		participants.clear();
		scores.clear();
		answers.clear();
		judged.clear();
		phase = Phase.IDLE;
		question = "";
		totalTicks = 0;
		endTick = 0;
	}

	public boolean isHost(UUID actor) {
		return host != null && host.equals(actor);
	}

	/**
	 * Siapa yang boleh mengatur peran. Sementara: kalau belum ada host, siapa saja boleh
	 * menunjuk host pertama; setelah ada host, hanya host yang boleh.
	 * TODO: izinkan juga OP server, setelah API permission 1.21.11 diverifikasi.
	 */
	public boolean canManage(UUID actor) {
		return host == null || host.equals(actor);
	}

	private boolean lobbyLike() {
		return phase == Phase.IDLE || phase == Phase.LOBBY;
	}

	public boolean setHost(UUID actor, UUID target) {
		if (!canManage(actor) || !lobbyLike()) return false;
		host = target;
		if (participants.remove(target)) scores.remove(target);
		phase = Phase.LOBBY;
		return true;
	}

	public boolean toggleParticipant(UUID actor, UUID target) {
		if (!canManage(actor) || host == null || target.equals(host) || phase != Phase.LOBBY) return false;
		if (participants.remove(target)) {
			scores.remove(target);
		} else {
			participants.add(target);
			scores.putIfAbsent(target, 0);
		}
		return true;
	}

	public boolean startQuestion(UUID actor, String text, int seconds, int nowTick) {
		if (!isHost(actor) || phase != Phase.LOBBY || participants.isEmpty()) return false;
		String q = text == null ? "" : text.strip();
		if (q.isEmpty()) return false;
		if (q.length() > MAX_QUESTION_LEN) q = q.substring(0, MAX_QUESTION_LEN);
		int secs = Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
		question = q;
		totalTicks = secs * 20;
		endTick = (long) nowTick + totalTicks;
		answers.clear();
		judged.clear();
		phase = Phase.QUESTION;
		return true;
	}

	/** Peserta boleh mengirim ulang jawaban selama waktu masih berjalan; yang terakhir dipakai. */
	public boolean submitAnswer(UUID actor, String text) {
		if (phase != Phase.QUESTION || !participants.contains(actor)) return false;
		String a = text == null ? "" : text.strip();
		if (a.length() > MAX_ANSWER_LEN) a = a.substring(0, MAX_ANSWER_LEN);
		answers.put(actor, a);
		return true;
	}

	public boolean endQuestionNow(UUID actor) {
		if (!isHost(actor) || phase != Phase.QUESTION) return false;
		phase = Phase.JUDGING;
		return true;
	}

	/** Dipanggil tiap server tick. @return true kalau fase berubah (waktu habis). */
	public boolean tick(int nowTick) {
		if (phase == Phase.QUESTION && nowTick >= endTick) {
			phase = Phase.JUDGING;
			return true;
		}
		return false;
	}

	public boolean judge(UUID actor, UUID target, boolean correct) {
		if (!isHost(actor) || phase != Phase.JUDGING) return false;
		if (!participants.contains(target) || judged.contains(target)) return false;
		judged.add(target);
		if (correct) scores.merge(target, 1, Integer::sum);
		return true;
	}

	public boolean nextRound(UUID actor) {
		if (!isHost(actor) || phase != Phase.JUDGING) return false;
		phase = Phase.LOBBY;
		question = "";
		answers.clear();
		judged.clear();
		return true;
	}

	/** @return true kalau status berubah dan perlu di-broadcast. */
	public boolean playerLeft(UUID id) {
		boolean changed = participants.remove(id);
		scores.remove(id);
		answers.remove(id);
		judged.remove(id);
		if (id.equals(host)) {
			host = null;
			phase = Phase.IDLE;
			question = "";
			answers.clear();
			judged.clear();
			changed = true;
		}
		return changed;
	}

	public int remainingTicks(int nowTick) {
		return phase == Phase.QUESTION ? (int) Math.max(0L, endTick - nowTick) : 0;
	}

	public UUID host() { return host == null ? NONE : host; }
	public List<UUID> participants() { return new ArrayList<>(participants); }
	public Phase phase() { return phase; }
	public String question() { return question; }
	public int totalTicks() { return totalTicks; }
	public int score(UUID id) { return scores.getOrDefault(id, 0); }
	public String answerOf(UUID id) { return answers.getOrDefault(id, ""); }
	public boolean isJudged(UUID id) { return judged.contains(id); }
}
