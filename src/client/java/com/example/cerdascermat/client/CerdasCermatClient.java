package com.example.cerdascermat.client;

import com.example.cerdascermat.CerdasCermatMod;
import com.example.cerdascermat.client.fx.Effects;
import com.example.cerdascermat.net.QuizPayloads.HostAnswersS2C;
import com.example.cerdascermat.net.QuizPayloads.SessionSyncS2C;
import com.example.cerdascermat.net.QuizPayloads.VerdictS2C;
import com.example.cerdascermat.quiz.QuizSession.Phase;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class CerdasCermatClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(CerdasCermatMod.id("main"));

	private static KeyMapping openMenuKey;

	@Override
	public void onInitializeClient() {
		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.cerdascermat.open_menu",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_F7,
				CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.consumeClick()) ScreenRouter.openMenu(client);
		});

		// Handler client berjalan di render thread, aman untuk menyentuh state UI.
		ClientPlayNetworking.registerGlobalReceiver(SessionSyncS2C.TYPE, (payload, ctx) -> {
			Phase prev = ClientQuizState.apply(payload);
			ScreenRouter.onSync(Minecraft.getInstance(), prev);
		});

		ClientPlayNetworking.registerGlobalReceiver(HostAnswersS2C.TYPE,
				(payload, ctx) -> ClientQuizState.applyAnswers(payload));

		ClientPlayNetworking.registerGlobalReceiver(VerdictS2C.TYPE, (payload, ctx) -> {
			Minecraft mc = Minecraft.getInstance();
			UUID me = ScreenRouter.me(mc);
			ScreenRouter.ensureOpen(mc);
			Effects.verdict(payload.correct(), payload.player().equals(me), ClientQuizState.nameOf(payload.player()));
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientQuizState.clear());
	}
}
