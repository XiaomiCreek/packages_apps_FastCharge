# FastCharge for Redmi 15 4G / POCO M7 4G (`creek`)

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)
[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)](https://www.android.com)
[![Target](https://img.shields.io/badge/Branch-16--qpr2-orange.svg)](https://github.com/XiaomiCreek/packages_apps_FastCharge/tree/16-qpr2)

A privileged `system_ext` application for controlling wired charging speed and **Bypass Charging** on **Xiaomi Redmi 15 4G / POCO M7 4G (`creek`)**, built with a Material Design 3 Expressive (`Theme.SubSettingsBase.Expressive`) interface.

---

## Features

- **Material Design 3 Expressive UI** — Native Settings integration under **Settings → Battery → FastCharge** (`IA_SETTINGS`) with Search indexing (`SettingsSearchIndexablesProvider`).
- **Three Wired Charging Profiles** — **Slow**, **Fast**, and **Super Fast** control via kernel thermal/current limit (`charge_control_limit`).
- **Bypass Charging (`smart_chg`)** — Powers the system directly from the wall adapter (`TOTAL_FCC = 0` via `CHG_NAVIGATION_VOTER`) without charging the battery, reducing heat and battery wear during gaming or heavy loads.
- **Quick Settings Tile** — Instant mode switching and active status feedback right from the Quick Settings panel (`FastChargeTileService`).
- **Persistent State Enforcement** — `BootCompletedReceiver` and `FastChargeService` re-apply your configured state across `BOOT_COMPLETED`, `SCREEN_ON`, `POWER_CONNECTED`, and `BATTERY_CHANGED` events.
- **Self-Contained Init & SEPolicy** — Ships with `init.fastcharge.rc` (including `vendor.all.modules.ready=1` and `dev.bootcomplete=1` late sysfs `chown`/`chmod` hooks for DLKM charger probes) and complete `vendor` / `private` / `public` SELinux rules.

---

## Screenshots

<p align="center">
  <img src="readme_resources/screenshot_1.png" width="220" />
  <img src="readme_resources/screenshot_2.png" width="220" />
  <img src="readme_resources/screenshot_3.png" width="220" />
  <img src="readme_resources/screenshot_4.png" width="220" />
</p>

---

## How It Works

### Wired Charging Modes
FastCharge writes to `/sys/class/power_supply/battery/charge_control_limit` (paused automatically while Bypass Charging is enabled):

| Mode | Value written to `charge_control_limit` | Behavior |
|------|------------------------------------------|----------|
| **Slow** | `12` | Caps charging current for cooler, low-stress charging |
| **Fast** | `9` | Balanced faster charging rate |
| **Super Fast** *(default)* | `0` | Unthrottled adapter/thermal charging limit |

### Bypass Charging (`smart_chg`)
FastCharge checks `/sys/class/power_supply/battery/smart_chg` first and falls back to `/sys/class/qcom-battery/smart_chg`:

| Action | Value | Kernel Bitmask Effect (`main_chg.ko`) |
|--------|-------|---------------------------------------|
| **Enable Bypass** | `3` (`0x3`) | Sets `en_ret` (bit 0) + `func_type 1` (bit 1, `CHG_NAVIGATION_VOTER`) → `TOTAL_FCC = 0` while USB power-path stays active |
| **Disable Bypass** | `2` (`0x2`) | Clears `CHG_NAVIGATION_VOTER` (`func_type 1`) |
| **Status Readback** | `(val & 0x2) != 0` | `smart_chg` `show()` reports the active `func_type` bitmask in decimal (`bit 1 = 0x2`) |

---

## Usage

### Settings App
1. Open **Settings → Battery → FastCharge** (or long-press the Quick Settings tile).
2. Choose **Slow**, **Fast**, or **Super Fast** under **Wired Charging Mode**.
3. Toggle **Battery Bypass** under **Power Bypass** to route power directly from the charger. While Bypass is enabled, **Wired Charging Mode** is paused.

### Quick Settings Tile
1. Pull down Quick Settings, tap **Edit**, and add **Wired Charging Mode** / **FastCharge**.
2. Tap the tile to cycle states:
   - **With Bypass supported:** `Slow → Fast → Super Fast → Bypass → Slow`
   - **Without Bypass node:** `Slow → Fast → Super Fast → Slow`

---

## ROM & Device Tree Integration

### 1. Clone the Repository
```bash
git clone -b 16-qpr2 https://github.com/XiaomiCreek/packages_apps_FastCharge.git packages/apps/FastCharge
```

### 2. Inherit in `device.mk`
```makefile
# FastCharge
$(call inherit-product, packages/apps/FastCharge/fastcharge.mk)
```
`fastcharge.mk` automatically pulls in:
- `FastCharge` (`system_ext` privileged app + `privapp_whitelist_com.android.fastcharge.xml`)
- `init.fastcharge.rc` (`system_ext/etc/init/init.fastcharge.rc`)
- `packages/apps/FastCharge/sepolicy/SEPolicy.mk` (`vendor`, `private`, and `public` SELinux policy dirs)

### 3. Device Tree Requirements
Ensure your device tree:
1. Labels `/sys/class/power_supply/battery/*` (and `/sys/class/qcom-battery/*` if used) as `vendor_sysfs_battery_supply` in `genfs_contexts` / `file_contexts` so `fastcharge_app` can read and write the nodes cleanly.
2. Uses a `creek`-compatible Xiaomi kernel/DLKM stack (`main_chg.ko` / `qti_battery_charger`) exposing `charge_control_limit` and `smart_chg`.

> **Note:** On generic GKI kernels without Xiaomi `creek` charging drivers/DLKMs, the sysfs nodes may be absent or ignored by hardware.

---

## Architecture Overview

```text
packages/apps/FastCharge/
├── Android.bp                    # Privileged system_ext app + privapp-permissions whitelist
├── AndroidManifest.xml           # sharedUserId="android.uid.system", IA_SETTINGS, QS tile, search provider
├── fastcharge.mk                 # Product packages + SEPolicy.mk inclusion
├── init/init.fastcharge.rc       # chown/chmod sysfs nodes at boot, vendor.all.modules.ready=1, dev.bootcomplete=1
├── permissions/                  # privapp_whitelist_com.android.fastcharge.xml
├── sepolicy/                     # vendor / private / public SELinux policies (fastcharge_app domain)
├── res/                          # Material 3 layouts, vector icon, illustration, strings, arrays
└── src/com/android/fastcharge/
    ├── FastChargeConfig.java     # Sysfs paths, smart_chg bitmask logic, SharedPreferences, state enforcement
    ├── FastChargeService.java    # Persistent service listening for screen/power/battery broadcasts
    ├── FastChargeFragment.java   # Settings UI controller
    ├── FastChargeTileService.java# Quick Settings tile controller
    └── BootCompletedReceiver.java# Restores saved state & starts service on boot
```

---

## Credits

- **Original Developer:** Liekoo
- **Original Concept:** [Peridot FastCharge](https://github.com/peridot-hyperos-2/packages_apps_FastCharge) (special thanks to **@kenway214**)
- **Adapted & Maintained for `creek`:** [nuruszama](https://github.com/nuruszama) ([XiaomiCreek](https://github.com/XiaomiCreek))
