package tornade.friendatracker;

/**
 * Configuration de connexion à Supabase.
 * ⚠️ REMPLACE les deux valeurs ci-dessous par les tiennes (voir Étape 3).
 */
public class SupabaseConfig {

    // L'URL de ton projet Supabase, du genre : https://xxxxxxxxxxxx.supabase.co
    public static final String SUPABASE_URL = "https://llremmfwgvqjuvijvhqz.supabase.co";

    // La clé "service_role" ou "anon" de ton projet Supabase (Settings > API)
    // ⚠️ Utilise la clé "service_role" ici car ce code tourne côté serveur
    // (jamais exposée aux joueurs), elle a le droit d'écrire dans la table.
    public static final String SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImxscmVtbWZ3Z3ZxanV2aWp2aHF6Iiwicm9sZSI6InNlcnZpY2Vfcm9sZSIsImlhdCI6MTc4NzM0NTc0MSwiZXhwIjoyMTAyOTIxNzQxfQ.JkvG1g9HfwtQ-ko19F8Y9F1JxEEsC0lPNcwWDVSL5dE";

    // Nom de la table Supabase où on écrit (créée à l'Étape 3)
    public static final String TABLE_NAME = "player_stats";
}