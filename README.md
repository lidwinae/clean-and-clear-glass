<p align="left">
  <a href="https://ko-fi.com/lidwinae">
    <img
      src="https://img.shields.io/badge/Support%20me%20on-Ko--fi-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white"
      alt="Support me on Ko-fi"
    />
  </a>
</p>

# Clean and Clear Glass (C&CG)

<table>
  <tr>
    <td><strong>GitHub Releases</strong></td>
    <td><a href="https://github.com/lidwinae/clean-and-clear-glass/releases">https://github.com/lidwinae/clean-and-clear-glass/releases</a></td>
  </tr>
  <tr>
    <td><strong>CurseForge</strong></td>
    <td><a href="https://www.curseforge.com/minecraft/mc-mods/clean-and-clear-glass">https://www.curseforge.com/minecraft/mc-mods/clean-and-clear-glass</a></td>
  </tr>
  <tr>
    <td><strong>Modrinth</strong></td>
    <td><a href="https://modrinth.com/mod/clean-and-clear-glass">https://modrinth.com/mod/clean-and-clear-glass</a></td>
  </tr>
</table>

Clean and Clear Glass (C&CG) is a client-side Fabric mod for Minecraft Java Edition 26.4. It connects matching glass blocks and panes, removing borders between them while keeping the outer edges visible.

The mod keeps the original vanilla block IDs. It does not add new glass blocks or items.

## Features

- Connected rendering for regular and stained glass blocks and panes, plus tinted glass blocks
- In-game toggle and configurable styles for regular and tinted glass
- No CTM or Continuity required

## Settings

Open the settings screen with:

```text
Alt + G
```

You can rebind `G` in:

```text
Options > Controls > Key Binds
```

Fabric still requires `Alt` with the new key. If you have Mod Menu installed, you can also open the settings from there.

Available styles:

| Glass Type | Styles | Default |
|---|---|---|
| Regular Glass | Clear, Subtle | Clear |
| Tinted Glass | Subtle, Visible, Clear | Subtle |

Regular glass uses the same outer border in both styles. **Subtle** adds two pixels in the middle where four glass blocks meet in a 2×2 square. It also adds pixels to the broad faces of placed glass panes. Regular glass and pane items look the same in both styles.

Tinted Glass changes both its placed block appearance and item appearance to match the selected style.

Applying settings reloads game resources so connected block and pane models can use the selected appearance.

## How It Works

![How Clean and Clear Glass works](docs/images/how-it-works.png)

Clean and Clear Glass wraps Minecraft's baked vanilla glass models on the client side. The renderer checks nearby matching glass, hides connected internal faces, and keeps the visible outer faces, caps, and edge strips.

This version keeps the tinted glass corner fix from 26.3. The glass surface and its border sit on the same plane so they meet without leaving thin see-through lines at inside corners.

When the mod is turned off, the wrapped models are skipped and Minecraft's original block and item models are used.

## Supported Version

- Minecraft Java Edition 26.4
- Fabric Loader 0.20.1 or newer
- Fabric API `0.169.3+26.4` or a newer build for Minecraft 26.4
- Java 25

## Installation

1. Install Fabric Loader for Minecraft 26.4.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) and the C&CG Fabric build for Minecraft 26.4.
3. Put both `.jar` files into your `mods` folder.
4. Launch the game with the Fabric profile.

## License

Clean and Clear Glass is licensed under the **Lidwinae Mod License v1.0**.

See the included [LICENSE.md](LICENSE.md) file or the [canonical license text](https://github.com/lidwinae/lidwinae-mod-license/blob/v1.0/LICENSE.md) for the complete terms.

This license applies to the project's original materials. Minecraft and third-party assets remain subject to the rights of their respective owners.

This project is not an official Minecraft product and is not approved by or associated with Mojang Studios or Microsoft.
