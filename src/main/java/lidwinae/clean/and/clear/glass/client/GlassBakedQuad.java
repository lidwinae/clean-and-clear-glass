package lidwinae.clean.and.clear.glass.client;

import lidwinae.clean.and.clear.glass.core.ConnectedGlassQuad;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;

final class GlassBakedQuad extends BakedQuad implements ConnectedGlassQuad {
    GlassBakedQuad(int[] vertices, EnumFacing face, TextureAtlasSprite sprite) {
        super(vertices, -1, face, sprite, false, DefaultVertexFormats.ITEM);
    }
}
