package tornade.friendatracker;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class FriendaTrackerMod implements ModInitializer {

    public static final String MOD_ID = "frienda-tracker";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private ScheduledExecutorService scheduler;

    @Override
    public void onInitialize() {
        LOGGER.info("[FriendaTracker] Initialisation du mod");

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            sendStatsForPlayer(player);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(this::startBatchScheduler);

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            LOGGER.info("[FriendaTracker] Serveur en cours d'arrêt, envoi final des stats");
            sendStatsForAllPlayers(server);
            if (scheduler != null) {
                scheduler.shutdown();
            }
        });
    }

    private void startBatchScheduler(MinecraftServer server) {
        scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {
            server.execute(() -> {
                LOGGER.info("[FriendaTracker] Sauvegarde groupée (15 min) en cours...");
                sendStatsForAllPlayers(server);
            });
        }, 15, 15, TimeUnit.MINUTES);
    }

    private void sendStatsForAllPlayers(MinecraftServer server) {
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        for (ServerPlayerEntity player : players) {
            sendStatsForPlayer(player);
        }
    }

    private void sendStatsForPlayer(ServerPlayerEntity player) {
        PlayerStats stats = PlayerStatsCollector.collect(player);
        SupabaseUploader.upsertPlayerStats(stats);
    }
}