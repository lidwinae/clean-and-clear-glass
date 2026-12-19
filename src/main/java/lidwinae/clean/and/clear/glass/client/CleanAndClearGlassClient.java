package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class CleanAndClearGlassClient {
    private static final KeyBinding OPEN_SETTINGS = new KeyBinding(
            "key.cleanandclearglass.open_settings",
            KeyConflictContext.IN_GAME, KeyModifier.ALT, InputMappings.getKey("key.keyboard.g"),
            "key.category.cleanandclearglass.main");

    public CleanAndClearGlassClient() {
        ModLoadingContext context = ModLoadingContext.get();
        context.registerConfig(ModConfig.Type.CLIENT, CleanAndClearGlassConfig.SPEC,
                "cleanandclearglass-client.toml");
        context.registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,
                () -> (minecraft, parent) -> new CleanAndClearGlassSettingsScreen(parent));
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::setup);
        modBus.addListener(GlassModelHandler::registerModels);
        modBus.addListener(GlassModelHandler::stitchTextures);
        MinecraftForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ClientRegistry.registerKeyBinding(OPEN_SETTINGS);
            AccurateGlassRenderer.initialize();
        });
    }

    private void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        AccurateGlassRenderer.updateLevel(minecraft.level);
        while (OPEN_SETTINGS.consumeClick()) {
            if (minecraft.screen == null) minecraft.setScreen(new CleanAndClearGlassSettingsScreen(null));
        }
    }

    static ITextComponent openSettingsKeyMessage() { return OPEN_SETTINGS.getTranslatedKeyMessage(); }
}
