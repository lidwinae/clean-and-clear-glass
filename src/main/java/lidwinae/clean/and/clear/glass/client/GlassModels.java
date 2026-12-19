package lidwinae.clean.and.clear.glass.client;

import lidwinae.clean.and.clear.glass.CleanAndClearGlass;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraft.util.IRegistry;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Registers our own sprites and models without overwriting vanilla resource paths. */
public final class GlassModels {
    private static volatile Map<String, VanillaConnectedGlassModel> blocks = new HashMap<>();
    private static volatile Map<String, VanillaConnectedGlassPaneModel> panes = new HashMap<>();
    private static Map<ModelResourceLocation, IBakedModel> cleanItems = new HashMap<>();

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        event.map.registerSprite(spriteId("glass"));
        event.map.registerSprite(spriteId("glass_center_subtle"));
        for (EnumDyeColor color : EnumDyeColor.values()) {
            event.map.registerSprite(spriteId(texture(color)));
        }
    }

    @SubscribeEvent
    public void bake(ModelBakeEvent event) {
        cleanItems = new HashMap<>();
        Map<String, VanillaConnectedGlassModel> newBlocks = new HashMap<>();
        Map<String, VanillaConnectedGlassPaneModel> newPanes = new HashMap<>();
        if (GlassConfig.enabled()) {
            TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
            TextureAtlasSprite glass = atlas.getAtlasSprite(spriteId("glass").toString());
            TextureAtlasSprite subtle = GlassConfig.subtle()
                    ? atlas.getAtlasSprite(spriteId("glass_center_subtle").toString()) : null;
            newBlocks.put("glass", new VanillaConnectedGlassModel(glass, subtle == null ? glass : subtle, subtle != null));
            newPanes.put("glass", new VanillaConnectedGlassPaneModel(glass, subtle));
            bakeItem(event, "glass", "glass");
            bakeItem(event, "glass_pane", "glass_pane");
            for (EnumDyeColor color : EnumDyeColor.values()) {
                String material = texture(color);
                TextureAtlasSprite sprite = atlas.getAtlasSprite(spriteId(material).toString());
                newBlocks.put(material, new VanillaConnectedGlassModel(sprite, sprite, false));
                newPanes.put(material, new VanillaConnectedGlassPaneModel(sprite, null));
                String vanilla = color.getName() + "_stained_glass";
                bakeItem(event, vanilla, material);
                bakeItem(event, vanilla + "_pane", material + "_pane");
            }
        }
        blocks = newBlocks;
        panes = newPanes;
        LogManager.getLogger("CleanAndClearGlass").info("Glass models ready (enabled={}, subtle={})",
                GlassConfig.enabled(), GlassConfig.subtle());
    }

    private static void bakeItem(ModelBakeEvent event, String vanilla, String clean) {
        ModelResourceLocation key = new ModelResourceLocation("minecraft:" + vanilla, "inventory");
        try {
            IModel model = event.modelLoader.getModel(new ResourceLocation(CleanAndClearGlass.MOD_ID, "item/" + clean));
            cleanItems.put(key, model.bake(model.getDefaultState(),
                    DefaultVertexFormats.ITEM, ModelLoader.defaultTextureGetter()));
        } catch (IOException ex) {
            LogManager.getLogger("CleanAndClearGlass").error("Unable to bake glass item " + vanilla, ex);
        }
    }

    /** Install our glass models after all model-bake listeners, including CTM and Fusion. */
    public static void finishBaking(ModelManager manager, IRegistry<ModelResourceLocation, IBakedModel> registry) {
        if (GlassConfig.enabled()) {
            cleanItems.forEach(registry::putObject);
            // The cache must expose C&CG models too: other mods inspect it to choose render layers.
            for (Map.Entry<IBlockState, ModelResourceLocation> entry :
                    manager.getBlockModelShapes().getBlockStateMapper().putAllStateModelLocations().entrySet()) {
                IBlockState state = entry.getKey();
                if (!ownsGlass(state)) continue;
                Block block = state.getBlock();
                boolean pane = block == Blocks.glass_pane || block == Blocks.stained_glass_pane;
                String material = material(state);
                LegacyQuadEmitter.QuadSet quads = pane ? panes.get(material).fallbackQuads(state)
                        : blocks.get(material).fallbackQuads();
                registry.putObject(entry.getValue(), bakedModel(quads, material));
            }
        }
        cleanItems.clear();
    }

    /** The legacy model dispatcher calls this at render time with access to neighboring states. */
    public static IBakedModel connectedModel(IBakedModel original, IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!GlassConfig.enabled() || original == null || state == null || world == null || pos == null) return original;
        Block block = state.getBlock();
        String material;
        boolean pane;
        if (block == Blocks.glass || block == Blocks.glass_pane) {
            material = "glass";
            pane = block == Blocks.glass_pane;
        } else if (block == Blocks.stained_glass) {
            material = texture(state.getValue(BlockStainedGlass.COLOR));
            pane = false;
        } else if (block == Blocks.stained_glass_pane) {
            material = texture(state.getValue(BlockStainedGlassPane.COLOR));
            pane = true;
        } else {
            return original;
        }

        LegacyQuadEmitter.QuadSet quads;
        if (pane) {
            VanillaConnectedGlassPaneModel model = panes.get(material);
            if (model == null) return original;
            quads = model.getQuads(world, pos, state);
        } else {
            VanillaConnectedGlassModel model = blocks.get(material);
            if (model == null) return original;
            quads = model.getQuads(world, pos, state);
        }
        return bakedModel(quads, material);
    }

    private static IBakedModel bakedModel(LegacyQuadEmitter.QuadSet quads, String material) {
        List<List<BakedQuad>> faces = new ArrayList<>(6);
        for (EnumFacing face : EnumFacing.values()) faces.add(quads.forSide(face));
        TextureAtlasSprite particle = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(spriteId(material).toString());
        return new SimpleBakedModel(quads.forSide(null), faces, false, true,
                particle, ItemCameraTransforms.DEFAULT);
    }

    public static boolean ownsGlass(IBlockState state) {
        if (!GlassConfig.enabled() || state == null) return false;
        Block block = state.getBlock();
        return block == Blocks.glass || block == Blocks.glass_pane
                || block == Blocks.stained_glass || block == Blocks.stained_glass_pane;
    }

    private static String material(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.stained_glass) return texture(state.getValue(BlockStainedGlass.COLOR));
        if (block == Blocks.stained_glass_pane) return texture(state.getValue(BlockStainedGlassPane.COLOR));
        return "glass";
    }

    static boolean sameGlass(IBlockState first, IBlockState second) {
        Block block = first.getBlock();
        if (block != second.getBlock()) return false;
        if (block == Blocks.stained_glass) return first.getValue(BlockStainedGlass.COLOR) == second.getValue(BlockStainedGlass.COLOR);
        if (block == Blocks.stained_glass_pane) return first.getValue(BlockStainedGlassPane.COLOR) == second.getValue(BlockStainedGlassPane.COLOR);
        return block == Blocks.glass || block == Blocks.glass_pane;
    }

    private static ResourceLocation spriteId(String name) {
        return new ResourceLocation(CleanAndClearGlass.MOD_ID, "blocks/" + name);
    }

    private static String texture(EnumDyeColor color) {
        return (color == EnumDyeColor.SILVER ? "light_gray" : color.getName()) + "_stained_glass";
    }
}
