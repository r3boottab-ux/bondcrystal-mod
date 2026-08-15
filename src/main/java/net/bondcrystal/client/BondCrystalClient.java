package net.bondcrystal.client;

import net.bondcrystal.config.BondCrystalConfig;
import net.bondcrystal.entity.CompanionEntity;
import net.bondcrystal.entity.ModEntities;
import net.bondcrystal.voice.VoiceHttpServer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

public class BondCrystalClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModEntities.register();

        EntityModelLayerRegistry.registerModelLayer(CompanionEntityModel.LAYER, CompanionEntityModel::getTexturedModelData);
        EntityRendererRegistry.register(ModEntities.COMPANION, CompanionEntityRenderer::new);

        BondCrystalConfig.load();
        VoiceHttpServer.start();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("bondcrystal")
                        .then(ClientCommandManager.literal("spawn").executes(ctx -> {
                            spawnCompanion();
                            return 1;
                        }))));
    }

    private void spawnCompanion() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getServer() == null) {
            if (client.player != null) {
                client.player.sendMessage(
                        Text.literal("Bond Crystal only works while you're hosting the world (singleplayer or LAN)."), false);
            }
            return;
        }
        if (client.player == null) return;
        var playerUuid = client.player.getUuid();

        client.getServer().execute(() -> {
            ServerPlayerEntity sp = client.getServer().getPlayerManager().getPlayer(playerUuid);
            if (sp == null) return;
            ServerWorld world = sp.getServerWorld();
            CompanionEntity companion = new CompanionEntity(ModEntities.COMPANION, world);
            companion.refreshPositionAndAngles(sp.getX() + 1.5, sp.getY(), sp.getZ(), sp.getYaw(), 0);
            companion.setOwnerUuid(sp.getUuid());
            companion.setTamed(true, true);
            world.spawnEntity(companion);
            sp.sendMessage(Text.literal("Your Bond Crystal companion has appeared."), false);
        });
    }
}
