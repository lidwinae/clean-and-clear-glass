# Clean and Clear Glass - Forge 1.8.9

A standalone client-side connected rendering mod for vanilla glass blocks and panes, including all 16 stained glass colors. Use Alt + G or the mod configuration screen to toggle the mod or select Clear and Subtle regular glass. Tinted glass is not available in Minecraft 1.8.9.

## How it works

Minecraft 1.8.9 predates Forge's modern ModelData API. A small coremod hook adds the block's position and neighboring states to the normal baked model lookup. Connected geometry is cached and rendered through Minecraft's original renderer. Item models are selected during resource reload; disabling the mod restores vanilla rendering.

An isolated glass pane is rendered as a single central post, matching newer Minecraft versions. Vanilla collision and selection remain unchanged.

While enabled, C&CG installs its own glass block, pane, and item models after other mods finish model baking, then generates connected geometry at render time. Other blocks are untouched; disabling the mod restores the resource-pack and mod models on reload.

OptiFine is optional. For OptiFine 1.8.9 HD U M5, the coremod includes a CTM compatibility hook that leaves C&CG-generated glass quads unchanged; other blocks and the vanilla quads used when C&CG is disabled continue through OptiFine's normal CTM logic. Shader and runtime compatibility should still be tested separately.

## Development

- Forge 11.15.1.2318, Minecraft 1.8.9, MCP stable 22.
- Gradle runs on Java 25; Minecraft and the mod target Java 8.
- `gradlew runClient` to test; `gradlew build` to build.
- Use the JAR without the `-unobfuscated` suffix for release.

Licensed under the [Lidwinae Mod License v1.0](LICENSE.md).
