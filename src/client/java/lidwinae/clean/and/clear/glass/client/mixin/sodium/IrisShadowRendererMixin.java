package lidwinae.clean.and.clear.glass.client.mixin.sodium;

import com.mojang.blaze3d.vertex.PoseStack;
import lidwinae.clean.and.clear.glass.client.AccurateGlassRenderer;
import lidwinae.clean.and.clear.glass.client.IrisGlassRenderSupport;
import net.irisshaders.iris.mixin.LevelRendererAccessor;
import net.irisshaders.iris.shadows.ShadowRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderer", remap = false)
public abstract class IrisShadowRendererMixin {
    @Shadow @Final private boolean shouldRenderTranslucent;

    @Inject(method = "renderShadows", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/shadows/ShadowRenderer;copyPreTranslucentDepth(Lnet/irisshaders/iris/mixin/LevelRendererAccessor;)V",
            shift = At.Shift.AFTER), remap = false)
    private void cleanAndClearGlass$drawTranslucentShadows(
            LevelRendererAccessor renderer, Camera camera, CallbackInfo callback
    ) {
        if (!shouldRenderTranslucent || !IrisGlassRenderSupport.hasShadowShader()) {
            return;
        }

        // Draw after Iris saves opaque depth, but before it finishes the shadow map.
        PoseStack shadowView = new PoseStack();
        shadowView.last().pose().set(ShadowRenderer.MODELVIEW);
        AccurateGlassRenderer.renderShadows(renderer.getLevel(),
                Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), shadowView, ShadowRenderer.FRUSTUM);
    }
}
