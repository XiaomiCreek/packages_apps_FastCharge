# FastCharge for Redmi 15 4G / POCO M7 4G (creek)

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)
[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)](https://www.android.com)
[![API](https://img.shields.io/badge/API-36%2B-brightgreen.svg)](https://android-arsenal.com/api?level=36)

A modern Android system app for controlling charging speeds and **Bypass Charging** on the Xiaomi Redmi 15 4G / POCO M7 4G (`creek`) with a Material Expressive design.

## Overview

FastCharge provides a clean interface to manage your device's charging speed through three distinct modes plus Bypass Charging. Built with Material Design 3 Expressive theming, it integrates directly into **Android Settings** and **Quick Settings** tiles.

## Features

- 🎨 **Material Expressive Design** - Modern UI following Material Design 3 guidelines
- ⚡ **Three Charging Modes** - Slow, Fast, and Super Fast charging via `charge_control_limit`
- 🔌 **Bypass Charging** - Pause battery charging (`smart_chg` / `input_suspend`) while keeping the device powered from the charger to reduce heat and battery wear
- 🎯 **Quick Settings Tile** - Easy access directly from the notification shade
- 🔁 **Boot Persistence** - Restores saved charging rules via `init.fastcharge.rc`

## Integration

### 1. Clone the Repository

```bash
git clone -b 16-qpr2 https://github.com/XiaomiCreek/packages_apps_FastCharge.git packages/apps/FastCharge
```

### 2. Add to Device Makefile

Add the following line to your device's `device.mk`:

```makefile
# FastCharge
$(call inherit-product, packages/apps/FastCharge/fastcharge.mk)
```

*(Ensure `init.fastcharge.rc` is included via `fastcharge.mk` or `PRODUCT_PACKAGES` and that your device `sepolicy` grants read/write access to the charging sysfs nodes.)*

### 3. Build ROM

```bash
# Build the entire ROM
m evolution   # or m bacon
```

## Screenshots

<p align="center">
  <img src="readme_resources/screenshot_1.png" width="250" />
  <img src="readme_resources/screenshot_2.png" width="250" />
  <img src="readme_resources/screenshot_3.png" width="250" />
  <img src="readme_resources/screenshot_4.png" width="250" />
</p>

## Charging Modes

| Mode | `charge_control_limit` |
|------|------------------------|
| **0 - Slow** | `12` |
| **1 - Fast** | `9` |
| **2 - Super Fast** | `0` |

**How It Works:**  
This implementation uses the exposed `charge_control_limit` kernel node to limit charging speeds (since full low-level charging control is handled inside the Xiaomi kernel drivers). Bypass Charging controls power input using the `smart_chg` / `input_suspend` sysfs interface.

> **Note:** On builds running a common/generic GKI `5.15` kernel without Xiaomi `creek`-specific charging drivers or DLKM modules, toggling charging modes or Bypass Charging may have no hardware effect until the device-specific kernel is integrated.

## Usage

### Settings App
1. Open **Settings** → **Battery**
2. Tap **Fast Charge**
3. Select your preferred charging mode or toggle **Bypass Charging**
4. The illustration updates to reflect your choice

### Quick Settings Tile
1. Pull down the notification shade
2. Edit tiles and add **Fast Charge**
3. Tap the tile to cycle through modes:
   - **Slow → Fast → Super Fast → Slow**

## Credits

- **Original Developer**: Liekoo
- **Adapted to Creek**: nuruszama
- **Maintained for `creek`**: XiaomiCreek (Redmi 15 4G / POCO M7 4G)
- **Original Concept**: [Peridot FastCharge](https://github.com/peridot-hyperos-2/packages_apps_FastCharge)
- Special thanks to **@kenway214** for the original concept
- **Inspiration**: Xiaomi TurboCharging implementation
- **Design**: Material Design 3 Expressive theme

## Contributing

Contributions are welcome! Feel free to submit pull requests or open issues for bugs and feature requests.

---

**Adapted specifically ⚡ for Redmi 15 4G / POCO M7 4G (`creek`)**
