package lidwinae.clean.and.clear.glass.client;

import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.vector.Matrix4f;
import org.apache.logging.log4j.LogManager;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/** Optional Oculus 1.4.8 bridge. No Oculus classes are linked by the mod's build or vanilla path. */
final class OculusGlassRenderSupport {
    private static final int GL_MODELVIEW = 0x1700;
    private static final int GL_QUADS = 0x0007;
    private final Method apiInstance, shaderPackInUse, shadowPass;
    private final Method pipelineManager, activePipeline, getPhase, setPhase;
    private final Method getBlockIds, beginBlock, endBlock;
    private final Object blockSettings, translucentPhase;

    private OculusGlassRenderSupport() throws ReflectiveOperationException {
        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        Class<?> iris = Class.forName("net.coderbot.iris.Iris");
        Class<?> manager = Class.forName("net.coderbot.iris.pipeline.PipelineManager");
        Class<?> pipeline = Class.forName("net.coderbot.iris.pipeline.WorldRenderingPipeline");
        Class<?> phase = Class.forName("net.coderbot.iris.pipeline.WorldRenderingPhase");
        Class<?> settings = Class.forName("net.coderbot.iris.block_rendering.BlockRenderingSettings");
        Class<?> blockBuffer = Class.forName("net.coderbot.iris.vertices.BlockSensitiveBufferBuilder");
        apiInstance = api.getMethod("getInstance");
        shaderPackInUse = api.getMethod("isShaderPackInUse");
        shadowPass = api.getMethod("isRenderingShadowPass");
        pipelineManager = iris.getMethod("getPipelineManager");
        activePipeline = manager.getMethod("getPipelineNullable");
        getPhase = pipeline.getMethod("getPhase");
        setPhase = pipeline.getMethod("setPhase", phase);
        translucentPhase = phase.getField("TERRAIN_TRANSLUCENT").get(null);
        blockSettings = settings.getField("INSTANCE").get(null);
        getBlockIds = settings.getMethod("getBlockStateIds");
        beginBlock = blockBuffer.getMethod("beginBlock", short.class, short.class, int.class, int.class, int.class);
        endBlock = blockBuffer.getMethod("endBlock");
        if (!blockBuffer.isAssignableFrom(BufferBuilder.class)) {
            throw new IllegalStateException("Oculus block vertex format is unavailable");
        }
    }

    static OculusGlassRenderSupport create() {
        try {
            return new OculusGlassRenderSupport();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LogManager.getLogger("CleanAndClearGlass").warn("Oculus glass bridge unavailable", e);
            return null;
        }
    }

    boolean isShaderPackInUse() {
        return (Boolean) invoke(shaderPackInUse, invoke(apiInstance, null));
    }

    boolean isShadowPass() {
        return (Boolean) invoke(shadowPass, invoke(apiInstance, null));
    }

    void drawTerrain(Matrix4f view, boolean shadow, Consumer<RenderType> draw) {
        Object pipeline = invoke(activePipeline, invoke(pipelineManager, null));
        if (pipeline == null) return;
        Object previous = invoke(getPhase, pipeline);
        invoke(setPhase, pipeline, translucentPhase);
        RenderSystem.matrixMode(GL_MODELVIEW);
        RenderSystem.pushMatrix();
        try {
            RenderSystem.loadIdentity();
            RenderSystem.multMatrix(view);
            draw.accept(shadow ? GlassLayers.SHADOW : GlassLayers.TRANSLUCENT);
        } finally {
            RenderSystem.popMatrix();
            invoke(setPhase, pipeline, previous);
        }
    }

    @SuppressWarnings("unchecked")
    void beginBlock(BufferBuilder buffer, BlockState state, double x, double y, double z) {
        Object2IntMap<BlockState> ids = (Object2IntMap<BlockState>) invoke(getBlockIds, blockSettings);
        short id = (short) (ids == null ? -1 : ids.getOrDefault(state, -1));
        invoke(beginBlock, buffer, id, (short) -1, (int) Math.round(x), (int) Math.round(y), (int) Math.round(z));
    }

    void endBlock(BufferBuilder buffer) {
        invoke(endBlock, buffer);
    }

    private static Object invoke(Method method, Object receiver, Object... arguments) {
        try {
            return method.invoke(receiver, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Oculus glass bridge: " + method.getName(), e);
        }
    }

    private static final class GlassLayers extends RenderType {
        private static final RenderType TRANSLUCENT = glassLayer("ccg_oculus_glass", true);
        private static final RenderType SHADOW = glassLayer("ccg_oculus_glass_shadow", false);

        private static RenderType glassLayer(String name, boolean blend) {
            // Leave the active shader framebuffer alone; Oculus owns the terrain and shadow targets.
            return create(name, DefaultVertexFormats.BLOCK, GL_QUADS, 2 * 1024 * 1024,
                    false, true, State.builder()
                            .setTextureState(BLOCK_SHEET_MIPPED)
                            .setLightmapState(LIGHTMAP)
                            .setShadeModelState(SMOOTH_SHADE)
                            .setTransparencyState(blend ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
                            .createCompositeState(false));
        }

        private GlassLayers() {
            super("ccg_oculus_glass", DefaultVertexFormats.BLOCK, GL_QUADS,
                    0, false, false, () -> {}, () -> {});
        }
    }
}
