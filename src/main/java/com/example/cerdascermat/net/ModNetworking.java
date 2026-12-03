package com.example.cerdascermat.net;

import static com.example.cerdascermat.CerdasCermatMod.SESSION;

import com.example.cerdascermat.net.QuizPayloads.AnswerEntry;
import com.example.cerdascermat.net.QuizPayloads.EndQuestionC2S;
import com.example.cerdascermat.net.QuizPayloads.HostAnswersS2C;
import com.example.cerdascermat.net.QuizPayloads.JudgeC2S;
import com.example.cerdascermat.net.QuizPayloads.NextRoundC2S;
import com.example.cerdascermat.net.QuizPayloads.PlayerEntry;
import com.example.cerdascermat.net.QuizPayloads.SessionSyncS2C;
import com.example.cerdascermat.net.QuizPayloads.SetHostC2S;
import com.example.cerdascermat.net.QuizPayloads.StartQuestionC2S;
import com.example.cerdascermat.net.QuizPayloads.SubmitAnswerC2S;
import com.example.cerdascermat.net.QuizPayloads.SyncRequestC2S;
import com.example.cerdascermat.net.QuizPayloads.ToggleParticipantC2S;
import com.example.cerdascermat.net.QuizPayloads.VerdictS2C;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ModNetworking {
	private ModNetworking() {}

	public static void init() {
		// Tipe paket (harus didaftarkan di sisi common supaya client & server sama-sama tahu)
		PayloadTypeRegistry.playC2S().register(SyncRequestC2S.TYPE, SyncRequestC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(SetHostC2S.TYPE, SetHostC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(ToggleParticipantC2S.TYPE, ToggleParticipantC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(StartQuestionC2S.TYPE, StartQuestionC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(SubmitAnswerC2S.TYPE, SubmitAnswerC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(EndQuestionC2S.TYPE, EndQuestionC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(JudgeC2S.TYPE, JudgeC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(NextRoundC2S.TYPE, NextRoundC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(SessionSyncS2C.TYPE, SessionSyncS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(HostAnswersS2C.TYPE, HostAnswersS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(VerdictS2C.TYPE, VerdictS2C.CODEC);

		// Handler server. Semua input client dianggap tidak dipercaya: selalu divalidasi di QuizSession.
		ServerPlayNetworking.registerGlobalReceiver(SyncRequestC2S.TYPE,
				(payload, ctx) -> sendTo(ctx.server(), ctx.player(), null));

		ServerPlayNetworking.registerGlobalReceiver(SetHostC2S.TYPE, (payload, ctx) -> {
			if (!isOnline(ctx.server(), payload.target())) return;
			if (SESSION.setHost(ctx.player().getUUID(), payload.target())) broadcast(ctx.server(), null);
		});

		ServerPlayNetworking.registerGlobalReceiver(ToggleParticipantC2S.TYPE, (payload, ctx) -> {
			if (!isOnline(ctx.server(), payload.target())) return;
			if (SESSION.toggleParticipant(ctx.player().getUUID(), payload.target())) broadcast(ctx.server(), null);
		});

		ServerPlayNetworking.registerGlobalReceiver(StartQuestionC2S.TYPE, (payload, ctx) -> {
			int now = ctx.server().getTickCount();
			if (SESSION.startQuestion(ctx.player().getUUID(), payload.question(), payload.seconds(), now)) {
				broadcast(ctx.server(), null);
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(SubmitAnswerC2S.TYPE, (payload, ctx) -> {
			if (SESSION.submitAnswer(ctx.player().getUUID(), payload.answer())) sendHostAnswers(ctx.server());
		});

		ServerPlayNetworking.registerGlobalReceiver(EndQuestionC2S.TYPE, (payload, ctx) -> {
			if (SESSION.endQuestionNow(ctx.player().getUUID())) broadcast(ctx.server(), null);
		});

		ServerPlayNetworking.registerGlobalReceiver(JudgeC2S.TYPE, (payload, ctx) -> {
			if (SESSION.judge(ctx.player().getUUID(), payload.target(), payload.correct())) {
				broadcast(ctx.server(), null);
				sendVerdict(ctx.server(), payload.target(), payload.correct());
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(NextRoundC2S.TYPE, (payload, ctx) -> {
			if (SESSION.nextRound(ctx.player().getUUID())) broadcast(ctx.server(), null);
		});

		// Waktu habis ditentukan server, bukan client.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (SESSION.tick(server.getTickCount())) broadcast(server, null);
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> broadcast(server, null));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.getPlayer().getUUID();
			SESSION.playerLeft(id);
			broadcast(server, id); // daftar pemain berubah, jadi selalu broadcast
		});
	}

	private static boolean isOnline(MinecraftServer server, UUID id) {
		return server.getPlayerList().getPlayer(id) != null;
	}

	private static List<PlayerEntry> roster(MinecraftServer server, UUID exclude) {
		Set<UUID> parts = new HashSet<>(SESSION.participants());
		List<PlayerEntry> list = new ArrayList<>();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			UUID id = p.getUUID();
			if (id.equals(exclude)) continue;
			list.add(new PlayerEntry(id, p.getName().getString(), SESSION.score(id), parts.contains(id)));
		}
		return list;
	}

	private static SessionSyncS2C snapshot(MinecraftServer server, UUID exclude) {
		return new SessionSyncS2C(
				SESSION.host(),
				SESSION.phase().ordinal(),
				SESSION.question(),
				SESSION.remainingTicks(server.getTickCount()),
				SESSION.totalTicks(),
				roster(server, exclude));
	}

	private static HostAnswersS2C hostAnswers() {
		List<AnswerEntry> list = new ArrayList<>();
		for (UUID id : SESSION.participants()) {
			list.add(new AnswerEntry(id, SESSION.answerOf(id), SESSION.isJudged(id)));
		}
		return new HostAnswersS2C(list);
	}

	/** Kirim status ke satu pemain (plus daftar jawaban kalau dia host). */
	private static void sendTo(MinecraftServer server, ServerPlayer player, UUID exclude) {
		ServerPlayNetworking.send(player, snapshot(server, exclude));
		if (SESSION.isHost(player.getUUID())) ServerPlayNetworking.send(player, hostAnswers());
	}

	public static void broadcast(MinecraftServer server, UUID exclude) {
		SessionSyncS2C packet = snapshot(server, exclude);
		HostAnswersS2C answers = hostAnswers();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (p.getUUID().equals(exclude)) continue;
			ServerPlayNetworking.send(p, packet);
			if (SESSION.isHost(p.getUUID())) ServerPlayNetworking.send(p, answers);
		}
	}

	private static void sendHostAnswers(MinecraftServer server) {
		UUID host = SESSION.host();
		ServerPlayer p = server.getPlayerList().getPlayer(host);
		if (p != null) ServerPlayNetworking.send(p, hostAnswers());
	}

	/** Verdict hanya untuk yang ikut kuis (host + peserta). */
	private static void sendVerdict(MinecraftServer server, UUID target, boolean correct) {
		VerdictS2C verdict = new VerdictS2C(target, correct);
		Set<UUID> audience = new HashSet<>(SESSION.participants());
		audience.add(SESSION.host());
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (audience.contains(p.getUUID())) ServerPlayNetworking.send(p, verdict);
		}
	}
}
