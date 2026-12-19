package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.state.IBlockState;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class VanillaConnectedGlassModel {
    private static final float T = 1.0F / 16.0F;
    private static final float LAYERED_CENTER_DEPTH =
            1.0F / 1024.0F;
    private static final float CENTER_UV_MIN = 2.0F / 16.0F;
    private static final float CENTER_UV_MAX = 14.0F / 16.0F;

    private final TextureAtlasSprite edgeMaterial;
    private final TextureAtlasSprite centerMaterial;
    private final boolean useFullCenterTexture;
    private final float centerDepth;
    private final ConcurrentMap<ConnectionKey, LegacyQuadEmitter.QuadSet>
            quadCache = new ConcurrentHashMap<>();

    VanillaConnectedGlassModel(TextureAtlasSprite edgeMaterial, TextureAtlasSprite centerMaterial, boolean subtle) {
        this.edgeMaterial = edgeMaterial;
        this.centerMaterial = centerMaterial;
        this.useFullCenterTexture = subtle;
        this.centerDepth = subtle ? LAYERED_CENTER_DEPTH : 0;
    }

    LegacyQuadEmitter.QuadSet getQuads(IBlockAccess level, BlockPos pos, IBlockState state) {
        return quadCache.computeIfAbsent(connectionKey(level, pos, state), this::buildQuads);
    }

    LegacyQuadEmitter.QuadSet fallbackQuads() {
        return quadCache.computeIfAbsent(new ConnectionKey(false, false, false, false, false, false), this::buildQuads);
    }

    private LegacyQuadEmitter.QuadSet buildQuads(
            ConnectionKey key
    ) {
        LegacyQuadEmitter emitter = new LegacyQuadEmitter();

        boolean up = key.up();
        boolean down = key.down();
        boolean north = key.north();
        boolean east = key.east();
        boolean south = key.south();
        boolean west = key.west();

        if (!north) {
            emitCenter(
                    emitter,
                    centerMaterial,
                    EnumFacing.NORTH,
                    east,
                    down,
                    west,
                    up,
                    useFullCenterTexture
            );
        }

        if (!east) {
            emitCenter(
                    emitter,
                    centerMaterial,
                    EnumFacing.EAST,
                    south,
                    down,
                    north,
                    up,
                    useFullCenterTexture
            );
        }

        if (!south) {
            emitCenter(
                    emitter,
                    centerMaterial,
                    EnumFacing.SOUTH,
                    west,
                    down,
                    east,
                    up,
                    useFullCenterTexture
            );
        }

        if (!west) {
            emitCenter(
                    emitter,
                    centerMaterial,
                    EnumFacing.WEST,
                    north,
                    down,
                    south,
                    up,
                    useFullCenterTexture
            );
        }

        if (!up) {
            emitCenter(
                    emitter,
                    centerMaterial,
                    EnumFacing.UP,
                    west,
                    south,
                    east,
                    north,
                    useFullCenterTexture
            );
        }

        if (!down) {
            emitCenter(
                    emitter,
                    centerMaterial,
                    EnumFacing.DOWN,
                    west,
                    north,
                    east,
                    south,
                    useFullCenterTexture
            );
        }

        if (!north) {
            emitBorders(
                    emitter,
                    edgeMaterial,
                    EnumFacing.NORTH,
                    east,
                    down,
                    west,
                    up
            );
        }

        if (!east) {
            emitBorders(
                    emitter,
                    edgeMaterial,
                    EnumFacing.EAST,
                    south,
                    down,
                    north,
                    up
            );
        }

        if (!south) {
            emitBorders(
                    emitter,
                    edgeMaterial,
                    EnumFacing.SOUTH,
                    west,
                    down,
                    east,
                    up
            );
        }

        if (!west) {
            emitBorders(
                    emitter,
                    edgeMaterial,
                    EnumFacing.WEST,
                    north,
                    down,
                    south,
                    up
            );
        }

        if (!up) {
            emitBorders(
                    emitter,
                    edgeMaterial,
                    EnumFacing.UP,
                    west,
                    south,
                    east,
                    north
            );
        }

        if (!down) {
            emitBorders(
                    emitter,
                    edgeMaterial,
                    EnumFacing.DOWN,
                    west,
                    north,
                    east,
                    south
            );
        }

        return emitter.build();
    }

    private ConnectionKey connectionKey(
            IBlockAccess level,
            BlockPos pos,
            IBlockState state
    ) {
        return new ConnectionKey(
                connects(level, pos.up(), state),
                connects(level, pos.down(), state),
                connects(level, pos.north(), state),
                connects(level, pos.east(), state),
                connects(level, pos.south(), state),
                connects(level, pos.west(), state)
        );
    }

    private static boolean connects(
            IBlockAccess level,
            BlockPos position,
            IBlockState state
    ) {
        return GlassModels.sameGlass(state, level.getBlockState(position));
    }

    private static void emitBorders(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            boolean connectLeft,
            boolean connectBottom,
            boolean connectRight,
            boolean connectTop
    ) {
        boolean drawBottom = !connectBottom;
        boolean drawTop = !connectTop;

        if (drawBottom) {
            emitStrip(
                    emitter,
                    material,
                    face,
                    0,
                    0,
                    1,
                    T,
                    0
            );
        }

        if (drawTop) {
            emitStrip(
                    emitter,
                    material,
                    face,
                    0,
                    1 - T,
                    1,
                    1,
                    0
            );
        }

        float sideBottom = drawBottom ? T : 0;
        float sideTop = drawTop ? 1 - T : 1;

        if (!connectLeft) {
            emitStrip(
                    emitter,
                    material,
                    face,
                    0,
                    sideBottom,
                    T,
                    sideTop,
                    0
            );
        }

        if (!connectRight) {
            emitStrip(
                    emitter,
                    material,
                    face,
                    1 - T,
                    sideBottom,
                    1,
                    sideTop,
                    0
            );
        }
    }

    private static void emitStrip(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float left,
            float bottom,
            float right,
            float top,
            float depth
    ) {
        emitter.square(
                        face,
                        left,
                        bottom,
                        right,
                        top,
                        depth
                )
                .spriteBake(
                        material,
                        LegacyQuadEmitter.BAKE_LOCK_UV
                )
                .diffuseShade(false)
                .emit();
    }

    private void emitCenter(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            boolean connectLeft,
            boolean connectBottom,
            boolean connectRight,
            boolean connectTop,
            boolean fullTexture
    ) {
        // Subtle glass uses a separate layer for its two-pixel marks.
        boolean layered = centerDepth > 0;
        float left = layered || connectLeft ? 0 : T;
        float bottom = layered || connectBottom ? 0 : T;
        float right = layered || connectRight ? 1 : 1 - T;
        float top = layered || connectTop ? 1 : 1 - T;

        // Crop full-face textures without stretching the marks. Texture V runs downwards.
        float uvLeft =
                fullTexture ? left : CENTER_UV_MIN;
        float uvBottom =
                fullTexture ? 1 - top : CENTER_UV_MIN;
        float uvRight =
                fullTexture ? right : CENTER_UV_MAX;
        float uvTop =
                fullTexture ? 1 - bottom : CENTER_UV_MAX;

        emitter.square(
                        face,
                        left,
                        bottom,
                        right,
                        top,
                        centerDepth
                )
                .uv(0, uvLeft, uvBottom)
                .uv(1, uvLeft, uvTop)
                .uv(2, uvRight, uvTop)
                .uv(3, uvRight, uvBottom)
                .spriteBake(
                        material,
                        LegacyQuadEmitter.BAKE_NORMALIZED
                )
                .diffuseShade(false)
                .emit();
    }

    private static final class ConnectionKey {
        private final int bits;
        ConnectionKey(boolean up, boolean down, boolean north, boolean east, boolean south, boolean west) {
            bits = (up ? 1 : 0) | (down ? 2 : 0) | (north ? 4 : 0)
                    | (east ? 8 : 0) | (south ? 16 : 0) | (west ? 32 : 0);
        }
        boolean up() { return (bits & 1) != 0; }
        boolean down() { return (bits & 2) != 0; }
        boolean north() { return (bits & 4) != 0; }
        boolean east() { return (bits & 8) != 0; }
        boolean south() { return (bits & 16) != 0; }
        boolean west() { return (bits & 32) != 0; }
        @Override public int hashCode() { return bits; }
        @Override public boolean equals(Object other) {
            return other instanceof ConnectionKey && ((ConnectionKey) other).bits == bits;
        }
    }
}
