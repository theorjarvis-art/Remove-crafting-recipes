import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.startup.Entrypoint;

// Launch only the game classes needed by the test; no dedicated server or world.
public class NeoSmoke extends Entrypoint {
    public static void main(String[] args) throws Exception {
        try (var startup = startup(args, true, Dist.DEDICATED_SERVER, true)) {
            var loader = startup.loader().getCurrentClassLoader();
            loader.loadClass("net.minecraft.SharedConstants").getMethod("tryDetectVersion").invoke(null);
            var bootstrap = loader.loadClass("net.minecraft.server.Bootstrap");
            bootstrap.getMethod("bootStrap").invoke(null);
            bootstrap.getMethod("validate").invoke(null);
        }
    }
}
