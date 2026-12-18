package lidwinae.clean.and.clear.glass.client;

import net.minecraftforge.common.ForgeConfigSpec;

public final class CleanAndClearGlassConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Enables Clean and Clear Glass rendering.")
            .define("enabled", true);
    public static final ForgeConfigSpec.EnumValue<GlassStyle> GLASS_STYLE = BUILDER
            .comment("Rendering style used for regular glass.")
            .defineEnum("glassStyle", GlassStyle.CLEAR);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private CleanAndClearGlassConfig() {}

    public static boolean enabled() { return !SPEC.isLoaded() || ENABLED.get(); }
    public static GlassStyle glassStyle() { return SPEC.isLoaded() ? GLASS_STYLE.get() : GlassStyle.CLEAR; }

    public enum GlassStyle {
        CLEAR("option.cleanandclearglass.glass.clear"),
        SUBTLE("option.cleanandclearglass.glass.subtle");

        private final String translationKey;
        GlassStyle(String translationKey) { this.translationKey = translationKey; }
        public String translationKey() { return translationKey; }
        public GlassStyle next() { return this == CLEAR ? SUBTLE : CLEAR; }
    }
}
