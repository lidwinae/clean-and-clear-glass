package lidwinae.clean.and.clear.glass.client;

import lidwinae.clean.and.clear.glass.CleanandClearGlass;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ModelBakery;
import net.minecraft.client.renderer.model.ModelManager;
import net.minecraft.client.renderer.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import org.apache.logging.log4j.LogManager;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GlassModelHandler {
    private static final Map<Block, String> GLASS = new LinkedHashMap<>();
    private static final Map<Block, String> PANES = new LinkedHashMap<>();

    static {
        GLASS.put(Blocks.GLASS, "glass");
        PANES.put(Blocks.GLASS_PANE, "glass");
        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
                "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
        Block[] glass = {Blocks.WHITE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS,
                Blocks.MAGENTA_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS,
                Blocks.LIME_STAINED_GLASS, Blocks.PINK_STAINED_GLASS, Blocks.GRAY_STAINED_GLASS,
                Blocks.LIGHT_GRAY_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS,
                Blocks.BLUE_STAINED_GLASS, Blocks.BROWN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS,
                Blocks.RED_STAINED_GLASS, Blocks.BLACK_STAINED_GLASS};
        Block[] panes = {Blocks.WHITE_STAINED_GLASS_PANE, Blocks.ORANGE_STAINED_GLASS_PANE,
                Blocks.MAGENTA_STAINED_GLASS_PANE, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.YELLOW_STAINED_GLASS_PANE,
                Blocks.LIME_STAINED_GLASS_PANE, Blocks.PINK_STAINED_GLASS_PANE, Blocks.GRAY_STAINED_GLASS_PANE,
                Blocks.LIGHT_GRAY_STAINED_GLASS_PANE, Blocks.CYAN_STAINED_GLASS_PANE, Blocks.PURPLE_STAINED_GLASS_PANE,
                Blocks.BLUE_STAINED_GLASS_PANE, Blocks.BROWN_STAINED_GLASS_PANE, Blocks.GREEN_STAINED_GLASS_PANE,
                Blocks.RED_STAINED_GLASS_PANE, Blocks.BLACK_STAINED_GLASS_PANE};
        for (int i = 0; i < colors.length; i++) {
            String name = colors[i] + "_stained_glass";
            GLASS.put(glass[i], name);
            PANES.put(panes[i], name);
        }
    }

    private GlassModelHandler() {}

    /** Null leaves the original render-layer selection untouched. */
    public static RenderType glassRenderLayer(BlockState state) {
        if (!CleanAndClearGlassConfig.enabled()) return null;
        Block block = state.getBlock();
        if (block == Blocks.GLASS) return RenderType.cutout();
        if (block == Blocks.GLASS_PANE) return RenderType.cutoutMipped();
        return GLASS.containsKey(block) || PANES.containsKey(block) ? RenderType.translucent() : null;
    }

    public static void registerModels(ModelRegistryEvent event) {
        for (String name : GLASS.values()) ModelLoader.addSpecialModel(itemModel(name, false));
        for (String name : PANES.values()) ModelLoader.addSpecialModel(itemModel(name, true));
    }

    public static void stitchTextures(TextureStitchEvent.Pre event) {
        if (!AtlasTexture.LOCATION_BLOCKS.equals(event.getMap().location())) return;
        for (String name : GLASS.values()) event.addSprite(spriteId(name));
        event.addSprite(spriteId("glass_center_subtle"));
    }

    /** Runs after Forge's ModelBakeEvent and before the block-state model cache is rebuilt. */
    public static void finishBaking(ModelManager manager, ModelBakery bakery) {
        AccurateGlassRenderer.clear();
        if (!CleanAndClearGlassConfig.enabled()) return;
        Map<ResourceLocation, IBakedModel> models = bakery.getBakedTopLevelModels();
        AtlasTexture atlas = manager.getAtlas(AtlasTexture.LOCATION_BLOCKS);
        boolean subtle = CleanAndClearGlassConfig.glassStyle() == CleanAndClearGlassConfig.GlassStyle.SUBTLE;
        TextureAtlasSprite marks = subtle ? atlas.getSprite(spriteId("glass_center_subtle")) : null;

        for (Map.Entry<Block, String> entry : GLASS.entrySet()) {
            TextureAtlasSprite edge = atlas.getSprite(spriteId(entry.getValue()));
            IBakedModel model = entry.getKey() == Blocks.GLASS && subtle
                    ? new VanillaConnectedGlassModel(edge, marks, true, true)
                    : new VanillaConnectedGlassModel(edge);
            replace(models, entry.getKey(), entry.getValue(), false, model);
        }
        for (Map.Entry<Block, String> entry : PANES.entrySet()) {
            TextureAtlasSprite edge = atlas.getSprite(spriteId(entry.getValue()));
            IBakedModel model = new VanillaConnectedGlassPaneModel(edge, entry.getKey() == Blocks.GLASS_PANE ? marks : null);
            replace(models, entry.getKey(), entry.getValue(), true, model);
        }
        LogManager.getLogger("CleanAndClearGlass").info("Installed C&CG glass model priority.");
    }

    private static void replace(Map<ResourceLocation, IBakedModel> models, Block block, String name,
                                boolean pane, IBakedModel connected) {
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            models.put(BlockModelShapes.stateToModelLocation(state), connected);
        }
        IBakedModel item = models.get(itemModel(name, pane));
        if (item != null) {
            models.put(new ModelResourceLocation(new ResourceLocation("minecraft", name + (pane ? "_pane" : "")),
                    "inventory"), item);
        } else {
            LogManager.getLogger("CleanAndClearGlass").warn("Missing C&CG item model for {}", name);
        }
    }

    private static ResourceLocation spriteId(String name) {
        return new ResourceLocation(CleanandClearGlass.MODID, "block/" + name);
    }

    private static ResourceLocation itemModel(String name, boolean pane) {
        return new ResourceLocation(CleanandClearGlass.MODID,
                pane ? "item/" + name + "_pane_item" : "block/" + name + "_item");
    }
}
