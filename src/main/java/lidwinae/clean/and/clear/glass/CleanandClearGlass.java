package lidwinae.clean.and.clear.glass;

import lidwinae.clean.and.clear.glass.client.CleanAndClearGlassClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

@Mod(CleanandClearGlass.MODID)
public final class CleanandClearGlass {
    public static final String MODID = "cleanandclearglass";

    public CleanandClearGlass() {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            new CleanAndClearGlassClient();
        }
    }
}
