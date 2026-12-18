package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/** Identifies an already connected quad so OptiFine does not apply CTM again. */
public final class ConnectedGlassQuad extends BakedQuad {
    ConnectedGlassQuad(int[] vertices, Direction face, TextureAtlasSprite sprite, boolean shade) {
        // OptiFine also implements this original vanilla constructor.
        super(vertices, -1, face, sprite, shade);
    }

    @Override
    public boolean hasAmbientOcclusion() {
        return false;
    }
}
