package lidwinae.clean.and.clear.glass.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

public final class CleanAndClearGlassSettingsScreen extends Screen {
    private final Screen parent;
    private boolean enabled = CleanAndClearGlassConfig.enabled();
    private CleanAndClearGlassConfig.GlassStyle style = CleanAndClearGlassConfig.glassStyle();
    private Button styleButton;

    public CleanAndClearGlassSettingsScreen(Screen parent) {
        super(new TranslationTextComponent("screen.cleanandclearglass.settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2;
        int y = height / 2;
        addButton(new Button(x - 100, y - 42, 200, 20, enabledMessage(), button -> {
            enabled = !enabled;
            button.setMessage(enabledMessage());
            styleButton.active = enabled;
        }));
        styleButton = addButton(new Button(x - 100, y - 18, 200, 20, styleMessage(), button -> {
            style = style.next();
            button.setMessage(styleMessage());
        }));
        styleButton.active = enabled;
        addButton(new Button(x - 100, y + 62, 98, 20,
                new TranslationTextComponent("button.cleanandclearglass.apply_reload"), button -> applySettings()));
        addButton(new Button(x + 2, y + 62, 98, 20,
                new TranslationTextComponent("gui.cancel"), button -> onClose()));
    }

    private ITextComponent enabledMessage() {
        return new TranslationTextComponent("option.cleanandclearglass.enabled", new TranslationTextComponent(
                enabled ? "option.cleanandclearglass.enabled.on" : "option.cleanandclearglass.enabled.off"));
    }

    private ITextComponent styleMessage() {
        return new TranslationTextComponent("option.cleanandclearglass.glass",
                new TranslationTextComponent(style.translationKey()));
    }

    private void applySettings() {
        CleanAndClearGlassConfig.ENABLED.set(enabled);
        CleanAndClearGlassConfig.GLASS_STYLE.set(style);
        CleanAndClearGlassConfig.SPEC.save();
        if (minecraft != null) {
            minecraft.setScreen(parent);
            minecraft.reloadResourcePacks();
        }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTick) {
        renderBackground(matrices);
        fill(matrices, 0, 0, width, height, 0x70000000);
        int x = width / 2;
        int y = height / 2;
        drawCenteredString(matrices, font, title, x, y - 72, 0xFFFFFF);
        drawCenteredString(matrices, font, new TranslationTextComponent("option.cleanandclearglass.key_bind",
                CleanAndClearGlassClient.openSettingsKeyMessage()), x, y + 15, 0xFFFFFF);
        drawCenteredString(matrices, font, new TranslationTextComponent("option.cleanandclearglass.change_key_in_controls"),
                x, y + 29, 0xCCCCCC);
        super.render(matrices, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }
}
