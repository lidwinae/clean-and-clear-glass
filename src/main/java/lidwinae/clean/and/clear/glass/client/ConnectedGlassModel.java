package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;

/** Owns the glass model properties and keeps vanilla render layers independent of CTM. */
abstract class ConnectedGlassModel implements BakedModel {
    private static final ChunkRenderTypeSet CLEAR_BLOCK = ChunkRenderTypeSet.of(RenderType.cutout());
    private static final ChunkRenderTypeSet CLEAR_PANE = ChunkRenderTypeSet.of(RenderType.cutoutMipped());
    private static final ChunkRenderTypeSet COLORED = ChunkRenderTypeSet.of(RenderType.translucent());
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

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        if (state.is(Blocks.GLASS)) return CLEAR_BLOCK;
        if (state.is(Blocks.GLASS_PANE)) return CLEAR_PANE;
        return COLORED;
    }
}
