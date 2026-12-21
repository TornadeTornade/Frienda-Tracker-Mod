package tornade.friendatracker;

import net.minecraft.advancement.AdvancementDisplay;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.StatHandler;
import net.minecraft.stat.Stats;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Rassemble toutes les statistiques d'un joueur à partir de son StatHandler.
 */
public class PlayerStatsCollector {

    public static PlayerStats collect(ServerPlayerEntity player) {
        StatHandler stats = player.getStatHandler();

        int playtimeTicks = stats.getStat(Stats.CUSTOM, Stats.PLAY_TIME);
        long playtimeSeconds = playtimeTicks / 20L;

        int deaths = stats.getStat(Stats.CUSTOM, Stats.DEATHS);
        int playerKills = stats.getStat(Stats.CUSTOM, Stats.PLAYER_KILLS);
        int mobKills = stats.getStat(Stats.CUSTOM, Stats.MOB_KILLS);
        int jumps = stats.getStat(Stats.CUSTOM, Stats.JUMP);
        int itemsDropped = stats.getStat(Stats.CUSTOM, Stats.DROP);
        int itemsEnchanted = stats.getStat(Stats.CUSTOM, Stats.ENCHANT_ITEM);

        // Dégâts : Minecraft stocke ces valeurs x10 par rapport aux points
        // de vie réels (10 = 1 point de vie = un demi-cœur). On divise pour
        // avoir un nombre de points de vie "lisible".
        long damageDealt = stats.getStat(Stats.CUSTOM, Stats.DAMAGE_DEALT) / 10;
        long damageTaken = stats.getStat(Stats.CUSTOM, Stats.DAMAGE_TAKEN) / 10;

        // Distance : chaque stat est en centimètres (100 cm = 1 bloc = 1 mètre).
        // On additionne les modes de déplacement demandés, puis convertit en mètres.
        long distanceCm = 0L;
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.WALK_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.SPRINT_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.CROUCH_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.SWIM_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.AVIATE_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.BOAT_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.MINECART_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.HORSE_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.CLIMB_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.WALK_ON_WATER_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.WALK_UNDER_WATER_ONE_CM);
        distanceCm += stats.getStat(Stats.CUSTOM, Stats.STRIDER_ONE_CM); 
        double distanceMeters = distanceCm / 100.0;

        // Blocs cassés : on additionne la stat "MINED" pour CHAQUE type de
        // bloc du jeu (~1000 blocs), car il n'existe pas de total unique.
        long blocksBroken = 0L;
        for (Block block : Registries.BLOCK) {
            blocksBroken += stats.getStat(Stats.MINED, block);
        }

        // Blocs posés : approximation via la stat "USED" (utilisation d'un
        // objet) pour tous les objets qui sont des blocs.
        long blocksPlaced = 0L;
        for (Item item : Registries.ITEM) {
            if (item instanceof BlockItem) {
                blocksPlaced += stats.getStat(Stats.USED, item);
            }
        }

        // Échanges avec les villageois.
        int villagerTrades = stats.getStat(Stats.CUSTOM, Stats.TRADED_WITH_VILLAGER);

        // Minerai de diamant miné : on additionne la version normale et la
        // version "deepslate" (les deux existent depuis la 1.17).
        long diamondOresMined = stats.getStat(Stats.MINED, Blocks.DIAMOND_ORE)
                + stats.getStat(Stats.MINED, Blocks.DEEPSLATE_DIAMOND_ORE);

        // Ancien débris récolté (Nether, niveau du Netherite).
        long ancientDebrisMined = stats.getStat(Stats.MINED, Blocks.ANCIENT_DEBRIS);

        // Niveau d'expérience actuel du joueur.
        int xpLevel = player.experienceLevel;

        // Nombre de succès (advancements) débloqués. On parcourt tous les
        // succès existants sur le serveur et on compte ceux marqués "done"
        // dans le suivi de progression du joueur.
        int advancementsCompleted = 0;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) {
            for (AdvancementEntry advancement : server.getAdvancementLoader().getAdvancements()) {
                AdvancementProgress progress = player.getAdvancementTracker().getProgress(advancement);
                if (progress.isDone()) {
                    advancementsCompleted++;
                }
            }
        }

        return new PlayerStats(
                player.getUuid(),
                player.getNameForScoreboard(),
                playtimeSeconds,
                deaths,
                playerKills,
                mobKills,
                blocksBroken,
                blocksPlaced,
                distanceMeters,
                damageDealt,
                damageTaken,
                jumps,
                itemsEnchanted,
                itemsDropped,
                villagerTrades,
                diamondOresMined,
                ancientDebrisMined,
                xpLevel,
                advancementsCompleted
        );
    }

    /**
     * Liste détaillée de tous les succès du jeu avec, pour chacun, son
     * identifiant, son nom affiché en jeu, et s'il est débloqué ou non
     * par ce joueur. Les succès "techniques" liés aux recettes (sans
     * titre affiché) sont ignorés.
     */
    public static List<AdvancementStatus> collectAdvancements(ServerPlayerEntity player) {
        List<AdvancementStatus> result = new ArrayList<>();

        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) {
            return result;
        }

        for (AdvancementEntry advancement : server.getAdvancementLoader().getAdvancements()) {
            Optional<AdvancementDisplay> display = advancement.value().display();
            if (display.isEmpty()) {
                // Pas de titre affiché (souvent un succès caché lié à une
                // recette) : on ne l'expose pas sur le site.
                continue;
            }

            String name = display.get().getTitle().getString();
            boolean unlocked = player.getAdvancementTracker().getProgress(advancement).isDone();

            result.add(new AdvancementStatus(advancement.id().toString(), name, unlocked));
        }

        return result;
    }
}