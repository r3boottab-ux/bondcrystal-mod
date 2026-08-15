package net.bondcrystal.voice;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.bondcrystal.brain.ClaudeAgent;
import net.bondcrystal.config.BondCrystalConfig;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/** A tiny local HTTP endpoint the browser voice console POSTs transcribed text to. */
public class VoiceHttpServer {
    private static final Gson GSON = new Gson();

    public static void start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", BondCrystalConfig.voicePort), 0);
            server.createContext("/command", VoiceHttpServer::handleCommand);
            server.setExecutor(Executors.newCachedThreadPool());
            server.start();
            System.out.println("[BondCrystal] Voice server listening on http://localhost:" + BondCrystalConfig.voicePort);
        } catch (IOException e) {
            System.err.println("[BondCrystal] Failed to start voice server (port already in use?): " + e.getMessage());
        }
    }

    private static void handleCommand(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        exchange.getResponseHeaders().add("Content-Type", "application/json");

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String text = "";
        try {
            JsonObject in = GSON.fromJson(body, JsonObject.class);
            if (in != null && in.has("text")) text = in.get("text").getAsString();
        } catch (Exception ignored) {
        }

        JsonObject out = new JsonObject();
        try {
            if (MinecraftClient.getInstance().getServer() == null) {
                out.addProperty("ok", false);
                out.addProperty("reply", "I'm not hosting a world right now, so I can't act.");
            } else {
                String reply = ClaudeAgent.handleCommand(text);
                out.addProperty("ok", true);
                out.addProperty("reply", reply);
            }
        } catch (Exception e) {
            out.addProperty("ok", false);
            out.addProperty("reply", "Something went wrong: " + e.getMessage());
        }

        byte[] resp = GSON.toJson(out).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, resp.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(resp);
        }
    }
}
