package lidwinae.clean.and.clear.glass.client.mixin.sodium;

import lidwinae.clean.and.clear.glass.client.AccurateGlassRenderer;
import net.coderbot.iris.mixin.LevelRendererAccessor;
import net.coderbot.iris.pipeline.ShadowRenderer;
import net.coderbot.iris.shadows.frustum.FrustumHolder;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.coderbot.iris.pipeline.ShadowRenderer", remap = false)
public abstract class IrisShadowRendererMixin {
    @Shadow @Final private boolean shouldRenderTranslucent;
    @Shadow private FrustumHolder terrainFrustumHolder;

    @Inject(method = "renderShadows", at = @At(value = "INVOKE",
            target = "Lnet/coderbot/iris/pipeline/ShadowRenderer;copyPreTranslucentDepth()V",
            shift = At.Shift.AFTER), remap = false)
    private void cleanAndClearGlass$drawTranslucentShadows(
            LevelRendererAccessor renderer, Camera camera, CallbackInfo callback
    ) {
        if (shouldRenderTranslucent) {
            AccurateGlassRenderer.renderShadows(renderer.getLevel(), camera.getPosition(),
                    ShadowRenderer.MODELVIEW, terrainFrustumHolder.getFrustum());
        }
    }
}
