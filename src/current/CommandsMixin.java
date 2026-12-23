package art.theorjarvis.rcr.mixin;

import art.theorjarvis.rcr.RecipeCommands;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.*;
import net.minecraft.commands.suggestions.SuggestionProviders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
abstract class CommandsMixin {
    @Inject(method = "registerVanillaCommands", at = @At("RETURN"))
    private static void rcr$register(CommandDispatcher<CommandSourceStack> dispatcher,
            Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo ci) {
        RecipeCommands.register(dispatcher, CommandPermissionLevels.LEVEL_GAMEMASTERS,
            name -> SuggestionProviders.serverOnly((server, c, b) -> RecipeCommands.suggest(name, server, b)));
    }
}
