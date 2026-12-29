package com.zaas.fasteq;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/** Sprawdza login i hasło licencji na stronie ZaAs. */
public final class License {
	private static final String URL = "https://zaas-mody.vercel.app/api";
	private static final String MOD = "fasteq_Zas";
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fasteq_zas_license.json");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final int RECHECK_TICKS = 20 * 60 * 10;

	private static volatile boolean valid;
	private static volatile String status = "Brak licencji";
	private static String login = "";
	private static String password = "";
	private static int ticks;

	private License() {
	}

	public static boolean valid() {
		return valid;
	}

	public static String status() {
		return status;
	}

	public static String login() {
		return login;
	}

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				JsonObject json = new Gson().fromJson(Files.readString(FILE), JsonObject.class);
				login = json.get("login").getAsString();
				password = json.get("password").getAsString();
				check();
			}
		} catch (IOException | RuntimeException e) {
			status = "Nie można odczytać licencji";
		}
	}

	public static void save(String newLogin, String newPassword) {
		login = newLogin.trim();
		password = newPassword.trim();
		JsonObject json = new JsonObject();
		json.addProperty("login", login);
		json.addProperty("password", password);
		try {
			Files.writeString(FILE, json.toString());
		} catch (IOException e) {
			status = "Nie można zapisać licencji";
		}
		check();
	}

	/** Co 10 minut sprawdza ponownie, żeby wyłączenie w panelu zadziałało. */
	public static void tick(Minecraft client) {
		if (!login.isEmpty() && ++ticks >= RECHECK_TICKS) {
			check();
		}
	}

	private static void check() {
		ticks = 0;
		status = "Sprawdzam...";
		JsonObject body = new JsonObject();
		body.addProperty("action", "check");
		body.addProperty("mod", MOD);
		body.addProperty("login", login);
		body.addProperty("password", password);
		HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
				.timeout(Duration.ofSeconds(15))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
				.build();
		HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).whenComplete((response, error) -> {
			try {
				if (error != null || response.statusCode() != 200) {
					throw new IllegalStateException();
				}
				valid = new Gson().fromJson(response.body(), JsonObject.class).get("ok").getAsBoolean();
				status = valid ? "Licencja aktywna" : "Zły login lub hasło, albo licencja wyłączona";
			} catch (RuntimeException e) {
				// bez odpowiedzi serwera zostaje ostatni wynik (na starcie: brak dostępu)
				status = "Brak połączenia z serwerem licencji";
			}
		});
	}
}
