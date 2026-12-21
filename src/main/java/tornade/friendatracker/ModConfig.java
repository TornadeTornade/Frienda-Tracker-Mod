package tornade.friendatracker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuration du mod, lue dans config/frienda-tracker.json (dossier "config" du serveur).
 * Le fichier est créé automatiquement au premier démarrage avec des valeurs d'exemple.
 */
public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    // Les noms des champs sont ceux qui apparaissent dans le fichier JSON.
    public String supabase_url = "https://VOTRE-PROJET.supabase.co";
    public String supabase_key = "VOTRE_CLE_SERVICE_ROLE";
    public String site_url = "https://VOTRE-SITE.vercel.app";
    public int stats_interval_minutes = 15;

    private static ModConfig instance = new ModConfig();

    public static ModConfig get() {
        return instance;
    }

    /** À appeler une seule fois, tout au début de onInitialize(). */
    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("frienda-tracker.json");
        ModConfig loaded = new ModConfig();

        try {
            if (Files.exists(path)) {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                if (json.startsWith("\uFEFF")) { // BOM ajouté par certains éditeurs Windows
                    json = json.substring(1);
                }
                ModConfig read = GSON.fromJson(json, ModConfig.class);
                if (read != null) {
                    loaded = read;
                }
            } else {
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(loaded), StandardCharsets.UTF_8);
                FriendaTrackerMod.LOGGER.warn("[FriendaTracker] Fichier de config créé : {}", path);
            }
        } catch (IOException | RuntimeException e) {
            // Fichier illisible ou JSON invalide : on ne l'écrase surtout pas, on garde les valeurs d'exemple.
            FriendaTrackerMod.LOGGER.error("[FriendaTracker] Impossible de lire {} (JSON invalide ?)", path, e);
        }

        loaded.normalize();
        instance = loaded;

        // SupabaseUploader lit ces deux valeurs : on les lui transmet.
        SupabaseConfig.SUPABASE_URL = loaded.supabase_url;
        SupabaseConfig.SUPABASE_KEY = loaded.supabase_key;
    }

    private void normalize() {
        supabase_url = clean(supabase_url);
        supabase_key = supabase_key == null ? "" : supabase_key.trim();
        site_url = clean(site_url);

        if (stats_interval_minutes < 1 || stats_interval_minutes > 1440) {
            FriendaTrackerMod.LOGGER.warn(
                    "[FriendaTracker] stats_interval_minutes ({}) doit être entre 1 et 1440 : valeur remise à 15",
                    stats_interval_minutes);
            stats_interval_minutes = 15;
        }
    }

    // Retire les espaces et le "/" final (https://site.com/ -> https://site.com).
    private static String clean(String url) {
        if (url == null) {
            return "";
        }
        url = url.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    public boolean isSupabaseConfigured() {
        return isRealUrl(supabase_url) && !supabase_key.isEmpty() && !supabase_key.contains("VOTRE");
    }

    public boolean isSiteConfigured() {
        return isRealUrl(site_url);
    }

    private static boolean isRealUrl(String url) {
        return (url.startsWith("https://") || url.startsWith("http://")) && !url.contains("VOTRE");
    }
}