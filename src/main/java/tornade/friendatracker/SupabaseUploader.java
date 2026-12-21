package tornade.friendatracker;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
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
        json.addProperty("villager_trades", stats.villagerTrades());
        json.addProperty("diamond_ores_mined", stats.diamondOresMined());
        json.addProperty("ancient_debris_mined", stats.ancientDebrisMined());
        json.addProperty("xp_level", stats.xpLevel());
        json.addProperty("advancements_completed", stats.advancementsCompleted());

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

    // Envoi groupé des messages du tchat / commandes (table chat_messages).
    // Appel synchrone : il est toujours fait depuis le thread d'arrière-plan de ChatLogger.
    public static boolean insertChatMessages(JsonArray rows) {
        String endpoint = SupabaseConfig.SUPABASE_URL + "/rest/v1/chat_messages";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(15))
                .header("apikey", SupabaseConfig.SUPABASE_KEY)
                .header("Authorization", "Bearer " + SupabaseConfig.SUPABASE_KEY)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(rows.toString()))
                .build();

        try {
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return true;
            }
            FriendaTrackerMod.LOGGER.warn("[FriendaTracker] Échec envoi tchat : code {} / réponse : {}",
                    response.statusCode(), response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            FriendaTrackerMod.LOGGER.error("[FriendaTracker] Erreur réseau (tchat)", e);
        }
        return false;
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
    // NOUVEAU : succès (advancements) du joueur, envoyés en un seul
    // appel groupé (un tableau JSON avec une ligne par succès).
    // Table Supabase : player_advancements (uuid, advancement_id).
    // ============================================================

    public static void upsertPlayerAdvancements(UUID uuid, List<AdvancementStatus> advancements) {
        if (advancements.isEmpty()) {
            return;
        }

        JsonArray array = new JsonArray();
        for (AdvancementStatus advancement : advancements) {
            JsonObject json = new JsonObject();
            json.addProperty("uuid", uuid.toString());
            json.addProperty("advancement_id", advancement.id());
            json.addProperty("advancement_name", advancement.name());
            json.addProperty("unlocked", advancement.unlocked());
            array.add(json);
        }

        String requestBody = array.toString();
        // on_conflict précise la clé unique utilisée pour l'upsert, ici
        // la paire (uuid, advancement_id) : un succès par joueur.
        String endpoint = SupabaseConfig.SUPABASE_URL
                + "/rest/v1/player_advancements?on_conflict=uuid,advancement_id";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("apikey", SupabaseConfig.SUPABASE_KEY)
                .header("Authorization", "Bearer " + SupabaseConfig.SUPABASE_KEY)
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        sendAndLog(request, "succès (" + advancements.size() + ")", uuid.toString());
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