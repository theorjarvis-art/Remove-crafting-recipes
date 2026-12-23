package art.theorjarvis.rcr;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import java.io.IOException;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import static net.minecraft.commands.Commands.*;

public final class RecipeCommands {
    private static boolean reloading;
    private static final String HELP = "/recipes disable|enable <recipe> · disableitem <item> · "
        + "disablegroup|enablegroup netherite · list · reset · reload";

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, PermissionCheck permission,
            Function<String, SuggestionProvider<CommandSourceStack>> suggestions) {
        var root = literal("recipes").requires(hasPermission(permission)).executes(c -> help(c.getSource()));
        root.then(literal("help").executes(c -> help(c.getSource())));
        for (String name : List.of("disable", "enable", "disableitem")) {
            root.then(literal(name).then(argument("id", IdentifierArgument.id())
                .suggests(suggestions.apply(name))
                .executes(c -> run(c.getSource(), name, IdentifierArgument.getId(c, "id").toString()))));
        }
        for (String name : List.of("disablegroup", "enablegroup")) {
            root.then(literal(name).then(literal("netherite").executes(c -> run(c.getSource(), name, ""))));
        }
        for (String name : List.of("list", "reset", "reload")) {
            root.then(literal(name).executes(c -> run(c.getSource(), name, "")));
        }
        dispatcher.register(root);
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(HELP), false);
        return 1;
    }

    public static CompletableFuture<Suggestions> suggest(String name, MinecraftServer server, SuggestionsBuilder b) {
        try {
            Stream<String> ids = switch (name) {
                case "enable" -> DisabledRecipes.read().stream();
                case "disableitem" -> BuiltInRegistries.ITEM.keySet().stream().map(Object::toString);
                default -> active(server);
            };
            ids.filter(id -> id.contains(b.getRemainingLowerCase())).forEach(b::suggest);
        } catch (IOException ignored) {
            // Execution reports the configuration error to the operator.
        }
        return b.buildFuture();
    }

    private static Stream<String> active(MinecraftServer server) {
        return server.getRecipeManager().getRecipes().stream().map(r -> r.id().identifier().toString());
    }

    private static boolean netherite(String id) {
        return id.startsWith("minecraft:netherite_") && id.endsWith("_smithing");
    }

    private static int fail(CommandSourceStack source, String text) {
        source.sendFailure(Component.literal(text));
        return 0;
    }

    private static int run(CommandSourceStack source, String action, String id) {
        if (reloading) return fail(source, "A recipe reload is in progress.");
        var server = source.getServer();
        try {
            Set<String> disabled = DisabledRecipes.read();
            int before = disabled.size();
            switch (action) {
                case "list" -> {
                    source.sendSuccess(() -> Component.literal("Disabled (" + before + "): "
                        + (disabled.isEmpty() ? "none" : String.join(", ", disabled))), false);
                    return 1;
                }
                case "disable" -> {
                    if (active(server).noneMatch(id::equals)) return fail(source, "No active recipe: " + id);
                    disabled.add(id);
                }
                case "enable" -> disabled.remove(id);
                case "disablegroup" -> active(server).filter(RecipeCommands::netherite).forEach(disabled::add);
                case "enablegroup" -> disabled.removeIf(RecipeCommands::netherite);
                case "disableitem" -> {
                    var context = SlotDisplayContext.fromLevel(source.getLevel());
                    for (var recipe : server.getRecipeManager().getRecipes()) {
                        boolean match = recipe.value().display().stream()
                            .flatMap(d -> d.result().resolveForStacks(context).stream())
                            .anyMatch(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(id));
                        if (match) disabled.add(recipe.id().identifier().toString());
                    }
                }
                case "reset" -> disabled.clear();
                case "reload" -> {}
                default -> throw new IllegalArgumentException(action);
            }
            int changed = Math.abs(before - disabled.size());
            if (!action.equals("reload")) {
                if (changed == 0) return fail(source, "No matching recipes to change. Try /recipes list.");
                DisabledRecipes.write(disabled);
            }
            reloading = true;
            try {
                server.reloadResources(List.copyOf(server.getPackRepository().getSelectedIds()))
                    .whenCompleteAsync((result, error) -> {
                        reloading = false;
                        if (error != null) {
                            fail(source, "Data reload failed. Check the log and retry /recipes reload. Saved settings remain.");
                        } else {
                            source.sendSuccess(() -> Component.literal("Recipes reloaded. Changed: " + changed
                                + ". Disabled: " + disabled.size() + "."), true);
                        }
                    }, server);
            } catch (RuntimeException e) {
                reloading = false;
                throw e;
            }
            return 1;
        } catch (IOException e) {
            return fail(source, "Check " + DisabledRecipes.FILE + ": " + e.getMessage());
        }
    }
}
