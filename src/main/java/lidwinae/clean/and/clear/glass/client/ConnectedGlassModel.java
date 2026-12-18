package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;

/** Owns the glass model properties. Forge's default render types follow the vanilla block. */
abstract class ConnectedGlassModel implements BakedModel {
    private final TextureAtlasSprite particle;
    private final boolean ambientOcclusion;

    ConnectedGlassModel(TextureAtlasSprite particle, boolean ambientOcclusion) {
        this.particle = particle;
        this.ambientOcclusion = ambientOcclusion;
    }

    @Override public boolean useAmbientOcclusion() { return ambientOcclusion; }
    @Override public boolean isGui3d() { return true; }
    @Override public boolean usesBlockLight() { return true; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public TextureAtlasSprite getParticleIcon() { return particle; }
    @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
}
