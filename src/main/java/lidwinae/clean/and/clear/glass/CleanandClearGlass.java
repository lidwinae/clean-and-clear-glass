package lidwinae.clean.and.clear.glass;

import lidwinae.clean.and.clear.glass.client.CleanAndClearGlassClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(CleanandClearGlass.MODID)
public final class CleanandClearGlass {
    public static final String MODID = "cleanandclearglass";

    public CleanandClearGlass(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            new CleanAndClearGlassClient(context);
        }
    }
}
