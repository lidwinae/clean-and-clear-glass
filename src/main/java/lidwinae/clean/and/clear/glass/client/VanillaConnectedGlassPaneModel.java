package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class VanillaConnectedGlassPaneModel {
    // Vanilla pane thickness is two pixels wide, centered at 8/16.
    private static final float PANE_MIN = 7.0F / 16.0F;
    private static final float PANE_MAX = 9.0F / 16.0F;
    private static final float EPSILON = 0.0001F;

    // Pull endpoint caps slightly inward so they remain visible against adjacent blocks.
    private static final float CAP_INSET = 1.0F / 1024.0F;
    private static final float CENTER_LAYER_OFFSET = 1.0F / 2048.0F;

    // One texture pixel from each side of the 16x16 glass texture.
    private static final float EDGE_STRIP = 1.0F / 16.0F;
    private static final float EDGE_START = 0.0F;
    private static final float EDGE_END = EDGE_STRIP;
    private static final float OPPOSITE_EDGE_START = 1.0F - EDGE_STRIP;
    private static final float OPPOSITE_EDGE_END = 1.0F;

    // Vertically connected pane bodies meet on the same interior texel center.
    private static final float VERTICAL_SEAM_V = 8.5F / 16.0F;

    private final TextureAtlasSprite edgeMaterial;
    private final TextureAtlasSprite centerMaterial;
    private final ConcurrentMap<PaneConnectionKey, LegacyQuadEmitter.QuadSet>
            quadCache = new ConcurrentHashMap<>();

    VanillaConnectedGlassPaneModel(TextureAtlasSprite edgeMaterial, TextureAtlasSprite centerMaterial) {
        this.edgeMaterial = edgeMaterial;
        this.centerMaterial = centerMaterial;
    }

    LegacyQuadEmitter.QuadSet getQuads(IBlockAccess level, BlockPos pos, IBlockState state) {
        return quadCache.computeIfAbsent(connectionKey(level, pos, state), this::buildQuads);
    }

    LegacyQuadEmitter.QuadSet fallbackQuads(IBlockState state) {
        PaneConnectionKey key = new PaneConnectionKey(
                state.getValue(BlockPane.NORTH), state.getValue(BlockPane.EAST),
                state.getValue(BlockPane.SOUTH), state.getValue(BlockPane.WEST),
                false, false, false, false, false, false, false, false, false, false,
                false, false, false, false);
        return quadCache.computeIfAbsent(key, this::buildQuads);
    }

    private LegacyQuadEmitter.QuadSet buildQuads(
            PaneConnectionKey key
    ) {
        LegacyQuadEmitter emitter = new LegacyQuadEmitter();

        boolean north = key.north();
        boolean east = key.east();
        boolean south = key.south();
        boolean west = key.west();

        boolean sameNorth = key.sameNorth();
        boolean sameEast = key.sameEast();
        boolean sameSouth = key.sameSouth();
        boolean sameWest = key.sameWest();

        boolean centerUp = key.centerUp();
        boolean centerDown = key.centerDown();

        boolean northUp = key.northUp();
        boolean northDown = key.northDown();

        boolean eastUp = key.eastUp();
        boolean eastDown = key.eastDown();

        boolean southUp = key.southUp();
        boolean southDown = key.southDown();

        boolean westUp = key.westUp();
        boolean westDown = key.westDown();

        int connectedSides = (north ? 1 : 0)
                + (east ? 1 : 0)
                + (south ? 1 : 0)
                + (west ? 1 : 0);

        boolean crossIntersection = connectedSides == 4;
        boolean tIntersection = connectedSides == 3;

        // Cross intersections fill all center faces.
        // T intersections add one extra center face opposite the missing side.
        boolean showCenterNorth = crossIntersection || !north || (tIntersection && !south);
        boolean showCenterEast = crossIntersection || !east || (tIntersection && !west);
        boolean showCenterSouth = crossIntersection || !south || (tIntersection && !north);
        boolean showCenterWest = crossIntersection || !west || (tIntersection && !east);

        if (centerMaterial != null) {
            emitCenterOverlayBox(
                    emitter,
                    centerMaterial,
                    PANE_MIN,
                    PANE_MIN,
                    PANE_MAX,
                    PANE_MAX,
                    showCenterNorth,
                    showCenterEast,
                    showCenterSouth,
                    showCenterWest
            );

            if (north) {
                emitCenterOverlayBox(
                        emitter,
                        centerMaterial,
                        PANE_MIN,
                        0,
                        PANE_MAX,
                        PANE_MIN,
                        false,
                        true,
                        false,
                        true
                );
            }

            if (east) {
                emitCenterOverlayBox(
                        emitter,
                        centerMaterial,
                        PANE_MAX,
                        PANE_MIN,
                        1,
                        PANE_MAX,
                        true,
                        false,
                        true,
                        false
                );
            }

            if (south) {
                emitCenterOverlayBox(
                        emitter,
                        centerMaterial,
                        PANE_MIN,
                        PANE_MAX,
                        PANE_MAX,
                        1,
                        false,
                        true,
                        false,
                        true
                );
            }

            if (west) {
                emitCenterOverlayBox(
                        emitter,
                        centerMaterial,
                        0,
                        PANE_MIN,
                        PANE_MIN,
                        PANE_MAX,
                        true,
                        false,
                        true,
                        false
                );
            }
        }

        emitBox(emitter, edgeMaterial, PANE_MIN, 0, PANE_MIN, PANE_MAX, 1, PANE_MAX,
                showCenterNorth,
                showCenterEast,
                showCenterSouth,
                showCenterWest,
                sameNorth, sameEast, sameSouth, sameWest,
                centerUp, centerDown);

        if (north) {
            emitBox(emitter, edgeMaterial, PANE_MIN, 0, 0, PANE_MAX, 1, PANE_MIN,
                    !sameNorth, true, false, true,
                    sameNorth, sameEast, sameSouth, sameWest,
                    northUp, northDown);
        }

        if (east) {
            emitBox(emitter, edgeMaterial, PANE_MAX, 0, PANE_MIN, 1, 1, PANE_MAX,
                    true, !sameEast, true, false,
                    sameNorth, sameEast, sameSouth, sameWest,
                    eastUp, eastDown);
        }

        if (south) {
            emitBox(emitter, edgeMaterial, PANE_MIN, 0, PANE_MAX, PANE_MAX, 1, 1,
                    false, true, !sameSouth, true,
                    sameNorth, sameEast, sameSouth, sameWest,
                    southUp, southDown);
        }

        if (west) {
            emitBox(emitter, edgeMaterial, 0, 0, PANE_MIN, PANE_MIN, 1, PANE_MAX,
                    true, false, true, !sameWest,
                    sameNorth, sameEast, sameSouth, sameWest,
                    westUp, westDown);
        }

        return emitter.build();
    }

    private static void emitCenterOverlayBox(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            float minX,
            float minZ,
            float maxX,
            float maxZ,
            boolean showNorth,
            boolean showEast,
            boolean showSouth,
            boolean showWest
    ) {
        if (showNorth) emitCenterOverlayFace(emitter, material, EnumFacing.NORTH, minX, minZ, maxX, maxZ);
        if (showEast) emitCenterOverlayFace(emitter, material, EnumFacing.EAST, minX, minZ, maxX, maxZ);
        if (showSouth) emitCenterOverlayFace(emitter, material, EnumFacing.SOUTH, minX, minZ, maxX, maxZ);
        if (showWest) emitCenterOverlayFace(emitter, material, EnumFacing.WEST, minX, minZ, maxX, maxZ);
    }

    private static void emitCenterOverlayFace(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minZ,
            float maxX,
            float maxZ
    ) {
        switch (face) {
            case NORTH: {
                float z = minZ + CENTER_LAYER_OFFSET;
                emitter.pos(0, maxX, 1, z);
                emitter.pos(1, maxX, 0, z);
                emitter.pos(2, minX, 0, z);
                emitter.pos(3, minX, 1, z);
                emitter.uv(0, maxX, 0)
                        .uv(1, maxX, 1)
                        .uv(2, minX, 1)
                        .uv(3, minX, 0);
                break;
            }
            case SOUTH: {
                float z = maxZ - CENTER_LAYER_OFFSET;
                emitter.pos(0, minX, 1, z);
                emitter.pos(1, minX, 0, z);
                emitter.pos(2, maxX, 0, z);
                emitter.pos(3, maxX, 1, z);
                emitter.uv(0, minX, 0)
                        .uv(1, minX, 1)
                        .uv(2, maxX, 1)
                        .uv(3, maxX, 0);
                break;
            }
            case WEST: {
                float x = minX + CENTER_LAYER_OFFSET;
                emitter.pos(0, x, 1, minZ);
                emitter.pos(1, x, 0, minZ);
                emitter.pos(2, x, 0, maxZ);
                emitter.pos(3, x, 1, maxZ);
                emitter.uv(0, minZ, 0)
                        .uv(1, minZ, 1)
                        .uv(2, maxZ, 1)
                        .uv(3, maxZ, 0);
                break;
            }
            case EAST: {
                float x = maxX - CENTER_LAYER_OFFSET;
                emitter.pos(0, x, 1, maxZ);
                emitter.pos(1, x, 0, maxZ);
                emitter.pos(2, x, 0, minZ);
                emitter.pos(3, x, 1, minZ);
                emitter.uv(0, maxZ, 0)
                        .uv(1, maxZ, 1)
                        .uv(2, minZ, 1)
                        .uv(3, minZ, 0);
                break;
            }
            default: {
                return;
            }
        }

        emitter.nominalFace(face)
                .cullFace(null)
                .spriteBake(material, LegacyQuadEmitter.BAKE_NORMALIZED)
                .diffuseShade(false)
                .emit();
    }

    private PaneConnectionKey connectionKey(IBlockAccess level, BlockPos pos, IBlockState state) {
        IBlockState actual = state.getBlock().getActualState(state, level, pos);
        boolean north = actual.getValue(BlockPane.NORTH);
        boolean east = actual.getValue(BlockPane.EAST);
        boolean south = actual.getValue(BlockPane.SOUTH);
        boolean west = actual.getValue(BlockPane.WEST);
        // Render an isolated pane as a central post, without changing vanilla collision.
        return new PaneConnectionKey(
                north, east, south, west,
                connectsToMatchingGlass(level, pos.north(), state),
                connectsToMatchingGlass(level, pos.east(), state),
                connectsToMatchingGlass(level, pos.south(), state),
                connectsToMatchingGlass(level, pos.west(), state),
                hasSamePaneSegment(level, pos.up(), state, null),
                hasSamePaneSegment(level, pos.down(), state, null),
                hasSamePaneSegment(level, pos.up(), state, EnumFacing.NORTH),
                hasSamePaneSegment(level, pos.down(), state, EnumFacing.NORTH),
                hasSamePaneSegment(level, pos.up(), state, EnumFacing.EAST),
                hasSamePaneSegment(level, pos.down(), state, EnumFacing.EAST),
                hasSamePaneSegment(level, pos.up(), state, EnumFacing.SOUTH),
                hasSamePaneSegment(level, pos.down(), state, EnumFacing.SOUTH),
                hasSamePaneSegment(level, pos.up(), state, EnumFacing.WEST),
                hasSamePaneSegment(level, pos.down(), state, EnumFacing.WEST)
        );
    }

    private static boolean connectsToMatchingGlass(IBlockAccess level, BlockPos pos, IBlockState state) {
        IBlockState other = level.getBlockState(pos);
        if (GlassModels.sameGlass(state, other)) return true;

        // Matching glass blocks hide the pane end cap and its vertical border.
        if (state.getBlock() == Blocks.glass_pane) {
            return other.getBlock() == Blocks.glass;
        }
        return state.getBlock() == Blocks.stained_glass_pane
                && other.getBlock() == Blocks.stained_glass
                && state.getValue(BlockStainedGlassPane.COLOR) == other.getValue(BlockStainedGlass.COLOR);
    }

    private static boolean hasSamePaneSegment(IBlockAccess level, BlockPos pos, IBlockState state, EnumFacing segment) {
        IBlockState other = level.getBlockState(pos);
        if (!GlassModels.sameGlass(state, other)) return false;
        if (segment == null) return true;
        IBlockState actual = other.getBlock().getActualState(other, level, pos);
        boolean n = actual.getValue(BlockPane.NORTH);
        boolean e = actual.getValue(BlockPane.EAST);
        boolean s = actual.getValue(BlockPane.SOUTH);
        boolean w = actual.getValue(BlockPane.WEST);
        switch (segment) {
            case NORTH: return n;
            case EAST: return e;
            case SOUTH: return s;
            case WEST: return w;
            default: return true;
        }
    }

    private static void emitBox(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            boolean showNorth,
            boolean showEast,
            boolean showSouth,
            boolean showWest,
            boolean sameNorth,
            boolean sameEast,
            boolean sameSouth,
            boolean sameWest,
            boolean sameUp,
            boolean sameDown
    ) {
        if (showNorth) emitFace(emitter, material, EnumFacing.NORTH, minX, minY, minZ, maxX, maxY, maxZ, sameNorth, sameEast, sameSouth, sameWest, sameUp, sameDown);
        if (showEast) emitFace(emitter, material, EnumFacing.EAST, minX, minY, minZ, maxX, maxY, maxZ, sameNorth, sameEast, sameSouth, sameWest, sameUp, sameDown);
        if (showSouth) emitFace(emitter, material, EnumFacing.SOUTH, minX, minY, minZ, maxX, maxY, maxZ, sameNorth, sameEast, sameSouth, sameWest, sameUp, sameDown);
        if (showWest) emitFace(emitter, material, EnumFacing.WEST, minX, minY, minZ, maxX, maxY, maxZ, sameNorth, sameEast, sameSouth, sameWest, sameUp, sameDown);

        if (!sameUp) {
            emitTopBottomFace(emitter, material, EnumFacing.UP, minX, minY, minZ, maxX, maxY, maxZ);
        }

        if (!sameDown) {
            emitTopBottomFace(emitter, material, EnumFacing.DOWN, minX, minY, minZ, maxX, maxY, maxZ);
        }
    }

    private static void emitFace(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            boolean sameNorth,
            boolean sameEast,
            boolean sameSouth,
            boolean sameWest,
            boolean sameUp,
            boolean sameDown
    ) {
        if (isOuterCap(face, minX, minZ, maxX, maxZ)) {
            emitSplitEdgeCapFace(
                    emitter,
                    material,
                    face,
                    minX,
                    minY,
                    minZ,
                    maxX,
                    maxY,
                    maxZ,
                    sameUp,
                    sameDown
            );
            return;
        }

        // Keep visible top and bottom borders exactly one block pixel high.
        // Only the center band stretches when a matching pane continues vertically.
        float bodyMinY = sameDown ? minY : minY + EDGE_STRIP;
        float bodyMaxY = sameUp ? maxY : maxY - EDGE_STRIP;
        float bodyTopV = sameUp ? VERTICAL_SEAM_V : EDGE_END;
        float bodyBottomV = sameDown ? VERTICAL_SEAM_V : OPPOSITE_EDGE_START;

        emitSideFaceQuad(
                emitter,
                material,
                face,
                minX,
                bodyMinY,
                minZ,
                maxX,
                bodyMaxY,
                maxZ,
                sameNorth,
                sameEast,
                sameSouth,
                sameWest,
                bodyTopV,
                bodyBottomV
        );

        if (!sameUp) {
            emitSideFaceQuad(
                    emitter,
                    material,
                    face,
                    minX,
                    maxY - EDGE_STRIP,
                    minZ,
                    maxX,
                    maxY,
                    maxZ,
                    sameNorth,
                    sameEast,
                    sameSouth,
                    sameWest,
                    EDGE_START,
                    EDGE_END
            );
        }

        if (!sameDown) {
            emitSideFaceQuad(
                    emitter,
                    material,
                    face,
                    minX,
                    minY,
                    minZ,
                    maxX,
                    minY + EDGE_STRIP,
                    maxZ,
                    sameNorth,
                    sameEast,
                    sameSouth,
                    sameWest,
                    OPPOSITE_EDGE_START,
                    OPPOSITE_EDGE_END
            );
        }
    }

    private static void emitSideFaceQuad(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            boolean sameNorth,
            boolean sameEast,
            boolean sameSouth,
            boolean sameWest,
            float topV,
            float bottomV
    ) {
        switch (face) {
            case NORTH: {
                emitter.pos(0, maxX, maxY, minZ);
                emitter.pos(1, maxX, minY, minZ);
                emitter.pos(2, minX, minY, minZ);
                emitter.pos(3, minX, maxY, minZ);
                break;
            }
            case SOUTH: {
                emitter.pos(0, minX, maxY, maxZ);
                emitter.pos(1, minX, minY, maxZ);
                emitter.pos(2, maxX, minY, maxZ);
                emitter.pos(3, maxX, maxY, maxZ);
                break;
            }
            case WEST: {
                emitter.pos(0, minX, maxY, minZ);
                emitter.pos(1, minX, minY, minZ);
                emitter.pos(2, minX, minY, maxZ);
                emitter.pos(3, minX, maxY, maxZ);
                break;
            }
            case EAST: {
                emitter.pos(0, maxX, maxY, maxZ);
                emitter.pos(1, maxX, minY, maxZ);
                emitter.pos(2, maxX, minY, minZ);
                emitter.pos(3, maxX, maxY, minZ);
                break;
            }
            default: {
                return;
            }
        }

        applySideUv(
                emitter,
                face,
                minX,
                minZ,
                maxX,
                maxZ,
                sameNorth,
                sameEast,
                sameSouth,
                sameWest,
                topV,
                bottomV
        );

        emitter.nominalFace(face)
                .cullFace(null)
                .spriteBake(material, LegacyQuadEmitter.BAKE_NORMALIZED)
                .diffuseShade(false)
                .emit();
    }

    private static void emitTopBottomFace(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ
    ) {
        float lengthX = maxX - minX;
        float lengthZ = maxZ - minZ;

        if (lengthX >= lengthZ) {
            // East-west panes use the top and bottom texture rows: Y1 and Y16.
            float midZ = (minZ + maxZ) * 0.5F;

            emitTopBottomQuad(emitter, material, face,
                    minX, minY, minZ,
                    maxX, maxY, midZ,
                    minX, maxX,
                    EDGE_START, EDGE_END);

            emitTopBottomQuad(emitter, material, face,
                    minX, minY, midZ,
                    maxX, maxY, maxZ,
                    minX, maxX,
                    OPPOSITE_EDGE_START, OPPOSITE_EDGE_END);
        } else {
            // North-south panes use the left and right texture columns: X1 and X16.
            float midX = (minX + maxX) * 0.5F;

            emitTopBottomQuad(emitter, material, face,
                    minX, minY, minZ,
                    midX, maxY, maxZ,
                    EDGE_START, EDGE_END,
                    minZ, maxZ);

            emitTopBottomQuad(emitter, material, face,
                    midX, minY, minZ,
                    maxX, maxY, maxZ,
                    OPPOSITE_EDGE_START, OPPOSITE_EDGE_END,
                    minZ, maxZ);
        }
    }

    private static void emitTopBottomQuad(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            float u0,
            float u1,
            float v0,
            float v1
    ) {
        if (face == EnumFacing.UP) {
            emitter.pos(0, minX, maxY, minZ);
            emitter.pos(1, minX, maxY, maxZ);
            emitter.pos(2, maxX, maxY, maxZ);
            emitter.pos(3, maxX, maxY, minZ);
        } else {
            emitter.pos(0, minX, minY, maxZ);
            emitter.pos(1, minX, minY, minZ);
            emitter.pos(2, maxX, minY, minZ);
            emitter.pos(3, maxX, minY, maxZ);
        }

        emitter.uv(0, u0, v0)
                .uv(1, u0, v1)
                .uv(2, u1, v1)
                .uv(3, u1, v0);

        emitter.nominalFace(face)
                .cullFace(null)
                .spriteBake(material, LegacyQuadEmitter.BAKE_NORMALIZED)
                .diffuseShade(false)
                .emit();
    }

    private static void emitSplitEdgeCapFace(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            boolean sameUp,
            boolean sameDown
    ) {
        // Endpoint caps sample both opposite edge strips so both sides of the pane remain visible.
        if (face == EnumFacing.NORTH || face == EnumFacing.SOUTH) {
            float midX = (minX + maxX) * 0.5F;

            emitNorthSouthEdgeCapBands(
                    emitter,
                    material,
                    face,
                    minX,
                    minY,
                    minZ,
                    midX,
                    maxY,
                    maxZ,
                    EDGE_START,
                    EDGE_END,
                    sameUp,
                    sameDown
            );

            emitNorthSouthEdgeCapBands(
                    emitter,
                    material,
                    face,
                    midX,
                    minY,
                    minZ,
                    maxX,
                    maxY,
                    maxZ,
                    OPPOSITE_EDGE_START,
                    OPPOSITE_EDGE_END,
                    sameUp,
                    sameDown
            );
        } else if (face == EnumFacing.WEST || face == EnumFacing.EAST) {
            float midZ = (minZ + maxZ) * 0.5F;

            emitWestEastEdgeCapBands(
                    emitter,
                    material,
                    face,
                    minX,
                    minY,
                    minZ,
                    maxX,
                    maxY,
                    midZ,
                    EDGE_START,
                    EDGE_END,
                    sameUp,
                    sameDown
            );

            emitWestEastEdgeCapBands(
                    emitter,
                    material,
                    face,
                    minX,
                    minY,
                    midZ,
                    maxX,
                    maxY,
                    maxZ,
                    OPPOSITE_EDGE_START,
                    OPPOSITE_EDGE_END,
                    sameUp,
                    sameDown
            );
        }
    }

    private static void emitNorthSouthEdgeCapBands(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            float u0,
            float u1,
            boolean sameUp,
            boolean sameDown
    ) {
        float bodyMinY = sameDown ? minY : minY + EDGE_STRIP;
        float bodyMaxY = sameUp ? maxY : maxY - EDGE_STRIP;
        float bodyTopV = sameUp ? VERTICAL_SEAM_V : EDGE_END;
        float bodyBottomV = sameDown ? VERTICAL_SEAM_V : OPPOSITE_EDGE_START;

        emitNorthSouthEdgeCapQuad(
                emitter, material, face,
                minX, bodyMinY, minZ,
                maxX, bodyMaxY, maxZ,
                u0, u1, bodyTopV, bodyBottomV
        );

        if (!sameUp) {
            emitNorthSouthEdgeCapQuad(
                    emitter, material, face,
                    minX, maxY - EDGE_STRIP, minZ,
                    maxX, maxY, maxZ,
                    u0, u1, EDGE_START, EDGE_END
            );
        }

        if (!sameDown) {
            emitNorthSouthEdgeCapQuad(
                    emitter, material, face,
                    minX, minY, minZ,
                    maxX, minY + EDGE_STRIP, maxZ,
                    u0, u1, OPPOSITE_EDGE_START, OPPOSITE_EDGE_END
            );
        }
    }

    private static void emitNorthSouthEdgeCapQuad(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            float u0,
            float u1,
            float topV,
            float bottomV
    ) {
        switch (face) {
            case NORTH: {
                float z = minZ + CAP_INSET;

                emitter.pos(0, maxX, maxY, z);
                emitter.pos(1, maxX, minY, z);
                emitter.pos(2, minX, minY, z);
                emitter.pos(3, minX, maxY, z);
                break;
            }
            case SOUTH: {
                float z = maxZ - CAP_INSET;

                emitter.pos(0, minX, maxY, z);
                emitter.pos(1, minX, minY, z);
                emitter.pos(2, maxX, minY, z);
                emitter.pos(3, maxX, maxY, z);
                break;
            }
            default: {
                return;
            }
        }

        if (face == EnumFacing.NORTH) {
            emitter.uv(0, u1, topV)
                    .uv(1, u1, bottomV)
                    .uv(2, u0, bottomV)
                    .uv(3, u0, topV);
        } else {
            emitter.uv(0, u0, topV)
                    .uv(1, u0, bottomV)
                    .uv(2, u1, bottomV)
                    .uv(3, u1, topV);
        }

        emitter.nominalFace(face)
                .cullFace(null)
                .spriteBake(material, LegacyQuadEmitter.BAKE_NORMALIZED)
                .diffuseShade(false)
                .emit();
    }

    private static void emitWestEastEdgeCapBands(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            float u0,
            float u1,
            boolean sameUp,
            boolean sameDown
    ) {
        float bodyMinY = sameDown ? minY : minY + EDGE_STRIP;
        float bodyMaxY = sameUp ? maxY : maxY - EDGE_STRIP;
        float bodyTopV = sameUp ? VERTICAL_SEAM_V : EDGE_END;
        float bodyBottomV = sameDown ? VERTICAL_SEAM_V : OPPOSITE_EDGE_START;

        emitWestEastEdgeCapQuad(
                emitter, material, face,
                minX, bodyMinY, minZ,
                maxX, bodyMaxY, maxZ,
                u0, u1, bodyTopV, bodyBottomV
        );

        if (!sameUp) {
            emitWestEastEdgeCapQuad(
                    emitter, material, face,
                    minX, maxY - EDGE_STRIP, minZ,
                    maxX, maxY, maxZ,
                    u0, u1, EDGE_START, EDGE_END
            );
        }

        if (!sameDown) {
            emitWestEastEdgeCapQuad(
                    emitter, material, face,
                    minX, minY, minZ,
                    maxX, minY + EDGE_STRIP, maxZ,
                    u0, u1, OPPOSITE_EDGE_START, OPPOSITE_EDGE_END
            );
        }
    }

    private static void emitWestEastEdgeCapQuad(
            LegacyQuadEmitter emitter,
            TextureAtlasSprite material,
            EnumFacing face,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            float u0,
            float u1,
            float topV,
            float bottomV
    ) {
        switch (face) {
            case WEST: {
                float x = minX + CAP_INSET;

                emitter.pos(0, x, maxY, minZ);
                emitter.pos(1, x, minY, minZ);
                emitter.pos(2, x, minY, maxZ);
                emitter.pos(3, x, maxY, maxZ);
                break;
            }
            case EAST: {
                float x = maxX - CAP_INSET;

                emitter.pos(0, x, maxY, maxZ);
                emitter.pos(1, x, minY, maxZ);
                emitter.pos(2, x, minY, minZ);
                emitter.pos(3, x, maxY, minZ);
                break;
            }
            default: {
                return;
            }
        }

        emitter.uv(0, u0, topV)
                .uv(1, u0, bottomV)
                .uv(2, u1, bottomV)
                .uv(3, u1, topV);

        emitter.nominalFace(face)
                .cullFace(null)
                .spriteBake(material, LegacyQuadEmitter.BAKE_NORMALIZED)
                .diffuseShade(false)
                .emit();
    }

    private static boolean isOuterCap(EnumFacing face, float minX, float minZ, float maxX, float maxZ) {
        // Arm boxes span from an outer block edge to the center, so only one coordinate reaches 0 or 1.
        switch (face) {
            case NORTH: return minZ <= EPSILON;
            case SOUTH: return maxZ >= 1 - EPSILON;
            case WEST: return minX <= EPSILON;
            case EAST: return maxX >= 1 - EPSILON;
            default: return false;
        }
    }

    private static void applySideUv(
            LegacyQuadEmitter emitter,
            EnumFacing face,
            float minX,
            float minZ,
            float maxX,
            float maxZ,
            boolean sameNorth,
            boolean sameEast,
            boolean sameSouth,
            boolean sameWest,
            float topV,
            float bottomV
    ) {
        if (face == EnumFacing.NORTH) {
            emitter.uv(0, mapX(maxX, sameWest, sameEast), topV)
                    .uv(1, mapX(maxX, sameWest, sameEast), bottomV)
                    .uv(2, mapX(minX, sameWest, sameEast), bottomV)
                    .uv(3, mapX(minX, sameWest, sameEast), topV);
        } else if (face == EnumFacing.SOUTH) {
            emitter.uv(0, mapX(minX, sameWest, sameEast), topV)
                    .uv(1, mapX(minX, sameWest, sameEast), bottomV)
                    .uv(2, mapX(maxX, sameWest, sameEast), bottomV)
                    .uv(3, mapX(maxX, sameWest, sameEast), topV);
        } else if (face == EnumFacing.WEST) {
            emitter.uv(0, mapZ(minZ, sameNorth, sameSouth), topV)
                    .uv(1, mapZ(minZ, sameNorth, sameSouth), bottomV)
                    .uv(2, mapZ(maxZ, sameNorth, sameSouth), bottomV)
                    .uv(3, mapZ(maxZ, sameNorth, sameSouth), topV);
        } else if (face == EnumFacing.EAST) {
            emitter.uv(0, mapZ(maxZ, sameNorth, sameSouth), topV)
                    .uv(1, mapZ(maxZ, sameNorth, sameSouth), bottomV)
                    .uv(2, mapZ(minZ, sameNorth, sameSouth), bottomV)
                    .uv(3, mapZ(minZ, sameNorth, sameSouth), topV);
        }
    }

    private static float mapX(float x, boolean sameWest, boolean sameEast) {
        if (x <= EPSILON && sameWest) return PANE_MIN;
        if (x >= 1 - EPSILON && sameEast) return PANE_MAX;
        return x;
    }

    private static float mapZ(float z, boolean sameNorth, boolean sameSouth) {
        if (z <= EPSILON && sameNorth) return PANE_MIN;
        if (z >= 1 - EPSILON && sameSouth) return PANE_MAX;
        return z;
    }

    private static final class PaneConnectionKey {
        private final boolean north;
        private final boolean east;
        private final boolean south;
        private final boolean west;
        private final boolean sameNorth;
        private final boolean sameEast;
        private final boolean sameSouth;
        private final boolean sameWest;
        private final boolean centerUp;
        private final boolean centerDown;
        private final boolean northUp;
        private final boolean northDown;
        private final boolean eastUp;
        private final boolean eastDown;
        private final boolean southUp;
        private final boolean southDown;
        private final boolean westUp;
        private final boolean westDown;
        private final int bits;

        PaneConnectionKey(boolean north, boolean east, boolean south, boolean west, boolean sameNorth, boolean sameEast, boolean sameSouth, boolean sameWest, boolean centerUp, boolean centerDown, boolean northUp, boolean northDown, boolean eastUp, boolean eastDown, boolean southUp, boolean southDown, boolean westUp, boolean westDown) {
            this.north = north;
            this.east = east;
            this.south = south;
            this.west = west;
            this.sameNorth = sameNorth;
            this.sameEast = sameEast;
            this.sameSouth = sameSouth;
            this.sameWest = sameWest;
            this.centerUp = centerUp;
            this.centerDown = centerDown;
            this.northUp = northUp;
            this.northDown = northDown;
            this.eastUp = eastUp;
            this.eastDown = eastDown;
            this.southUp = southUp;
            this.southDown = southDown;
            this.westUp = westUp;
            this.westDown = westDown;
            int mask = 0;
            if (north) mask |= 1 << 0;
            if (east) mask |= 1 << 1;
            if (south) mask |= 1 << 2;
            if (west) mask |= 1 << 3;
            if (sameNorth) mask |= 1 << 4;
            if (sameEast) mask |= 1 << 5;
            if (sameSouth) mask |= 1 << 6;
            if (sameWest) mask |= 1 << 7;
            if (centerUp) mask |= 1 << 8;
            if (centerDown) mask |= 1 << 9;
            if (northUp) mask |= 1 << 10;
            if (northDown) mask |= 1 << 11;
            if (eastUp) mask |= 1 << 12;
            if (eastDown) mask |= 1 << 13;
            if (southUp) mask |= 1 << 14;
            if (southDown) mask |= 1 << 15;
            if (westUp) mask |= 1 << 16;
            if (westDown) mask |= 1 << 17;
            bits = mask;
        }

        boolean north() { return north; }
        boolean east() { return east; }
        boolean south() { return south; }
        boolean west() { return west; }
        boolean sameNorth() { return sameNorth; }
        boolean sameEast() { return sameEast; }
        boolean sameSouth() { return sameSouth; }
        boolean sameWest() { return sameWest; }
        boolean centerUp() { return centerUp; }
        boolean centerDown() { return centerDown; }
        boolean northUp() { return northUp; }
        boolean northDown() { return northDown; }
        boolean eastUp() { return eastUp; }
        boolean eastDown() { return eastDown; }
        boolean southUp() { return southUp; }
        boolean southDown() { return southDown; }
        boolean westUp() { return westUp; }
        boolean westDown() { return westDown; }
        @Override public int hashCode() { return bits; }
        @Override public boolean equals(Object other) {
            return other instanceof PaneConnectionKey && ((PaneConnectionKey) other).bits == bits;
        }
    }
}
