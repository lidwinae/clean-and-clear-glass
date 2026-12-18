package lidwinae.clean.and.clear.glass.client;

import net.minecraftforge.common.config.Configuration;
import java.io.File;

final class GlassConfig {
    private static Configuration config;
    private static volatile boolean enabled = true;
    private static volatile boolean subtle = false;

    private GlassConfig() {}

    static void load(File file) {
        config = new Configuration(file);
        config.load();
        enabled = config.getBoolean("enabled", "client", true, "Enable connected glass.");
        subtle = config.getBoolean("subtle", "client", false, "Show the two-pixel marks on regular glass.");
        if (config.hasChanged()) config.save();
    }

    static boolean enabled() { return enabled; }
    static boolean subtle() { return subtle; }

    static void save(boolean newEnabled, boolean newSubtle) {
        enabled = newEnabled;
        subtle = newSubtle;
        config.get("client", "enabled", true).set(enabled);
        config.get("client", "subtle", false).set(subtle);
        config.save();
    }
}
