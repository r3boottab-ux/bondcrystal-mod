package net.bondcrystal.brain;

import com.google.gson.JsonObject;
import net.bondcrystal.entity.CompanionEntity;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Every action the companion can perform. Called from the voice-server HTTP thread, so each
 * dispatch hops onto the integrated server thread (server.execute) for safe world access,
 * then blocks briefly for the result.
 *
 * NOTE ON SCOPE: this v1 supports movement, combat, breaking/placing blocks, and chat.
 * Things like crafting, equipping armor, and eating aren't wired up yet - the JS/Node
 * version of this project shows the same pattern (a case in a switch, matched by a tool
 * definition in ToolDefinitions) if you want to add them here too.
 */
public class CompanionActions {

    public static String dispatch(String name, JsonObject input) throws Exception {
        MinecraftServer server = MinecraftClient.getInstance().getServer();
        if (server == null) {
            throw new Exception("Not hosting a world right now (singleplayer/LAN only).");
        }
        CompletableFuture<String> future = new CompletableFuture<>();
        server.execute(() -> {
            try {
                future.complete(run(server, name, input));
            } catch (Exception e) {
                future.completeExceptionally(e);
            }
        });
        return future.get(20, TimeUnit.SECONDS);
    }

    private static String run(MinecraftServer server, String name, JsonObject input) throws Exception {
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        if (players.isEmpty()) throw new Exception("No player found in the world.");
        ServerPlayerEntity player = players.get(0);
        ServerWorld world = player.getServerWorld();
        CompanionEntity companion = findCompanion(world, player);

        switch (name) {
            case "follow_player": {
                requireCompanion(companion);
                companion.setSitting(false);
                return "Now following you.";
            }
            case "stop_following": {
                requireCompanion(companion);
                companion.setSitting(true);
                return "Stopped following.";
            }
            case "go_to_coords": {
                requireCompanion(companion);
                double x = input.get("x").getAsDouble();
                double y = input.get("y").getAsDouble();
                double z = input.get("z").getAsDouble();
                companion.setSitting(false);
                companion.getNavigation().startMovingTo(x, y, z, 1.0);
                return "Heading to " + (int) x + ", " + (int) y + ", " + (int) z + ".";
            }
            case "stop_moving": {
                requireCompanion(companion);
                companion.getNavigation().stop();
                return "Stopped.";
            }
            case "collect_block": {
                String blockName = input.get("blockName").getAsString();
                int count = input.has("count") ? Math.max(1, input.get("count").getAsInt()) : 1;
                BlockPos origin = companion != null ? companion.getBlockPos() : player.getBlockPos();
                if (companion != null) companion.getNavigation().startMovingTo(origin.getX(), origin.getY(), origin.getZ(), 1.0);
                return collectBlock(world, origin, blockName, count);
            }
            case "dig_block_at": {
                BlockPos pos = new BlockPos(input.get("x").getAsInt(), input.get("y").getAsInt(), input.get("z").getAsInt());
                if (world.isAir(pos)) throw new Exception("No block there to break.");
                world.breakBlock(pos, true);
                return "Broke the block at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ".";
            }
            case "place_block": {
                String blockName = input.get("blockName").getAsString();
                Block block = Registries.BLOCK.get(Identifier.of("minecraft", blockName));
                if (block == Registries.BLOCK.get(Identifier.of("minecraft", "air"))) {
                    throw new Exception("Unknown block \"" + blockName + "\".");
                }
                BlockPos pos = new BlockPos(input.get("x").getAsInt(), input.get("y").getAsInt(), input.get("z").getAsInt());
                world.setBlockState(pos, block.getDefaultState());
                return "Placed " + blockName + " at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ".";
            }
            case "attack_nearest_hostile": {
                requireCompanion(companion);
                Box box = companion.getBoundingBox().expand(24);
                List<HostileEntity> hostiles = world.getEntitiesByClass(HostileEntity.class, box, h -> true);
                if (hostiles.isEmpty()) throw new Exception("No hostile mobs nearby.");
                HostileEntity target = hostiles.get(0);
                companion.setTarget(target);
                companion.getNavigation().startMovingTo(target, 1.2);
                return "Engaging " + target.getType().getName().getString() + ".";
            }
            case "say": {
                String message = input.get("message").getAsString();
                server.getPlayerManager().broadcast(Text.literal("<Companion> " + message), false);
                return "Said it.";
            }
            default:
                throw new Exception("Unknown action \"" + name + "\".");
        }
    }

    private static void requireCompanion(CompanionEntity companion) throws Exception {
        if (companion == null) throw new Exception("No companion has been spawned yet - run /bondcrystal spawn first.");
    }

    private static CompanionEntity findCompanion(ServerWorld world, ServerPlayerEntity player) {
        Box box = player.getBoundingBox().expand(128);
        List<CompanionEntity> found = world.getEntitiesByClass(CompanionEntity.class, box, c -> true);
        return found.isEmpty() ? null : found.get(0);
    }

    private static String collectBlock(ServerWorld world, BlockPos origin, String blockName, int count) throws Exception {
        Block block = Registries.BLOCK.get(Identifier.of("minecraft", blockName));
        if (block == Registries.BLOCK.get(Identifier.of("minecraft", "air"))) {
            throw new Exception("Unknown block \"" + blockName + "\".");
        }
        int radius = 24;
        int broken = 0;
        outer:
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (broken >= count) break outer;
                    BlockPos pos = origin.add(dx, dy, dz);
                    if (world.getBlockState(pos).getBlock() == block) {
                        world.breakBlock(pos, true);
                        broken++;
                    }
                }
            }
        }
        if (broken == 0) throw new Exception("No \"" + blockName + "\" found nearby.");
        return "Collected " + broken + " " + blockName + ".";
    }
}
