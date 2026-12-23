package art.theorjarvis.rcr.mixin;

import art.theorjarvis.rcr.DisabledRecipes;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(RecipeMap.class)
abstract class RecipeMapMixin {
    // Filter before both the type and ID indexes are populated.
    @Redirect(method = "create", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;"))
    private static Stream<Holder.Reference<Recipe<?>>> rcr$filter(HolderLookup<Recipe<?>> lookup) {
        return DisabledRecipes.filter(lookup.listElements());
    }
}
