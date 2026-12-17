package lidwinae.clean.and.clear.glass.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.math.Matrix4f;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.coderbot.iris.Iris;
import net.coderbot.iris.block_rendering.BlockRenderingSettings;
import net.coderbot.iris.pipeline.WorldRenderingPhase;
import net.coderbot.iris.pipeline.WorldRenderingPipeline;
import net.coderbot.iris.vertices.BlockSensitiveBufferBuilder;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.opengl.GL11;

import java.util.function.ToIntFunction;

final class IrisGlassRenderSupport {
    private IrisGlassRenderSupport() {
    }

    static boolean isShaderPackInUse() {
        return IrisApi.getInstance().isShaderPackInUse();
    }

    static boolean isRenderingShadowPass() {
        return IrisApi.getInstance().isRenderingShadowPass();
    }

    static int drawTerrain(Matrix4f view, boolean shadow, ToIntFunction<RenderType> draw) {
        WorldRenderingPipeline pipeline = Iris.getPipelineManager().getPipelineNullable();
        if (pipeline == null) {
            return 0;
        }

        WorldRenderingPhase previousPhase = pipeline.getPhase();
        // Iris 1.4.5 selects its program and framebuffer immediately before glDrawArrays.
        // It needs the terrain phase and the fixed-function model-view matrix for that draw.
        pipeline.setPhase(WorldRenderingPhase.TERRAIN_TRANSLUCENT);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        try {
            RenderSystem.loadIdentity();
            RenderSystem.multMatrix(view);
            return draw.applyAsInt(shadow ? GlassLayers.SHADOW : GlassLayers.TRANSLUCENT);
        } finally {
            RenderSystem.popMatrix();
            pipeline.setPhase(previousPhase);
        }
    }

    static void beginBlock(BufferBuilder buffer, BlockState state, double x, double y, double z) {
        Object2IntMap<BlockState> ids = BlockRenderingSettings.INSTANCE.getBlockStateIds();
        short id = (short) (ids == null ? -1 : ids.getOrDefault(state, -1));
        ((BlockSensitiveBufferBuilder) buffer).beginBlock(id, (short) -1,
                (int) Math.round(x), (int) Math.round(y), (int) Math.round(z));
    }

    static void endBlock(BufferBuilder buffer) {
        ((BlockSensitiveBufferBuilder) buffer).endBlock();
    }

    private static final class GlassLayers extends RenderType {
        // Don't bind Vanilla's translucent framebuffer over Iris's render targets.
        private static final RenderType TRANSLUCENT = glassLayer("ccg_iris_glass", true);
        private static final RenderType SHADOW = glassLayer("ccg_iris_glass_shadow", false);

        private static RenderType glassLayer(String name, boolean blend) {
            return create(name, DefaultVertexFormat.BLOCK, GL11.GL_QUADS, 2 * 1024 * 1024,
                    false, true, CompositeState.builder()
                            .setTextureState(BLOCK_SHEET_MIPPED)
                            .setLightmapState(LIGHTMAP)
                            .setShadeModelState(SMOOTH_SHADE)
                            .setTransparencyState(blend ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
                            .createCompositeState(false));
        }

        private GlassLayers() {
            super("ccg_iris_glass", DefaultVertexFormat.BLOCK, GL11.GL_QUADS,
                    0, false, false, () -> {}, () -> {});
        }
    }
}
