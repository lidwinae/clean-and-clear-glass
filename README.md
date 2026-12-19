# Clean and Clear Glass - Forge 1.16.5

A standalone client-side mod that provides clean, clear, and connected rendering for vanilla glass blocks and glass panes.

Use Alt + G or the Config button in the Mods screen to enable or disable C&CG and select Clear or Subtle regular glass. All 16 stained glass colors are supported. Tinted glass is not available in Minecraft 1.16.5.

## How it works

The mod uses Forge's model data API to check neighboring glass, cache connected quads, and draw them through the normal chunk renderer. When enabled, C&CG installs its own glass models after other mods finish baking. The optional OptiFine G8 CTM hook prevents its connected textures from modifying C&CG-generated quads. Other blocks keep their own models; disabling C&CG restores normal resource-pack and mod behavior after reloading.

The render-layer hook preserves the vanilla glass layers even if another CTM mod registers a different layer for those blocks.

With optional Rubidium 0.2.13 or Embeddium 0.3.18, C&CG uses a separate camera-sorted pass for stained glass blocks and panes. Regular glass stays in the chunk renderer. With Oculus 1.4.8, the same stained glass quads also participate in translucent shadows when the shader pack enables them. Other blocks retain the renderer's normal behavior, and C&CG does not change its video settings. Unsupported renderer versions use the normal model path.

No new blocks or gameplay changes are introduced. OptiFine, CTM, and other rendering mods are not required. Compatibility with optional rendering mods and shaders requires in-game testing.

## Development

- Minecraft 1.16.5, Forge 36.2.42, official mappings.
- Java 8 runtime and compilation target; Gradle runs on Java 25.
- `gradlew runClient` to test; `gradlew build` to build.
- Use the JAR without the `-unobfuscated` suffix for release.

Licensed under the [Lidwinae Mod License v1.0](LICENSE.md).
