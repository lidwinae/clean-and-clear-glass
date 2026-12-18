package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.client.IModGuiFactory;
import java.util.Collections;
import java.util.Set;

public final class GlassGuiFactory implements IModGuiFactory {
    @Override public void initialize(Minecraft minecraftInstance) {}
    @Override public Class<? extends GuiScreen> mainConfigGuiClass() { return GlassSettingsScreen.class; }
    @Override public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() { return Collections.emptySet(); }
    @Override public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) { return null; }
}
