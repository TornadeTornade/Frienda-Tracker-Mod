package tornade.friendatracker;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Enregistre les messages du tchat et les commandes des joueurs, puis les envoie
 * à Supabase par lots (toutes les 3 secondes) dans la table chat_messages.
 */
public class ChatLogger {

    private static final int MAX_LENGTH = 500;
    private static final int BATCH_SIZE = 200;
    private static final int MAX_QUEUE = 2000; // protège la mémoire si Supabase est injoignable

    /**
     * Commandes JAMAIS enregistrées : mots de passe (plugins d'auth) et messages privés.
     * Le site est public : ajoute ici toute commande dont les arguments sont sensibles.
     */
    private static final Set<String> IGNORED_COMMANDS = Set.of(
            "login", "l", "log", "register", "reg", "unregister", "changepassword", "cp",
            "msg", "tell", "w", "whisper", "r", "reply", "tm", "teammsg", "dm", "mail"
    );

    private static final ConcurrentLinkedQueue<JsonObject> QUEUE = new ConcurrentLinkedQueue<>();
    private static ScheduledExecutorService flusher;

    public static synchronized void start() {
        if (flusher != null) {
            return;
        }
        flusher = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "frienda-chat-flusher");
            t.setDaemon(true);
            return t;
        });
        flusher.scheduleWithFixedDelay(ChatLogger::flush, 3, 3, TimeUnit.SECONDS);
    }

    public static synchronized void stop() {
        if (flusher == null) {
            return;
        }
        flusher.shutdown();
        flush(); // dernier envoi avant l'arrêt du serveur
        flusher = null;
    }

    public static void logChat(UUID uuid, String username, String message) {
        enqueue(uuid, username, "chat", message);
    }

    /** @param command la commande telle que tapée, sans le "/" initial */
    public static void logCommand(UUID uuid, String username, String command) {
        if (command == null || command.isBlank()) {
            return;
        }
        String name = command.trim().split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        int colon = name.indexOf(':'); // minecraft:msg -> msg
        if (colon >= 0) {
            name = name.substring(colon + 1);
        }
        if (IGNORED_COMMANDS.contains(name)) {
            return;
        }
        enqueue(uuid, username, "command", "/" + command.trim());
    }

    private static void enqueue(UUID uuid, String username, String type, String content) {
        if (content == null || content.isBlank() || QUEUE.size() >= MAX_QUEUE) {
            return;
        }
        if (content.length() > MAX_LENGTH) {
            content = content.substring(0, MAX_LENGTH);
        }
        JsonObject row = new JsonObject();
        row.addProperty("uuid", uuid.toString());
        row.addProperty("username", username);
        row.addProperty("type", type);
        row.addProperty("content", content);
        QUEUE.add(row);
    }

    private static void flush() {
        try {
            while (!QUEUE.isEmpty()) {
                JsonArray batch = new JsonArray();
                JsonObject row;
                while (batch.size() < BATCH_SIZE && (row = QUEUE.poll()) != null) {
                    batch.add(row);
                }
                if (batch.isEmpty()) {
                    return;
                }
                if (!SupabaseUploader.insertChatMessages(batch)) {
                    // échec : on remet les lignes dans la file pour le prochain tour
                    batch.forEach(e -> QUEUE.add(e.getAsJsonObject()));
                    return;
                }
            }
        } catch (Exception e) {
            FriendaTrackerMod.LOGGER.error("[FriendaTracker] Erreur lors de l'envoi du tchat", e);
        }
    }
}