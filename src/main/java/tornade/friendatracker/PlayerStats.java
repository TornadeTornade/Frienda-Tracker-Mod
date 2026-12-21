package tornade.friendatracker;

import java.util.UUID;

/**
 * Regroupe toutes les statistiques d'un joueur à un instant T.
 * Un "record" Java génère automatiquement les getters (ex: stats.uuid()).
 */
public record PlayerStats(
        UUID uuid,
        String username,
        long playtimeSeconds,
        int deaths,
        int playerKills,
        int mobKills,
        long blocksBroken,
        long blocksPlaced,
        double distanceMeters,
        long damageDealt,
        long damageTaken,
        int jumps,
        int itemsEnchanted,
        int itemsDropped,
        int villagerTrades,
        long diamondOresMined,
        long ancientDebrisMined,
        int xpLevel,
        int advancementsCompleted
) {}