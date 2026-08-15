package net.bondcrystal.brain;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

public class ToolDefinitions {

    private static final String JSON = "["
        + "{\"name\":\"follow_player\",\"description\":\"Start following the player around.\",\"input_schema\":{\"type\":\"object\",\"properties\":{}}},"
        + "{\"name\":\"stop_following\",\"description\":\"Stop following the player and stand in place.\",\"input_schema\":{\"type\":\"object\",\"properties\":{}}},"
        + "{\"name\":\"go_to_coords\",\"description\":\"Walk to specific world coordinates.\",\"input_schema\":{\"type\":\"object\",\"properties\":{\"x\":{\"type\":\"number\"},\"y\":{\"type\":\"number\"},\"z\":{\"type\":\"number\"}},\"required\":[\"x\",\"y\",\"z\"]}},"
        + "{\"name\":\"stop_moving\",\"description\":\"Stop moving / cancel current pathing.\",\"input_schema\":{\"type\":\"object\",\"properties\":{}}},"
        + "{\"name\":\"collect_block\",\"description\":\"Find and break a number of a specific block type nearby, e.g. blockName='oak_log'.\",\"input_schema\":{\"type\":\"object\",\"properties\":{\"blockName\":{\"type\":\"string\"},\"count\":{\"type\":\"number\"}},\"required\":[\"blockName\"]}},"
        + "{\"name\":\"dig_block_at\",\"description\":\"Break a single specific block at exact coordinates.\",\"input_schema\":{\"type\":\"object\",\"properties\":{\"x\":{\"type\":\"number\"},\"y\":{\"type\":\"number\"},\"z\":{\"type\":\"number\"}},\"required\":[\"x\",\"y\",\"z\"]}},"
        + "{\"name\":\"place_block\",\"description\":\"Place a block by its id (e.g. 'dirt', 'oak_planks') at exact coordinates.\",\"input_schema\":{\"type\":\"object\",\"properties\":{\"blockName\":{\"type\":\"string\"},\"x\":{\"type\":\"number\"},\"y\":{\"type\":\"number\"},\"z\":{\"type\":\"number\"}},\"required\":[\"blockName\",\"x\",\"y\",\"z\"]}},"
        + "{\"name\":\"attack_nearest_hostile\",\"description\":\"Find and attack the nearest hostile mob nearby.\",\"input_schema\":{\"type\":\"object\",\"properties\":{}}},"
        + "{\"name\":\"say\",\"description\":\"Send a message in chat.\",\"input_schema\":{\"type\":\"object\",\"properties\":{\"message\":{\"type\":\"string\"}},\"required\":[\"message\"]}}"
        + "]";

    public static JsonArray get() {
        return JsonParser.parseString(JSON).getAsJsonArray();
    }
}
