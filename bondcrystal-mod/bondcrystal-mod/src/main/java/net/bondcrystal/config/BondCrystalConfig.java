package net.bondcrystal.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads/creates config/bondcrystal.json in the game's run directory. */
public class BondCrystalConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static String anthropicApiKey = "";
    public static int voicePort = 8642;

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("bondcrystal.json");
        try {
            if (Files.exists(path)) {
                Data data = GSON.fromJson(Files.readString(path), Data.class);
                if (data != null) {
                    anthropicApiKey = data.anthropicApiKey == null ? "" : data.anthropicApiKey;
                    voicePort = data.voicePort == 0 ? 8642 : data.voicePort;
                }
            } else {
                Data data = new Data();
                data.anthropicApiKey = "PASTE_YOUR_ANTHROPIC_API_KEY_HERE";
                data.voicePort = 8642;
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(data));
                System.out.println("[BondCrystal] Wrote default config to " + path + " - edit it and restart.");
            }
        } catch (IOException e) {
            System.err.println("[BondCrystal] Failed to load/create config: " + e.getMessage());
        }
    }

    private static class Data {
        String anthropicApiKey;
        int voicePort;
    }
}
