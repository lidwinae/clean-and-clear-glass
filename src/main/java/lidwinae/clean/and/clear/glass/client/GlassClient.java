package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;

public final class GlassClient {
    private static final KeyBinding SETTINGS = new KeyBinding(
            "key.cleanandclearglass.settings", Keyboard.KEY_G, "key.categories.cleanandclearglass");

    public static void initialize(File configuration) {
        GlassConfig.load(configuration);
        ClientRegistry.registerKeyBinding(SETTINGS);
        MinecraftForge.EVENT_BUS.register(new GlassModels());
        FMLCommonHandler.instance().bus().register(new GlassClient());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        while (SETTINGS.isPressed()) {
            if (mc.theWorld != null && mc.currentScreen == null
                    && (Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU))) {
                mc.displayGuiScreen(new GlassSettingsScreen(null));
            }
        }
    }

    static String shortcut() {
        return "Alt + " + Keyboard.getKeyName(SETTINGS.getKeyCode());
    }
}
