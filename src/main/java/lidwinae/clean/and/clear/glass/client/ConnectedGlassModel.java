package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Independent model properties: do not inherit another mod's glass wrapper. */
abstract class ConnectedGlassModel implements IBakedModel {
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
    @Override public ItemOverrideList getOverrides() { return ItemOverrideList.EMPTY; }
}
