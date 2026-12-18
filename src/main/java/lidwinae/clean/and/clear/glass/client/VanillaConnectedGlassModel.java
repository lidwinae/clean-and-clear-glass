package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import java.util.Random;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.block.BlockState;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.data.ModelDataMap;
import net.minecraftforge.client.model.data.ModelProperty;
import javax.annotation.Nullable;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class VanillaConnectedGlassModel
        extends ConnectedGlassModel {
    private static final ModelProperty<ConnectionKey> CONNECTIONS =
            new ModelProperty<>();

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

    public VanillaConnectedGlassModel(
            TextureAtlasSprite material
    ) {
        this(material, material, false, false);
    }

    public VanillaConnectedGlassModel(
            TextureAtlasSprite edgeMaterial,
            TextureAtlasSprite centerMaterial,
            boolean useFullCenterTexture,
            boolean layeredCenter
    ) {
        super(edgeMaterial, true);
        this.edgeMaterial = edgeMaterial;
        this.centerMaterial = centerMaterial;
        this.useFullCenterTexture = useFullCenterTexture;
        this.centerDepth = layeredCenter ? LAYERED_CENTER_DEPTH : 0;
    }

    @Override
    public IModelData getModelData(
            IBlockDisplayReader level,
            BlockPos pos,
            BlockState state,
            IModelData modelData
    ) {
        return new ModelDataMap.Builder().withInitial(CONNECTIONS, connectionKey(level, pos, state)).build();
    }

    @Override
    public List<BakedQuad> getQuads(
            @Nullable BlockState state,
            @Nullable Direction side,
            Random random,
            IModelData modelData
    ) {
        ConnectionKey key = modelData.getData(CONNECTIONS);

        if (key == null) {
            key = disconnectedKey();
        }

        return quadCache
                .computeIfAbsent(key, this::buildQuads)
                .forSide(side);
    }

    @Override
    @Deprecated
    public List<BakedQuad> getQuads(
            @Nullable BlockState state,
            @Nullable Direction side,
            Random random
    ) {
        return quadCache
                .computeIfAbsent(
                        disconnectedKey(),
                        this::buildQuads
                )
                .forSide(side);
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
                    Direction.NORTH,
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
                    Direction.EAST,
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
                    Direction.SOUTH,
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
                    Direction.WEST,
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
                    Direction.UP,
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
                    Direction.DOWN,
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
                    Direction.NORTH,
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
                    Direction.EAST,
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
                    Direction.SOUTH,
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
                    Direction.WEST,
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
                    Direction.UP,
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
                    Direction.DOWN,
                    west,
                    north,
                    east,
                    south
            );
        }

        return emitter.build();
    }

    private ConnectionKey connectionKey(
            IBlockDisplayReader level,
            BlockPos pos,
            BlockState state
    ) {
        return new ConnectionKey(
                connects(level, pos.above(), state),
                connects(level, pos.below(), state),
                connects(level, pos.north(), state),
                connects(level, pos.east(), state),
                connects(level, pos.south(), state),
                connects(level, pos.west(), state)
        );
    }

    private ConnectionKey disconnectedKey() {
        return new ConnectionKey(
                false,
                false,
                false,
                false,
                false,
                false
        );
    }

    private static boolean connects(
            IBlockDisplayReader level,
            BlockPos position,
            BlockState state
    ) {
        return level.getBlockState(position).getBlock()
                == state.getBlock();
    }

    private static void emitBorders(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            Direction face,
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
            Direction face,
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
            Direction face,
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
            bits = (up ? 1 << 0 : 0)
                    | (down ? 1 << 1 : 0)
                    | (north ? 1 << 2 : 0)
                    | (east ? 1 << 3 : 0)
                    | (south ? 1 << 4 : 0)
                    | (west ? 1 << 5 : 0);
        }

        boolean up() { return (bits & (1 << 0)) != 0; }
        boolean down() { return (bits & (1 << 1)) != 0; }
        boolean north() { return (bits & (1 << 2)) != 0; }
        boolean east() { return (bits & (1 << 3)) != 0; }
        boolean south() { return (bits & (1 << 4)) != 0; }
        boolean west() { return (bits & (1 << 5)) != 0; }

        @Override public int hashCode() { return bits; }
        @Override public boolean equals(Object other) {
            return other instanceof ConnectionKey && ((ConnectionKey) other).bits == bits;
        }
    }
}
