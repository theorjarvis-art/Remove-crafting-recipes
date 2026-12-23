package art.theorjarvis.rcr.mixin;

import com.mojang.serialization.Lifecycle;
import java.util.Optional;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Test-only: exercise both injections during --initSettings, without starting a world.
@Mixin(Bootstrap.class)
abstract class SmokeMixin {
    @Inject(method = "validate", at = @At("RETURN"))
    private static void rcr$test(CallbackInfo ci) {
        Commands.validate();
        var registry = new MappedRegistry<Recipe<?>>(Registries.RECIPE, Lifecycle.stable());
        for (String name : new String[]{"netherite_sword_smithing", "other"}) {
            var recipe = new SmithingTransformRecipe(new Recipe.CommonInfo(true),
                Optional.of(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)),
                Ingredient.of(Items.DIAMOND_SWORD), Optional.of(Ingredient.of(Items.NETHERITE_INGOT)),
                new ItemStackTemplate(Items.NETHERITE_SWORD));
            registry.register(ResourceKey.create(Registries.RECIPE, Identifier.parse(name)),
                recipe, RegistrationInfo.BUILT_IN);
        }
        registry.freeze();
        var map = RecipeMap.create(registry);
        if (map.values().size() != 1 || map.byType(RecipeType.SMITHING).size() != 1 ||
            !map.values().iterator().next().id().identifier().toString().equals("minecraft:other")) {
            throw new AssertionError("Incorrect recipe filtering");
        }
        System.out.println("RCR smoke passed");
    }
}
