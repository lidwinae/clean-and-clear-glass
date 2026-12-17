package lidwinae.clean.and.clear.glass.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import lidwinae.clean.and.clear.glass.client.mixin.sodium.SodiumMixinPlugin;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings;
import net.irisshaders.iris.vertices.BlockSensitiveBufferBuilder;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;

public final class IrisGlassRenderSupport {
    private static final boolean SUPPORTED = SodiumMixinPlugin.supportsIris();

    private IrisGlassRenderSupport() {
    }

    public static boolean isSupported() {
        return SUPPORTED;
    }

    static boolean isShaderPackInUse() {
        return IrisApi.getInstance().isShaderPackInUse();
    }

    static boolean isRenderingShadowPass() {
        return IrisApi.getInstance().isRenderingShadowPass();
    }

    public static boolean hasShadowShader() {
        // The translucent shader accessor returns Iris's terrain shadow shader
        // during the shadow pass. Don't fall back to drawing into the main target.
        return isRenderingShadowPass() && GameRenderer.getRendertypeTranslucentShader() instanceof ExtendedShader;
    }

    static void beginBlock(BufferBuilder buffer, BlockState state, double x, double y, double z) {
        Object2IntMap<BlockState> ids = WorldRenderingSettings.INSTANCE.getBlockStateIds();
        short id = (short) (ids == null ? -1 : ids.getOrDefault(state, -1));
        ((BlockSensitiveBufferBuilder) buffer).beginBlock(id, (short) -1,
                (int) Math.round(x), (int) Math.round(y), (int) Math.round(z));
    }

    static void endBlock(BufferBuilder buffer) {
        ((BlockSensitiveBufferBuilder) buffer).endBlock();
    }

    static RenderType shadowRenderType() {
        return ShadowLayer.TYPE;
    }

    private static final class ShadowLayer extends RenderType {
        // Iris's shader binds the shadow framebuffer; leave the vanilla output target alone.
        private static final RenderType TYPE = create("ccg_iris_glass_shadow", DefaultVertexFormat.BLOCK,
                VertexFormat.Mode.QUADS, BIG_BUFFER_SIZE, false, true, CompositeState.builder()
                        .setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                        .setTextureState(BLOCK_SHEET_MIPPED)
                        .setLightmapState(LIGHTMAP)
                        .createCompositeState(false));

        private ShadowLayer() {
            super("ccg_iris_glass_shadow", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS,
                    BIG_BUFFER_SIZE, false, true, () -> {}, () -> {});
        }
    }
}
