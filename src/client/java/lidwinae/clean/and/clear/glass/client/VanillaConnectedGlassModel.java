package lidwinae.clean.and.clear.glass.client;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

public class VanillaConnectedGlassModel extends WrapperBlockStateModel {
    private static final float T = 1.0F / 16.0F;
    private static final float LAYERED_CENTER_DEPTH = 1.0F / 1024.0F;
    private static final float CENTER_UV_MIN = 2.0F / 16.0F;
    private static final float CENTER_UV_MAX = 14.0F / 16.0F;

    private final TextureAtlasSprite edgeMaterial;
    private final TextureAtlasSprite centerMaterial;
    private final boolean useFullCenterTexture;

    public VanillaConnectedGlassModel(BlockStateModel wrapped, TextureAtlasSprite material) {
        this(wrapped, material, material, false);
    }

    public VanillaConnectedGlassModel(
            BlockStateModel wrapped,
            TextureAtlasSprite edgeMaterial,
            TextureAtlasSprite centerMaterial,
            boolean useFullCenterTexture
    ) {
        super(wrapped);
        this.edgeMaterial = edgeMaterial;
        this.centerMaterial = centerMaterial;
        this.useFullCenterTexture = useFullCenterTexture;
    }

    @Override
    public void emitQuads(
            QuadEmitter emitter,
            BlockAndTintGetter level,
            BlockPos pos,
            BlockState state,
            RandomSource random,
            Predicate<Direction> cullTest
    ) {
        if (level == EmptyBlockAndTintGetter.INSTANCE) {
            emitInventoryCube(emitter, edgeMaterial);
            return;
        }

        boolean up = connectsToGlass(level, pos.above(), state);
        boolean down = connectsToGlass(level, pos.below(), state);
        boolean north = connectsToGlass(level, pos.north(), state);
        boolean east = connectsToGlass(level, pos.east(), state);
        boolean south = connectsToGlass(level, pos.south(), state);
        boolean west = connectsToGlass(level, pos.west(), state);

        // Tinted glass must meet adjacent faces and borders without a recessed surface.
        float centerDepth = useFullCenterTexture && !state.is(Blocks.TINTED_GLASS) ? LAYERED_CENTER_DEPTH : 0;

        // Render the clear center only on faces that are exposed to non-matching blocks.
        if (!north) emitCenter(emitter, centerMaterial, Direction.NORTH, east, down, west, up, useFullCenterTexture, centerDepth);
        if (!east) emitCenter(emitter, centerMaterial, Direction.EAST, south, down, north, up, useFullCenterTexture, centerDepth);
        if (!south) emitCenter(emitter, centerMaterial, Direction.SOUTH, west, down, east, up, useFullCenterTexture, centerDepth);
        if (!west) emitCenter(emitter, centerMaterial, Direction.WEST, north, down, south, up, useFullCenterTexture, centerDepth);
        if (!up) emitCenter(emitter, centerMaterial, Direction.UP, west, south, east, north, useFullCenterTexture, centerDepth);
        if (!down) emitCenter(emitter, centerMaterial, Direction.DOWN, west, north, east, south, useFullCenterTexture, centerDepth);

        if (!north) emitFaceBorders(emitter, edgeMaterial, Direction.NORTH, east, down, west, up);
        if (!east) emitFaceBorders(emitter, edgeMaterial, Direction.EAST, south, down, north, up);
        if (!south) emitFaceBorders(emitter, edgeMaterial, Direction.SOUTH, west, down, east, up);
        if (!west) emitFaceBorders(emitter, edgeMaterial, Direction.WEST, north, down, south, up);
        if (!up) emitFaceBorders(emitter, edgeMaterial, Direction.UP, west, south, east, north);
        if (!down) emitFaceBorders(emitter, edgeMaterial, Direction.DOWN, west, north, east, south);
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        if (level == EmptyBlockAndTintGetter.INSTANCE) {
            return VanillaConnectedGlassModel.class;
        }

        return new ConnectionKey(
                connectsToGlass(level, pos.above(), state),
                connectsToGlass(level, pos.below(), state),
                connectsToGlass(level, pos.north(), state),
                connectsToGlass(level, pos.east(), state),
                connectsToGlass(level, pos.south(), state),
                connectsToGlass(level, pos.west(), state)
        );
    }

    private static boolean connectsToGlass(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return level.getBlockState(pos).getBlock() == state.getBlock();
    }

    private static void emitInventoryCube(QuadEmitter emitter, TextureAtlasSprite material) {
        emitStrip(emitter, material, Direction.NORTH, 0, 0, 1, 1, 0);
        emitStrip(emitter, material, Direction.EAST, 0, 0, 1, 1, 0);
        emitStrip(emitter, material, Direction.SOUTH, 0, 0, 1, 1, 0);
        emitStrip(emitter, material, Direction.WEST, 0, 0, 1, 1, 0);
        emitStrip(emitter, material, Direction.UP, 0, 0, 1, 1, 0);
        emitStrip(emitter, material, Direction.DOWN, 0, 0, 1, 1, 0);
    }

    private static void emitFaceBorders(
            QuadEmitter emitter,
            TextureAtlasSprite material,
            Direction face,
            boolean connectLeft,
            boolean connectBottom,
            boolean connectRight,
            boolean connectTop
    ) {
        boolean drawBottom = !connectBottom;
        boolean drawTop = !connectTop;

        // Horizontal strips memiliki area sudut.
        if (drawBottom) {
            emitStrip(emitter, material, face, 0, 0, 1, T, 0);
        }

        if (drawTop) {
            emitStrip(emitter, material, face, 0, 1 - T, 1, 1, 0);
        }

        // Jika horizontal strip ada, side strip berhenti tepat di batasnya.
        // Jika horizontal strip tidak ada, side strip memanjang sampai ujung face.
        float sideBottom = drawBottom ? T : 0;
        float sideTop = drawTop ? 1 - T : 1;

        if (!connectLeft) {
            emitStrip(emitter, material, face, 0, sideBottom, T, sideTop, 0);
        }

        if (!connectRight) {
            emitStrip(emitter, material, face, 1 - T, sideBottom, 1, sideTop, 0);
        }
    }

    private static void emitStrip(
            QuadEmitter emitter,
            TextureAtlasSprite material,
            Direction face,
            float left,
            float bottom,
            float right,
            float top,
            float depth
    ) {
        emitter.square(face, left, bottom, right, top, depth)
                .spriteBake(material, MutableQuadView.BAKE_LOCK_UV)
                .diffuseShade(false)
                .emit();
    }

    private static void emitCenter(
            QuadEmitter emitter,
            TextureAtlasSprite material,
            Direction face,
            boolean connectLeft,
            boolean connectBottom,
            boolean connectRight,
            boolean connectTop,
            boolean fullTexture,
            float depth
    ) {
        // A recessed surface spans the full face; a coplanar surface stops at the border.
        boolean layered = depth > 0;
        float left = layered || connectLeft ? 0 : T;
        float bottom = layered || connectBottom ? 0 : T;
        float right = layered || connectRight ? 1 : 1 - T;
        float top = layered || connectTop ? 1 : 1 - T;

        // Crop full-face textures without stretching the marks. Texture V runs downwards.
        float uvLeft = fullTexture ? left : CENTER_UV_MIN;
        float uvBottom = fullTexture ? 1 - top : CENTER_UV_MIN;
        float uvRight = fullTexture ? right : CENTER_UV_MAX;
        float uvTop = fullTexture ? 1 - bottom : CENTER_UV_MAX;

        emitter.square(face, left, bottom, right, top, depth)
                .uv(0, uvLeft, uvBottom)
                .uv(1, uvLeft, uvTop)
                .uv(2, uvRight, uvTop)
                .uv(3, uvRight, uvBottom)
                .spriteBake(material, MutableQuadView.BAKE_NORMALIZED)
                .diffuseShade(false)
                .emit();
    }

    private record ConnectionKey(boolean up, boolean down, boolean north, boolean east, boolean south, boolean west) {
    }
}
