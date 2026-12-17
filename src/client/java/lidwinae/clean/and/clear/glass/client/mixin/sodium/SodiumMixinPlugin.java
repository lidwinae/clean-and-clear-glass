package lidwinae.clean.and.clear.glass.client.mixin.sodium;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class SodiumMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        boolean supportedSodium = FabricLoader.getInstance()
                .getModContainer("sodium")
                .map(container -> container.getMetadata().getVersion().getFriendlyString().startsWith("0.5.13"))
                .orElse(false);
        return supportedSodium && (!mixinClassName.endsWith(".IrisShadowRendererMixin") || supportsIris());
    }

    public static boolean supportsIris() {
        return FabricLoader.getInstance()
                .getModContainer("iris")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .map(version -> version.equals("1.7.6") || version.startsWith("1.7.6+"))
                .orElse(false);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
