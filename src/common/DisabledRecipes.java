package art.theorjarvis.rcr;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;

public final class DisabledRecipes {
    static final Path FILE = Path.of("config", "remove-crafting-recipes.txt");

    static Set<String> read() throws IOException {
        Set<String> ids = new TreeSet<>();
        if (Files.notExists(FILE)) return ids;
        for (String line : Files.readAllLines(FILE)) {
            String id = line.strip();
            if (id.isEmpty() || id.startsWith("#")) continue;
            Identifier parsed = Identifier.tryParse(id);
            if (parsed == null) throw new IOException("Invalid recipe ID: " + id);
            ids.add(parsed.toString());
        }
        return ids;
    }

    static void write(Set<String> ids) throws IOException {
        Files.createDirectories(FILE.getParent());
        Path tmp = Files.createTempFile(FILE.getParent(), "recipes-", ".tmp");
        try {
            Files.write(tmp, ids);
            try {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    public static Stream<Holder.Reference<Recipe<?>>> filter(Stream<Holder.Reference<Recipe<?>>> recipes) {
        try {
            Set<String> ids = read();
            return recipes.filter(r -> !ids.contains(r.key().identifier().toString()));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + FILE, e);
        }
    }
}
