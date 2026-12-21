package tornade.friendatracker.mixin;

import com.mojang.brigadier.ParseResults;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tornade.friendatracker.ChatLogger;

@Mixin(CommandManager.class)
public class CommandManagerMixin {

    // require = 0 : si la signature change dans une future version, le serveur démarre
    // quand même (les commandes ne sont simplement plus enregistrées).
    @Inject(method = "execute", at = @At("HEAD"), require = 0)
    private void friendatracker$logCommand(ParseResults<ServerCommandSource> parseResults,
                                           String command, CallbackInfo ci) {
        ServerPlayerEntity player = parseResults.getContext().getSource().getPlayer();
        if (player != null) { // ignore la console, les command blocks, les fonctions
            ChatLogger.logCommand(player.getUuid(), player.getNameForScoreboard(), command);
        }
    }
}