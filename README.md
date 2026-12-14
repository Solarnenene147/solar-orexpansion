<div align="center">

<img src="docs/assets/banner.svg" alt="OrExpansion" width="100%"/>

<br/>

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A?style=for-the-badge)
![Forge](https://img.shields.io/badge/Forge-47.x-DFA86A?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-In%20Development-f59e0b?style=for-the-badge)

**A Minecraft mod that expands vanilla equipment progression through material fusion,<br/>introducing new alloys, weapons, and armor.**

</div>

<img src="docs/assets/divider.svg" width="100%" alt=""/>

## ✨ Overview

OrExpansion introduces a new way to progress beyond vanilla materials: combine different ingots and resources into entirely new materials.

At the heart of the mod is the **Ore Fusioner**, a specialized machine that fuses two materials together to create unique alloys, each with its own properties and progression tier.

> _Explore new materials. Discover new possibilities. Expand your progression._

<img src="docs/assets/divider.svg" width="100%" alt=""/>

## 📊 Development Progress

<!-- To update: edit PROGRESS in docs/generate_assets.py, then run: python docs/generate_assets.py -->

<div align="center">

<img src="docs/assets/progress-overall.svg" alt="Overall progress" width="720"/>
<img src="docs/assets/progress-ores.svg" alt="Ores 36/36" width="720"/>
<img src="docs/assets/progress-weapons.svg" alt="Weapons 1/36" width="720"/>
<img src="docs/assets/progress-armor.svg" alt="Armor 0/36" width="720"/>

</div>

<img src="docs/assets/divider.svg" width="100%" alt=""/>

## 🌟 Features

<table>
<tr>
<td align="center" width="33%" valign="top">

### 🔥 Ore Fusioner

A dedicated machine that fuses two different ingots into a brand-new alloy.

Powered by **lava**, with a **visible lava level** inside the machine.

</td>
<td align="center" width="33%" valign="top">

### ⚗️ Material Fusion

**9 vanilla materials.**<br/>**36 unique alloys.**

Every pair of materials gives a different result, an alternative progression to traditional crafting.

</td>
<td align="center" width="33%" valign="top">

### ⚔️ Custom Equipment

Unique **weapons** and **armor sets**, built on the new alloys.

Material-based properties and distinct progression tiers.

</td>
</tr>
</table>

<img src="docs/assets/divider.svg" width="100%" alt=""/>

## 🧪 Material Fusion

Combine vanilla materials to discover new alloys.

|               |             |                 |                     |                |             |                 |                |                  |
| :-----------: | :---------: | :-------------: | :-----------------: | :------------: | :---------: | :-------------: | :------------: | :--------------: |
| 🟠 **Copper** | ⚪ **Iron** | 🔴 **Redstone** | 🔵 **Lapis Lazuli** | 🟢 **Emerald** | 🟡 **Gold** | 🟣 **Amethyst** | 💎 **Diamond** | ⚫ **Netherite** |

<details>
<summary><b>🔎 View the full fusion matrix (36 alloys)</b></summary>

<br/>

|                  |    🟠 Copper     |    ⚪ Iron     |   🔴 Redstone   |    🔵 Lapis    |   🟢 Emerald    |    🟡 Gold    |  🟣 Amethyst   |   💎 Diamond    |
| :--------------- | :--------------: | :------------: | :-------------: | :------------: | :-------------: | :-----------: | :------------: | :-------------: |
| ⚪ **Iron**      |  **Ferrumite**   |       ·        |        ·        |       ·        |        ·        |       ·       |       ·        |        ·        |
| 🔴 **Redstone**  |   **Voltaite**   | **Magnetite**  |        ·        |       ·        |        ·        |       ·       |       ·        |        ·        |
| 🔵 **Lapis**     |   **Azurite**    | **Cobaltite**  | **Aetherstone** |       ·        |        ·        |       ·       |       ·        |        ·        |
| 🟢 **Emerald**   | **Verdigrisite** | **Malachite**  | **Vitalstone**  | **Shattergem** |        ·        |       ·       |       ·        |        ·        |
| 🟡 **Gold**      |  **Orichalcum**  |  **Electrum**  |  **Sunstone**   | **Celestium**  | **Imperialite** |       ·       |       ·        |        ·        |
| 🟣 **Amethyst**  | **Resonacopper** |  **Crysteel**  |  **Echostone**  | **Voidquartz** |  **Spiritgem**  | **Solarite**  |       ·        |        ·        |
| 💎 **Diamond**   |  **Adamantite**  |  **Mithril**   | **Hyperionite** | **Sapphirite** |  **Prismant**   | **Sunforged** | **Astralite**  |        ·        |
| ⚫ **Netherite** | **Pyrochalcum**  | **Dreadsteel** |  **Magmarite**  | **Abyssalite** |  **Blightite**  | **Chronium**  | **Phantomite** | **Singularium** |

</details>

<img src="docs/assets/divider.svg" width="100%" alt=""/>

## 🛠️ Development

| Component       | Version |
| :-------------- | :------ |
| Minecraft       | 1.20.1  |
| Minecraft Forge | 47.x    |
| Java            | 17      |
| Build System    | Gradle  |

## 📦 Installation

1. Install **Minecraft Forge 1.20.1**.
2. Download the latest OrExpansion release.
3. Place the downloaded `.jar` file into your Minecraft `mods` folder.
4. Launch Minecraft using the Forge profile.

## 🧱 Building from Source

Clone the repository:

```bash
git clone https://github.com/Solarnenene147/solar-orexpansion.git
```

Navigate to the project directory and build:

**Windows**

```powershell
.\gradlew.bat build
```

**Linux / macOS**

```bash
./gradlew build
```

The compiled mod will be available in:

```text
build/libs/
```

## 🤝 Compatibility

- Minecraft 1.20.1
- Minecraft Forge 47.x
- Java 17

Compatibility with other mods is still being tested.

## 🚧 Development Status

OrExpansion is under active development. Features, materials, recipes, and equipment may change between releases.

## 🐞 Issues & Suggestions

Found a bug or have an idea? Feel free to [open an issue](https://github.com/Solarnenene147/solar-orexpansion/issues) on the GitHub repository.

## 👑 Credits

**Developer:** SolartheDev

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<div align="center">

_Explore new materials. Discover new possibilities. Expand your progression._

</div>
