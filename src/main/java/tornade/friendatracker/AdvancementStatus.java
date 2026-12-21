package tornade.friendatracker;

/**
 * Représente l'état d'un succès (advancement) pour un joueur donné :
 * son identifiant technique, son nom affiché en jeu, et s'il est débloqué.
 */
public record AdvancementStatus(
        String id,
        String name,
        boolean unlocked
) {}