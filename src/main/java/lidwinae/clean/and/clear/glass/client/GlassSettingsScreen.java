package lidwinae.clean.and.clear.glass.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import java.io.IOException;

public final class GlassSettingsScreen extends GuiScreen {
    private final GuiScreen parent;
    private boolean enabled = GlassConfig.enabled();
    private boolean subtle = GlassConfig.subtle();
    private GuiButton enableButton;
    private GuiButton styleButton;

    public GlassSettingsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override public void initGui() {
        int x = width / 2;
        int y = height / 2;
        buttonList.add(enableButton = new GuiButton(0, x - 100, y - 42, 200, 20, enabledLabel()));
        buttonList.add(styleButton = new GuiButton(1, x - 100, y - 18, 200, 20, styleLabel()));
        buttonList.add(new GuiButton(2, x - 100, y + 62, 98, 20, I18n.format("button.cleanandclearglass.apply")));
        buttonList.add(new GuiButton(3, x + 2, y + 62, 98, 20, I18n.format("gui.cancel")));
        styleButton.enabled = enabled;
    }

    private String enabledLabel() {
        return I18n.format("option.cleanandclearglass.enabled",
                I18n.format(enabled ? "option.cleanandclearglass.on" : "option.cleanandclearglass.off"));
    }

    private String styleLabel() {
        return I18n.format("option.cleanandclearglass.glass",
                I18n.format(subtle ? "option.cleanandclearglass.subtle" : "option.cleanandclearglass.clear"));
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 0:
                enabled = !enabled;
                enableButton.displayString = enabledLabel();
                styleButton.enabled = enabled;
                break;
            case 1:
                subtle = !subtle;
                styleButton.displayString = styleLabel();
                break;
            case 2:
                GlassConfig.save(enabled, subtle);
                mc.displayGuiScreen(parent);
                mc.refreshResources();
                break;
            case 3:
                mc.displayGuiScreen(parent);
                break;
            default:
                break;
        }
    }

    @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) mc.displayGuiScreen(parent);
        else super.keyTyped(typedChar, keyCode);
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(0, 0, width, height, 0x70000000);
        int y = height / 2;
        drawCenteredString(fontRendererObj, I18n.format("screen.cleanandclearglass.settings"), width / 2, y - 72, 0xFFFFFF);
        drawCenteredString(fontRendererObj, I18n.format("option.cleanandclearglass.key", GlassClient.shortcut()), width / 2, y + 15, 0xFFFFFF);
        drawCenteredString(fontRendererObj, I18n.format("option.cleanandclearglass.controls"), width / 2, y + 29, 0xCCCCCC);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
