package tornade.friendatracker;

/**
 * Valeurs de connexion à Supabase.
 * Elles ne sont PLUS écrites ici : elles viennent de config/frienda-tracker.json
 * (voir ModConfig.load(), appelé au démarrage du mod).
 */
public class SupabaseConfig {

    // Remplies par ModConfig.load()
    public static String SUPABASE_URL = "";
    public static String SUPABASE_KEY = "";

    // Nom de la table Supabase où on écrit les stats des joueurs
    public static final String TABLE_NAME = "player_stats";
}