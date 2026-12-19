package lidwinae.clean.and.clear.glass.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.StainedGlassBlock;
import net.minecraft.block.StainedGlassPaneBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Separate camera-sorted pass for C&CG's translucent terrain on the legacy Sodium forks. */
public final class AccurateGlassRenderer {
    private static final Logger LOGGER = LogManager.getLogger("CleanAndClearGlass");
    private static final ConcurrentMap<Long, CachedBlock> BLOCKS = new ConcurrentHashMap<>();
    private static volatile ClientWorld trackedLevel;
    private static volatile boolean supported;
    private static OculusGlassRenderSupport oculus;
    private static ClippingHelper mainFrustum;
    private static ClippingHelper shadowFrustum;
    private static boolean drawReported;
    private static boolean shadowReported;

    // Only created on the render thread, when the custom pass first needs it.
    private static BufferBuilder buffer;
    private static IRenderTypeBuffer.Impl buffers;

    private AccurateGlassRenderer() {}

    static void initialize() {
        ModList mods = ModList.get();
        supported = mods.isLoaded("embeddium")
                ? versionMatches("embeddium", "0.3.18")
                : versionMatches("rubidium", "0.2.13");
        if (supported && mods.isLoaded("oculus")) {
            oculus = versionMatches("oculus", "1.4.8") ? OculusGlassRenderSupport.create() : null;
            // Never suppress the normal chunk geometry when the shader bridge is unavailable.
            supported = oculus != null;
        }
        if (supported) LOGGER.info("Enabled accurate glass transparency for Rubidium/Embeddium");
        else if (mods.isLoaded("embeddium") || mods.isLoaded("rubidium"))
            LOGGER.warn("Unsupported legacy renderer combination; retaining normal glass rendering");
    }

    private static boolean versionMatches(String id, String version) {
        return ModList.get().getModContainerById(id).map(container -> {
            String actual = container.getModInfo().getVersion().toString();
            return actual.equals(version) || actual.startsWith(version + "+");
        }).orElse(false);
    }

    static void updateLevel(ClientWorld level) {
        if (trackedLevel != level) {
            trackedLevel = level;
            clear();
        }
    }

    static void clear() {
        BLOCKS.clear();
        mainFrustum = shadowFrustum = null;
        drawReported = shadowReported = false;
    }

    /** Called before a fork's normal block renderer. True cancels that block's chunk quads. */
    public static boolean capture(IBlockDisplayReader world, BlockState state, BlockPos pos,
                                  IBakedModel model, boolean cull, long seed, IModelData data) {
        if (!supported || !CleanAndClearGlassConfig.enabled() || !(model instanceof ConnectedGlassModel)) return false;
        Block block = state.getBlock();
        if (!(block instanceof StainedGlassBlock) && !(block instanceof StainedGlassPaneBlock)) return false;
        ClientWorld level = Minecraft.getInstance().level;
        if (level == null || level != trackedLevel) return false;

        // The fork normally calls getModelData inside renderModel, after our hook.
        // Resolve the connection state ourselves before reading any baked quads.
        IModelData connections = model.getModelData(world, pos, state, data);
        List<BakedQuad> quads = new ArrayList<>();
        Random random = new Random(seed);
        quads.addAll(model.getQuads(state, null, random, connections));
        for (Direction face : Direction.values()) {
            if (!cull || Block.shouldRenderFace(state, world, pos, face)) {
                random.setSeed(seed);
                quads.addAll(model.getQuads(state, face, random, connections));
            }
        }
        // A resource reload can race an old chunk task. Keep the normal path in that case.
        if (level != trackedLevel || Minecraft.getInstance().getBlockRenderer().getBlockModel(state) != model) return false;
        BLOCKS.put(pos.asLong(), new CachedBlock(level, pos.immutable(), state, model, quads));
        return true;
    }

    public static void setFrustum(ClippingHelper frustum) {
        if (!supported) return;
        updateLevel(Minecraft.getInstance().level);
        if (oculus != null && oculus.isShadowPass()) shadowFrustum = frustum;
        else mainFrustum = frustum;
    }

    /** The fork calls this terrain layer in both the main scene and Oculus's translucent shadow pass. */
    public static void draw(RenderType layer, MatrixStack view, double x, double y, double z) {
        if (layer != RenderType.translucent() || !supported || !CleanAndClearGlassConfig.enabled()) return;
        ClientWorld level = Minecraft.getInstance().level;
        if (level == null || level != trackedLevel || BLOCKS.isEmpty()) return;
        boolean shaders = oculus != null && oculus.isShaderPackInUse();
        boolean shadow = shaders && oculus.isShadowPass();
        if (shaders) {
            oculus.drawTerrain(view.last().pose(), shadow,
                    renderLayer -> submit(level, new MatrixStack(), x, y, z,
                            shadow ? shadowFrustum : mainFrustum, renderLayer, true, shadow));
        } else {
            submit(level, view, x, y, z, mainFrustum, layer, false, false);
        }
    }

    private static void submit(ClientWorld level, MatrixStack pose, double x, double y, double z,
                               ClippingHelper frustum, RenderType layer, boolean shaders, boolean shadow) {
        if (buffer == null) {
            buffer = new BufferBuilder(2 * 1024 * 1024);
            buffers = IRenderTypeBuffer.immediate(buffer);
        }
        IVertexBuilder consumer = null;
        int submitted = 0;
        int maxDistance = (Minecraft.getInstance().options.renderDistance + 1) * 16;
        for (CachedBlock cached : BLOCKS.values()) {
            BlockPos pos = cached.pos;
            if (cached.level != level || !level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
                BLOCKS.remove(pos.asLong(), cached);
                continue;
            }
            BlockState current = level.getBlockState(pos);
            // Keep the previous arm geometry until chunk rebuilding updates a pane's connections.
            if (current.getBlock() != cached.state.getBlock()
                    || Minecraft.getInstance().getBlockRenderer().getBlockModel(current) != cached.model) {
                // A pane state may change but all states of this block share the same connected model.
                BLOCKS.remove(pos.asLong(), cached);
                continue;
            }
            if (Math.abs(pos.getX() - x) > maxDistance || Math.abs(pos.getZ() - z) > maxDistance
                    || (frustum != null && !frustum.isVisible(new AxisAlignedBB(pos))) || cached.quads.isEmpty()) continue;
            if (consumer == null) consumer = buffers.getBuffer(layer);
            double dx = pos.getX() - x, dy = pos.getY() - y, dz = pos.getZ() - z;
            pose.pushPose();
            pose.translate(dx, dy, dz);
            if (shaders) oculus.beginBlock(buffer, current, dx, dy, dz);
            try {
                for (BakedQuad quad : cached.quads) {
                    int light = WorldRenderer.getLightColor(level, pos.relative(quad.getDirection()));
                    consumer.putBulkData(pose.last(), quad, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
                    ++submitted;
                }
            } finally {
                if (shaders) oculus.endBlock(buffer);
                pose.popPose();
            }
        }
        // RenderType's sort-on-upload sorts the camera-relative quads back to front.
        if (consumer != null) buffers.endBatch(layer);
        if (submitted > 0 && shadow && !shadowReported) {
            shadowReported = true;
            LOGGER.info("Submitted {} connected glass quads to Oculus translucent shadows", submitted);
        } else if (submitted > 0 && !shadow && !drawReported) {
            drawReported = true;
            LOGGER.info("Submitted {} camera-sorted connected glass quads", submitted);
        }
    }

    private static final class CachedBlock {
        final ClientWorld level;
        final BlockPos pos;
        final BlockState state;
        final IBakedModel model;
        final List<BakedQuad> quads;

        CachedBlock(ClientWorld level, BlockPos pos, BlockState state, IBakedModel model, List<BakedQuad> quads) {
            this.level = level;
            this.pos = pos;
            this.state = state;
            this.model = model;
            this.quads = quads;
        }
    }
}
