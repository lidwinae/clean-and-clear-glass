# Clean and Clear Glass - Fabric 1.20.1

Clean and Clear Glass is a client-side Fabric mod that gives vanilla glass blocks and glass panes a cleaner, connected appearance without adding or replacing any blocks or items.

This branch is built only for Minecraft 1.20.1.

## Settings

Open the settings screen with `Alt + G`, or through Mod Menu when it is installed.

| Glass Type | Styles | Default |
|---|---|---|
| Regular Glass | Clear, Subtle | Clear |
| Tinted Glass | Subtle, Visible, Clear | Subtle |

Regular Glass keeps the same outer border in both styles. Subtle adds a separate center detail to placed blocks and panes. Tinted Glass changes both its placed appearance and item appearance.

## How It Works

The mod wraps Minecraft's baked vanilla glass models on the client. For placed blocks and panes, it checks adjacent matching glass and renders only the exposed faces, caps, borders, and pane intersections. Internal borders between matching neighbors are hidden while outer borders stay visible.

Without Sodium, connected geometry is emitted through Fabric Renderer API and Indigo. With Sodium 0.5.13, regular glass uses Sodium's chunk renderer, while stained and tinted glass use a camera-sorted pass to avoid the transparency glitches seen from the south and west.

With Iris 1.7.6, stained and tinted glass still use the camera-sorted pass. If the shader pack renders translucent shadows, C&CG also submits the same glass geometry to Iris's shadow pass. Iris is optional. For a development run with Iris 1.7.6 and Sodium 0.5.13, use `./gradlew runClient -PtestIris` and select a shader pack from `run/shaderpacks`.

Tinted glass uses the corner fix from 26.3. The face and its border meet on the same plane to avoid thin see-through lines at inside corners.

The direct Sodium path is also preferred when Indium is installed, so Fabric API with Sodium and Fabric API with Sodium plus Indium use the same C&CG renderer. Indium and Continuity are not required. The integration intentionally targets Sodium 0.5.13 for Minecraft 1.20.1 only; unsupported Sodium versions safely fall back to vanilla block geometry.

Regular Glass Subtle applies its center layer only to the broad visible pane surfaces. Thin sides, endpoint caps, and borders continue to use the regular glass edge texture.

Held and inventory items are selected at render time. When Clean and Clear Glass is disabled, Minecraft's original block and item models are used.

## Requirements

- Minecraft 1.20.1
- Fabric Loader 0.16.10 or newer
- Fabric API 0.92.11+1.20.1 or newer compatible release
- Java 17

## License

Licensed under the [Lidwinae Mod License v1.0](LICENSE).
