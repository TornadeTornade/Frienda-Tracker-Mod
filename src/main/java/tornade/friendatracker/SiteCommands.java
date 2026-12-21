package tornade.friendatracker;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.net.URI;

/**
 * Commandes /site et /link : affichent dans le tchat un lien cliquable vers le site de stats.
 * L'adresse vient de site_url dans config/frienda-tracker.json. Utilisables par tous les joueurs.
 */
public class SiteCommands {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("site").executes(SiteCommands::sendLink));
            dispatcher.register(CommandManager.literal("link").executes(SiteCommands::sendLink));
        });
    }

    private static int sendLink(CommandContext<ServerCommandSource> context) {
        ModConfig config = ModConfig.get();

        if (config.isSiteConfigured()) {
            try {
                String url = config.site_url;
                Text link = Text.literal(url).styled(style -> style
                        .withColor(Formatting.AQUA)
                        .withUnderline(true)
                        .withClickEvent(new ClickEvent.OpenUrl(URI.create(url))));

                context.getSource().sendFeedback(
                        () -> Text.literal("Site du tracker : ").formatted(Formatting.GRAY).append(link),
                        false);
                return 1;
            } catch (IllegalArgumentException e) {
                FriendaTrackerMod.LOGGER.warn("[FriendaTracker] site_url invalide dans la config : {}", config.site_url);
            }
        }

        context.getSource().sendFeedback(
                () -> Text.literal("Le lien du site n'est pas encore configuré.").formatted(Formatting.RED),
                false);
        return 0;
    }
}