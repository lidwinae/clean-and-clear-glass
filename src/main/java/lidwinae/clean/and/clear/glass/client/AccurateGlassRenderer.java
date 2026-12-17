package lidwinae.clean.and.clear.glass.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import lidwinae.clean.and.clear.glass.client.mixin.sodium.SodiumMixinPlugin;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AccurateGlassRenderer {
    private static final Logger LOGGER = LogManager.getLogger("Clean and Clear Glass");
    private static final ConcurrentMap<Long, CachedBlock> BLOCKS = new ConcurrentHashMap<Long, CachedBlock>();
    private static final AtomicBoolean REGISTERED = new AtomicBoolean();
    private static final AtomicBoolean CAPTURE_REPORTED = new AtomicBoolean();
    private static final AtomicBoolean DRAW_REPORTED = new AtomicBoolean();
    private static final AtomicBoolean SHADOW_REPORTED = new AtomicBoolean();
    private static final BufferBuilder BUFFER = new BufferBuilder(2 * 1024 * 1024);
    private static final MultiBufferSource.BufferSource BUFFER_SOURCE = MultiBufferSource.immediate(BUFFER);
    private static final boolean SUPPORTS_IRIS = SodiumMixinPlugin.supportsIris();

    private static volatile ClientLevel trackedLevel;

    private AccurateGlassRenderer() {
    }

    public static void register() {
        if (!SodiumModelSupport.isSupportedSodiumLoaded() || !REGISTERED.compareAndSet(false, true)) {
            return;
        }

        ClientTickEvents.START_CLIENT_TICK.register(client -> updateLevel(client.level));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(AccurateGlassRenderer::render);
        LOGGER.info("Enabled accurate glass transparency sorting for Sodium 0.2.0 build 4");
    }

    public static void capture(
            SodiumCompatibleGlassModel model,
            BlockAndTintGetter world,
            BlockState state,
            BlockPos pos,
            long seed
    ) {
        ClientLevel clientLevel = Minecraft.getInstance().level;

        if (clientLevel == null) {
            return;
        }

        updateLevel(clientLevel);
        List<BakedQuad> quads = SodiumQuadAdapter.getAllQuads(model, world, state, pos, seed);
        BLOCKS.put(pos.asLong(), new CachedBlock(clientLevel, pos.immutable(), state, quads));

        if (!quads.isEmpty() && CAPTURE_REPORTED.compareAndSet(false, true)) {
            LOGGER.info("Captured accurate glass geometry for the active world");
        }
    }

    public static void clear() {
        BLOCKS.clear();
    }

    private static synchronized void updateLevel(ClientLevel level) {
        if (trackedLevel != level) {
            clear();
            trackedLevel = level;
            CAPTURE_REPORTED.set(false);
            DRAW_REPORTED.set(false);
            SHADOW_REPORTED.set(false);
        }
    }

    private static void render(WorldRenderContext context) {
        ClientLevel level = context.world();

        if (!hasGlassToDraw(level)) {
            return;
        }

        Vec3 camera = context.camera().getPosition();
        Frustum frustum = context.frustum();
        PoseStack view = context.matrixStack();
        int quads;
        if (SUPPORTS_IRIS && IrisGlassRenderSupport.isShaderPackInUse()) {
            if (IrisGlassRenderSupport.isRenderingShadowPass()) {
                return;
            }
            quads = renderWithIris(level, camera, view.last().pose(), frustum, false);
        } else {
            quads = submitGlass(level, camera, view, frustum, RenderType.translucent(), false);
        }

        if (quads > 0 && DRAW_REPORTED.compareAndSet(false, true)) {
            LOGGER.info("Submitted {} camera-sorted connected glass quads", quads);
        }
    }

    public static void renderShadows(ClientLevel level, Vec3 camera, Matrix4f view, Frustum frustum) {
        if (!hasGlassToDraw(level)) {
            return;
        }

        int quads = renderWithIris(level, camera, view, frustum, true);
        if (quads > 0 && SHADOW_REPORTED.compareAndSet(false, true)) {
            LOGGER.info("Submitted {} connected glass quads to the Iris translucent shadow pass", quads);
        }
    }

    private static boolean hasGlassToDraw(ClientLevel level) {
        return level != null && level == trackedLevel && !BLOCKS.isEmpty()
                && CleanAndClearGlassConfig.get().enabled();
    }

    private static int renderWithIris(ClientLevel level, Vec3 camera, Matrix4f view, Frustum frustum, boolean shadow) {
        // Keep the vertices camera-relative. Iris applies the view via OpenGL's model-view matrix.
        PoseStack localPose = new PoseStack();
        return IrisGlassRenderSupport.drawTerrain(view, shadow,
                layer -> submitGlass(level, camera, localPose, frustum, layer, true));
    }

    private static int submitGlass(
            ClientLevel level, Vec3 camera, PoseStack poseStack, Frustum frustum, RenderType layer, boolean irisFormat
    ) {
        VertexConsumer consumer = BUFFER_SOURCE.getBuffer(layer);
        int submittedQuads = 0;

        for (CachedBlock cached : BLOCKS.values()) {
            if (cached.level != level || !level.hasChunkAt(cached.pos)) {
                BLOCKS.remove(cached.pos.asLong(), cached);
                continue;
            }

            BlockState currentState = level.getBlockState(cached.pos);

            // Keep the previous pane geometry visible while Sodium asynchronously
            // rebuilds the same block with new connection properties. capture()
            // replaces this entry as soon as the rebuilt geometry is ready.
            if (currentState.getBlock() != cached.state.getBlock()) {
                BLOCKS.remove(cached.pos.asLong(), cached);
                continue;
            }

            if (frustum != null && !frustum.isVisible(new AABB(cached.pos))) {
                continue;
            }

            double x = cached.pos.getX() - camera.x;
            double y = cached.pos.getY() - camera.y;
            double z = cached.pos.getZ() - camera.z;
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            if (irisFormat) {
                IrisGlassRenderSupport.beginBlock(BUFFER, currentState, x, y, z);
            }

            try {
                for (BakedQuad quad : cached.quads) {
                    int light = LevelRenderer.getLightColor(level, cached.pos.relative(quad.getDirection()));
                    consumer.putBulkData(poseStack.last(), quad, 1.0F, 1.0F, 1.0F, light, OverlayTexture.NO_OVERLAY);
                    submittedQuads++;
                }
            } finally {
                if (irisFormat) {
                    IrisGlassRenderSupport.endBlock(BUFFER);
                }
                poseStack.popPose();
            }
        }

        BUFFER_SOURCE.endBatch(layer);
        return submittedQuads;
    }

    private static final class CachedBlock {
        private final ClientLevel level;
        private final BlockPos pos;
        private final BlockState state;
        private final List<BakedQuad> quads;

        private CachedBlock(ClientLevel level, BlockPos pos, BlockState state, List<BakedQuad> quads) {
            this.level = level;
            this.pos = pos;
            this.state = state;
            this.quads = quads;
        }
    }
}
