# Clean and Clear Glass - Forge 1.12.2

A standalone client-side connected rendering mod for vanilla glass blocks and panes, including all 16 stained glass colors. Use Alt + G or the mod configuration screen to toggle the mod or select Clear and Subtle regular glass. Tinted glass is not available in Minecraft 1.12.2.

## How it works

The legacy renderer hook supplies world position and neighboring states to the baked-model geometry. Connected quads are cached and drawn through Minecraft's normal rendering system. Item models are selected during resource reload; disabling the mod restores vanilla models.

OptiFine is optional. The compatibility hook for OptiFine 1.12.2 HD U G5 prevents its CTM from replacing C&CG-generated quads while leaving other blocks and disabled C&CG rendering unaffected. Runtime and shader compatibility require testing.

When enabled, C&CG installs its own glass models after other mods finish baking and uses its own connected geometry during rendering. The optional Chisel CTM layer hook retains the vanilla glass render layer. Non-glass blocks and disabled C&CG preserve other mods' behavior.

## Development

- Forge 14.23.5.2864, Minecraft 1.12.2, MCP stable 39.
- Java 8 runtime and compilation target; Gradle runs on Java 25.
- `gradlew runClient` to test; `gradlew build` to build.
- Use the JAR without the `-unobfuscated` suffix for release.

Licensed under the [Lidwinae Mod License v1.0](LICENSE.md).
