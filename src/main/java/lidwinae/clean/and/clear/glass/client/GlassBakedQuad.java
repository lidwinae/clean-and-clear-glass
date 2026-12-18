package lidwinae.clean.and.clear.glass.client;

import lidwinae.clean.and.clear.glass.core.ConnectedGlassQuad;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.EnumFacing;

final class GlassBakedQuad extends BakedQuad implements ConnectedGlassQuad {
    GlassBakedQuad(int[] vertices, EnumFacing face) {
        super(vertices, -1, face);
    }
}
