package tornade.friendatracker;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;

public class SupabaseUploader {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public static void upsertPlayerStats(PlayerStats stats) {

        JsonObject json = new JsonObject();
        json.addProperty("uuid", stats.uuid().toString());
        json.addProperty("username", stats.username());
        json.addProperty("playtime_seconds", stats.playtimeSeconds());
        json.addProperty("deaths", stats.deaths());
        json.addProperty("player_kills", stats.playerKills());
        json.addProperty("mob_kills", stats.mobKills());
        json.addProperty("blocks_broken", stats.blocksBroken());
        json.addProperty("blocks_placed", stats.blocksPlaced());
        json.addProperty("distance_meters", stats.distanceMeters());
        json.addProperty("damage_dealt", stats.damageDealt());
        json.addProperty("damage_taken", stats.damageTaken());
        json.addProperty("jumps", stats.jumps());
        json.addProperty("items_enchanted", stats.itemsEnchanted());
        json.addProperty("items_dropped", stats.itemsDropped());

        String requestBody = json.toString();
        String endpoint = SupabaseConfig.SUPABASE_URL + "/rest/v1/" + SupabaseConfig.TABLE_NAME;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("apikey", SupabaseConfig.SUPABASE_KEY)
                .header("Authorization", "Bearer " + SupabaseConfig.SUPABASE_KEY)
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        CompletableFuture<HttpResponse<String>> future =
                CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString());

        future.thenAccept(response -> {
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                FriendaTrackerMod.LOGGER.info(
                        "[FriendaTracker] Stats envoyées pour {} (code {})",
                        stats.username(), response.statusCode());
            } else {
                FriendaTrackerMod.LOGGER.warn(
                        "[FriendaTracker] Échec envoi stats pour {} : code {} / réponse : {}",
                        stats.username(), response.statusCode(), response.body());
            }
        }).exceptionally(error -> {
            FriendaTrackerMod.LOGGER.error(
                    "[FriendaTracker] Erreur réseau lors de l'envoi des stats de {}",
                    stats.username(), error);
            return null;
        });
    }
}