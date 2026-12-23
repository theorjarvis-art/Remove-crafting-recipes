package art.theorjarvis.rcr.mixin;

import art.theorjarvis.rcr.RecipeCommands;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
abstract class CommandsMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void rcr$register(CallbackInfo ci) {
        RecipeCommands.register(((Commands)(Object)this).getDispatcher(), Commands.LEVEL_GAMEMASTERS,
            name -> (c, b) -> RecipeCommands.suggest(name, c.getSource().getServer(), b));
    }
}
