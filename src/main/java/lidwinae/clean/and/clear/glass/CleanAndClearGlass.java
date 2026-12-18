package lidwinae.clean.and.clear.glass;

import lidwinae.clean.and.clear.glass.client.GlassClient;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = CleanAndClearGlass.MOD_ID, name = "Clean and Clear Glass", version = "1.12.2",
        acceptedMinecraftVersions = "[1.12.2]", acceptableRemoteVersions = "*",
        clientSideOnly = true, guiFactory = "lidwinae.clean.and.clear.glass.client.GlassGuiFactory")
public final class CleanAndClearGlass {
    public static final String MOD_ID = "cleanandclearglass";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        GlassClient.initialize(event.getSuggestedConfigurationFile());
    }
}
