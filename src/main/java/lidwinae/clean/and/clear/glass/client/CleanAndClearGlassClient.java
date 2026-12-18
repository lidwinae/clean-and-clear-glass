package lidwinae.clean.and.clear.glass.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.MinecraftForge;

public final class CleanAndClearGlassClient {
    private static final String CATEGORY =
            "key.category.cleanandclearglass.main";

    private static final KeyMapping OPEN_SETTINGS =
            new KeyMapping(
                    "key.cleanandclearglass.open_settings",
                    KeyConflictContext.IN_GAME,
                    KeyModifier.ALT,
                    InputConstants.Type.KEYSYM,
                    InputConstants.KEY_G,
                    CATEGORY
            );

    public CleanAndClearGlassClient(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        context.registerConfig(
                ModConfig.Type.CLIENT,
                CleanAndClearGlassConfig.SPEC,
                "cleanandclearglass-client.toml"
        );

        context.registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new CleanAndClearGlassSettingsScreen(parent))
        );

        modBus.addListener(this::registerKeyMappings);
        modBus.addListener(GlassModelHandler::registerAdditionalModels);
        modBus.addListener(GlassModelHandler::modifyBakingResult);

        MinecraftForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private void registerKeyMappings(
            RegisterKeyMappingsEvent event
    ) {
        event.register(OPEN_SETTINGS);
    }

    private void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();

        while (OPEN_SETTINGS.consumeClick()) {
            if (minecraft.screen == null) {
                minecraft.setScreen(
                        new CleanAndClearGlassSettingsScreen(null)
                );
            }
        }
    }

    public static Component openSettingsKeyMessage() {
        return OPEN_SETTINGS.getTranslatedKeyMessage();
    }
}
