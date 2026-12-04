package com.example.cerdascermat;

import com.example.cerdascermat.net.ModNetworking;
import com.example.cerdascermat.quiz.QuizSession;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CerdasCermatMod implements ModInitializer {
	public static final String MOD_ID = "cerdascermat";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Satu sesi kuis per server. Hanya diakses dari server thread. */
	public static final QuizSession SESSION = new QuizSession();

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.init();
		ModNetworking.init();

		// Integrated server (singleplayer/LAN) dipakai ulang antar dunia, jadi reset tiap server start.
		ServerLifecycleEvents.SERVER_STARTING.register(server -> SESSION.reset());
		LOGGER.info("Cerdas Cermat dimuat");
	}
}
