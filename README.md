# Clean and Clear Glass - Forge 1.20.1

Clean and Clear Glass is a standalone client-side mod for Minecraft Forge 1.20.1. It connects matching vanilla glass blocks and panes while keeping their outer borders visible.

Open the settings with Alt + G or the Config button in the Mods screen. Regular glass offers Clear and Subtle styles; tinted glass offers Subtle, Visible, and Clear. When the mod is OFF, Minecraft uses its original block and item models.

## How it works

The mod uses Forge's model data API to check neighboring glass, cache quads by connection state, and draw them through Minecraft's normal chunk renderer. Tinted glass surfaces meet their borders on the same plane to prevent thin transparent lines at inside corners. Item models are selected during resource reload.

While enabled, C&CG installs its own vanilla glass models after other mods finish baking. The optional OptiFine I6 CTM hook also skips C&CG-generated quads. Other blocks retain their own connected textures, and disabling C&CG restores the normal resource-pack and mod behavior. Compatibility with individual CTM mods and OptiFine still requires in-game testing.

C&CG's glass models also keep the original vanilla cutout and translucent render layers independent of other model modifiers.

No custom blocks or gameplay changes are introduced. Fabric API, Indium, and Continuity are not required. Compatibility with optional rendering mods and shader packs must be tested separately.

## Development

- Minecraft 1.20.1, Forge 47.4.29
- Java 17 runtime and compilation target
- `gradlew runClient` to test, `gradlew build` to build

Optional local testing flags: `-PtestMesa`, `-PtestEmbeddium`, and `-PtestOculus` (includes Embeddium). These require locally prepared test files under the ignored `run/mesa-test` directory and are not needed to build or use the mod.

The distributable JAR is the renamed artifact without the `-unobfuscated` suffix.

Licensed under the [Lidwinae Mod License v1.0](LICENSE.md).
