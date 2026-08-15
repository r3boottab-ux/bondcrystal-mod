package net.bondcrystal.brain;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.bondcrystal.config.BondCrystalConfig;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Sends the player's transcribed voice command to Claude, executes whatever tools it calls, returns the final reply. */
public class ClaudeAgent {
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    private static final String SYSTEM_PROMPT =
        "You are the mind of an AI companion in a Minecraft world, controlling a real entity via tools. " +
        "Act on spoken commands from your player friend, transcribed to text. " +
        "Use tools to actually act in the world, don't just talk about doing things. " +
        "For multi-step goals, break them into a sequence of tool calls, checking each result before continuing. " +
        "If a tool fails, adapt or explain briefly what went wrong. " +
        "Keep your spoken reply short (1-2 sentences), casual and in-character, like a friendly companion on voice chat.";

    public static String handleCommand(String text) throws Exception {
        if (BondCrystalConfig.anthropicApiKey == null || BondCrystalConfig.anthropicApiKey.isBlank()
                || BondCrystalConfig.anthropicApiKey.startsWith("PASTE_")) {
            throw new Exception("No Anthropic API key set in config/bondcrystal.json yet.");
        }

        List<JsonObject> messages = new ArrayList<>();
        messages.add(userTextMessage(text));

        String finalReply = "";
        for (int turn = 0; turn < 6; turn++) {
            JsonObject response = callClaude(messages);
            JsonArray content = response.getAsJsonArray("content");

            JsonArray toolUses = new JsonArray();
            StringBuilder textOut = new StringBuilder();
            for (JsonElement el : content) {
                JsonObject block = el.getAsJsonObject();
                String type = block.get("type").getAsString();
                if (type.equals("text")) {
                    textOut.append(block.get("text").getAsString());
                } else if (type.equals("tool_use")) {
                    toolUses.add(block);
                }
            }
            if (!textOut.isEmpty()) finalReply = textOut.toString();
            if (toolUses.isEmpty()) break;

            JsonObject assistantMsg = new JsonObject();
            assistantMsg.addProperty("role", "assistant");
            assistantMsg.add("content", content);
            messages.add(assistantMsg);

            JsonArray toolResults = new JsonArray();
            for (JsonElement el : toolUses) {
                JsonObject toolUse = el.getAsJsonObject();
                String name = toolUse.get("name").getAsString();
                String id = toolUse.get("id").getAsString();
                JsonObject input = toolUse.has("input") ? toolUse.getAsJsonObject("input") : new JsonObject();

                String resultText;
                try {
                    resultText = CompanionActions.dispatch(name, input);
                } catch (Exception e) {
                    resultText = "Error: " + e.getMessage();
                }

                JsonObject toolResult = new JsonObject();
                toolResult.addProperty("type", "tool_result");
                toolResult.addProperty("tool_use_id", id);
                toolResult.addProperty("content", resultText);
                toolResults.add(toolResult);
            }
            JsonObject userToolMsg = new JsonObject();
            userToolMsg.addProperty("role", "user");
            userToolMsg.add("content", toolResults);
            messages.add(userToolMsg);
        }
        return finalReply.isBlank() ? "..." : finalReply;
    }

    private static JsonObject userTextMessage(String text) {
        JsonObject msg = new JsonObject();
        msg.addProperty("role", "user");
        msg.addProperty("content", text);
        return msg;
    }

    private static JsonObject callClaude(List<JsonObject> messages) throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("model", "claude-sonnet-4-6");
        body.addProperty("max_tokens", 1024);
        body.addProperty("system", SYSTEM_PROMPT);
        body.add("tools", ToolDefinitions.get());

        JsonArray msgArray = new JsonArray();
        for (JsonObject m : messages) msgArray.add(m);
        body.add("messages", msgArray);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.anthropic.com/v1/messages"))
                .header("x-api-key", BondCrystalConfig.anthropicApiKey)
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                .build();

        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
        if (response.statusCode() != 200) {
            String message = json.has("error") ? json.getAsJsonObject("error").get("message").getAsString() : response.body();
            throw new RuntimeException("Claude API error: " + message);
        }
        return json;
    }
}
