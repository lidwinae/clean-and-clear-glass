# Clean and Clear Glass - NeoForge 26.1.x

Clean and Clear Glass is a standalone client-side NeoForge mod that provides clean, clear, and connected rendering for vanilla glass blocks and glass panes.

## How it works

The mod replaces the baked client-side geometry of vanilla glass while keeping the original vanilla blocks and items.

Matching glass blocks hide connected internal borders. Glass panes use connection-aware geometry, vertical seam handling, endpoint caps, and visible T/cross intersections.

Regular glass provides Clear and Subtle styles. Tinted glass provides Subtle, Visible, and Clear styles.

Tinted glass surfaces meet their borders on the same plane to eliminate thin transparent lines at inside corners.

Item models are selected conditionally. When Clean and Clear Glass is disabled, vanilla item and block rendering is restored.

The shared standalone item model supports both NeoForge's original baking method used in 26.1 and the updated method used in 26.1.1 and 26.1.2. The same JAR targets all three Minecraft versions.

## Requirements

- Minecraft 26.1, 26.1.1, or 26.1.2
- NeoForge for the corresponding Minecraft version (26.1.0.19-beta or newer within the 26.1 series)
- Java 25
