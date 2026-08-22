package tornade.friendatracker;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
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

        sendAndLog(request, "stats", stats.username());
    }

    // ============================================================
    // NOUVEAU : ouverture/fermeture de session (table player_sessions)
    // Nécessaire pour : statut "en ligne" du profil, compteur de la
    // sidebar, historique de connexion, heatmap des heures de pointe.
    // ============================================================

    public static void openSession(UUID uuid, String username) {
        JsonObject json = new JsonObject();
        json.addProperty("uuid", uuid.toString());
        json.addProperty("username", username);
        // joined_at est rempli automatiquement par défaut côté Supabase (now())

        String endpoint = SupabaseConfig.SUPABASE_URL + "/rest/v1/player_sessions";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("apikey", SupabaseConfig.SUPABASE_KEY)
                .header("Authorization", "Bearer " + SupabaseConfig.SUPABASE_KEY)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.toString()))
                .build();

        sendAndLog(request, "ouverture session", username);
    }

    public static void closeSession(UUID uuid) {
        JsonObject json = new JsonObject();
        json.addProperty("left_at", java.time.Instant.now().toString());

        // Ferme la (les) session(s) encore ouvertes pour ce joueur.
        String endpoint = SupabaseConfig.SUPABASE_URL
                + "/rest/v1/player_sessions?uuid=eq." + uuid + "&left_at=is.null";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("apikey", SupabaseConfig.SUPABASE_KEY)
                .header("Authorization", "Bearer " + SupabaseConfig.SUPABASE_KEY)
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(json.toString()))
                .build();

        sendAndLog(request, "fermeture session", uuid.toString());
    }

    // ============================================================

    private static void sendAndLog(HttpRequest request, String label, String username) {
        CompletableFuture<HttpResponse<String>> future =
                CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString());

        future.thenAccept(response -> {
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                FriendaTrackerMod.LOGGER.info(
                        "[FriendaTracker] {} envoyé pour {} (code {})",
                        label, username, response.statusCode());
            } else {
                FriendaTrackerMod.LOGGER.warn(
                        "[FriendaTracker] Échec {} pour {} : code {} / réponse : {}",
                        label, username, response.statusCode(), response.body());
            }
        }).exceptionally(error -> {
            FriendaTrackerMod.LOGGER.error(
                    "[FriendaTracker] Erreur réseau ({}) pour {}",
                    label, username, error);
            return null;
        });
    }
}
