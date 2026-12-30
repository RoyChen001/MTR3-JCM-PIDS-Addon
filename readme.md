# MTR3-JCM-PIDS-Addon

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Minecraft](https://img.shields.io/badge/Minecraft-1.20%20%7C%201.20.1-green.svg)
![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%26%20Forge-orange.svg)

An **unofficial** third-party PIDS scripting & component addon (Mod ID: `jspids`, merged Fabric + Forge JAR) that brings **JCM 2.x (MTR 4)** style JavaScript and JSON-component PIDS to **Minecraft 1.20 / 1.20.1 (MTR 3.x)**.

> **Disclaimer**: This is an unofficial community addon and is **not** affiliated with or endorsed by JCM, YJCM, or YMTR authors. The distributed JAR contains **no** classes or proprietary assets from YJCM or YMTR; all runtime integration uses clean compile-time stubs and Mixins targeting the MIT-licensed JCM core APIs.

面向 **MTR 3.x（Minecraft 1.20 / 1.20.1）** 的**非官方**第三方 PIDS 脚本与组件扩展模组（Mod ID: `jspids`，Fabric / Forge 双端合并 JAR），将 **JCM 2.x（MTR 4）** 的 JavaScript 脚本型与 JSON 组件化 PIDS 体系带入 MTR 3 环境。

> **免责声明**：本模组为非官方社区扩展，与 JCM、YJCM、YMTR 作者无隶属关系。发布包**不包含**任何 YJCM 或 YMTR 的 `.class` 文件或专有资源，运行时仅通过最小化编译期存根与 Mixin 挂载 JCM 原版（MIT）接口。

---

## Requirements / 环境与依赖

| Dependency / 依赖 | Type / 类型 | Notes / 说明 |
| --- | --- | --- |
| Minecraft `1.20` / `1.20.1` | Required | — |
| Fabric Loader **or** Forge | Required | Merged JAR supports both Fabric and Forge (`>=46` for Forge) |
| Architectury API `>= 9` | Required | Cross-loader runtime |
| Fabric API | Required (Fabric) | — |
| Yomi's Minecraft Transit Railway (`mtr`) | Required | MTR 3.x runtime |
| Yomi's Joban Client Mod (`jsblock`) | Required | JCM 1.2.x base blocks & preset registry |
| Mod Menu | Optional (Fabric) | In-game config screen |
| `MTR3-Line-and-Station-Data` | Optional | Pass-through `StationData` / `LineData` globals for PIDS scripts |

---

## Features / 核心功能

### 1. JCM 2.x JavaScript PIDS Scripting / 脚本型 PIDS
- Loads `scriptFiles`, `scriptTexts`, and `scriptInput` (`SCRIPT_INPUT`) from `assets/jsblock/joban_custom_resources.json`.
- Compatible with mainstream third-party JCM 2.x PIDS packs (tested with `HKL-LCD-PIDS`, `HKL-Split-Flap-Display`, `JPN_PIDS_HKL_IKST`, `JREAST_zairai_lcd_pids`, `JRWest_Style_LED_PIDS`, `JR_Hokkaido_like_PIDS`, `Kintetsu_Pids`, etc.).
- Bundles JCM 2.x helper scripts and textures (`assets/jsblock/scripts/pids_util.js`, `builtin/pids_1a.js`, `assets/jsblock/textures/block/pids/*`).
- Runs scripts asynchronously on a background thread using immutable frame snapshots (`PIDSWrapper`), replaying recorded draw calls on the render thread with configurable Rhino class-access sandboxing.

### 2. JSON Component Layouts & Built-in Presets / JSON 组件化与内置预设
- Supports **11 declarative components**:
  `station_name`, `platform_text`, `arrival_destination`, `arrival_eta`, `arrival_car`, `clock`, `weather_icon`, `weather_text`, `custom_text`, `custom_texture`, `cycle`.
- Includes **6 built-in presets** aligned with JCM 2.3:
  `rv_pids`, `door_cls_psd`, `door_cls_apg`, `door_cls_train`, `lcd_pids`, `pids_1a` (overridable by resource packs with the same `id`).

### 3. New Blocks & Tools / 新增方块与工具
- **PIDS Projector (`jspids:pids_projector`)**: Right-click with an MTR brush to configure 3D projection (`offset X/Y/Z`, `rotate X/Y/Z`, `scale`), platform filter, custom messages, hidden rows, and auto-switch presets.
- **PIDS Config Tool (`jspids:pids_config_tool`)**: Left-click any PIDS to copy settings (safe in Creative mode); right-click another PIDS to paste.

### 4. Visual & UX Enhancements / 视觉与交互增强
- **AmberUI Config Screens** for RV PIDS, LCD PIDS, and PIDS 1A (with a toggle to fall back to the legacy UI).
- **AutoSwitch**: Automatically switch presets before arrival or departure/door-closing.
- **Whole-Screen LED Pixelation**: Supports `square` and `circle` dot shapes, configurable globally, per preset JSON, or via client config.
- **Script Diagnostics**: Optional debug overlay (`ScriptDebugOverlay`), chat error notifications, and safe Rhino class shutter.

### 5. Optional `MTR3-Line-and-Station-Data` Pass-Through / 可选数据桥接
When **MTR3-Line-and-Station-Data** is installed, `DataModBridge` exposes two read-only globals directly to Rhino scripts without caching or transforming any data (when absent, stub objects returning `isAvailable() == false` and `version() == 0` are bound):
- `StationData`: `isAvailable()`, `version()`, `station(stationId)`, `numberings(stationId, lineId)`, `allStations()`
- `LineData`: `isAvailable()`, `version()`, `line(lineId)`, `lineForRoute(routeId)`, `serviceForRoute(routeId)`, `allLines()`

```javascript
if (StationData.isAvailable()) {
    const st = StationData.station(stationId);
    const nums = StationData.numberings(stationId, lineId);
}
if (LineData.isAvailable()) {
    const line = LineData.lineForRoute(routeId);
    const svc = LineData.serviceForRoute(routeId);
}
```

---

## Client Configuration / 客户端配置

Saved at `config/jspids.json`, editable in-game via **Mod Menu (Fabric)** or **Mods → Config (Forge)**:

| Key | Description / 说明 |
| --- | --- |
| `renderDisabled` | Disable extended PIDS rendering globally / 全局关闭扩展 PIDS 渲染 |
| `scriptErrorNotifications` | Show script errors in chat (default `true`) / 聊天栏显示脚本错误 |
| `scriptDebugMode` | Show `ScriptDebugOverlay` (default `false`) / 显示脚本调试浮层 |
| `skipScriptParsing` | Disable script parsing and execution (default `false`) / 禁用脚本解析与执行 |
| `scriptRestrictionsDisabled` | Disable Rhino class sandbox (default `false`; **unsafe for untrusted packs**) / 关闭脚本沙箱 |
| `scriptShowLogSource` | Show script source location in logs / 日志中显示脚本来源 |
| `legacyConfigUi` | Use legacy PIDS config screens / 使用旧版配置界面 |
| `pixelShapeDefault` / `pixelShapeByPreset` / `pixelScaleByPreset` / `pixelResolutionByPreset` / `pixelDotsByPreset` | Global or per-preset LED pixelation overrides / 像素点阵参数覆盖 |

---

## Architecture / 架构概要

- **Common + Fabric + Forge + Forgix merged JAR**:
  - `common` (`com.jspids.*`): Loader-agnostic script engine, JSON component parser/renderer, AmberUI, pixelation, projector, and `YjcmBridge`.
  - `fabric` / `forge`: Minimal compile-time stubs (`src/yjcmStub`), platform bridges, and Mixins targeting JCM's core classes (`JobanCustomResources`, `PIDSPreset`, `RenderPIDSBase`, `RenderRVPIDS`, `RenderLCDPIDS`, `PIDS1ATileEntity`, `BlockPIDSBaseHorizontal`, `PacketClient`) with independent Mixin refmaps.
- **Script Engine (`com.jspids.script.*`)**:
  - Embedded **Mozilla Rhino `1.7.15`** relocated to `com.jspids.lib.org.mozilla.*` with `ImporterTopLevel`, `ScriptClassShutter` sandbox, `ScriptPaths` traversal protection, and `Synchronizer` compatibility alias.
  - Exposes `Text`, `Texture`, `Rectangle`/`Rect`, `QuadDrawCall`, `GraphicsTexture`, `Matrices`, `Vector3f`, `pids`, `MTRClientData`, `MinecraftClient`, `StationData`, `LineData`, `SCRIPT_INPUT`, `Resources`, `TextUtil`, `Timing`, `StateTracker`, `CycleTracker`, `RateLimit`, `BackgroundWorker`, `TickableSoundInstance`, `Networking`, `Files`, `include`, `console`, `print`.
- **Headless Verification**: `tools/build-and-verify.ps1` and `tools/run-pids-check.ps1` verify the merged JAR, Mixin targets, relocated Rhino, `StationData` bridge, and external PIDS packs without launching Minecraft.

---

## Build from Source / 从源码构建

```bash
./gradlew clean build
```

The merged Fabric + Forge JAR is written to `build/MTR3-JCM-PIDS-Addon-<mc>-<version>.jar`.
GitHub Actions automatically builds, verifies `META-INF` license files, and publishes releases to [Releases](https://github.com/RoyChen001/MTR3-JCM-PIDS-Addon/releases).

---

## License & Third-Party Notices / 开源协议与致谢

- This project is licensed under the **MIT License** — see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
  - Copyright (c) 2026 AmberFrost, StrikeSNC, AozoraSky
  - Copyright (c) 2026 RoyChen001
- **Joban Client Mod (JCM) 2.x** (MIT License): PIDS scripting API design, JSON component system, AmberUI layout concepts, and bundled `assets/jsblock/` helper scripts & textures.
- **Mozilla Rhino `1.7.15`** (MPL-2.0, <https://github.com/mozilla/rhino>): Bundled and relocated to `com.jspids.lib.org.mozilla.*`. Rhino remains governed by **MPL-2.0** and is not relicensed under MIT.
- **Runtime Dependencies (Not Bundled)**: Yomi's Minecraft Transit Railway (YMTR) and Yomi's Joban Client Mod (YJCM) are required at runtime; **no** YMTR or YJCM classes are included in this JAR.

---

## AI-Assisted Development Notice / AI 辅助开发声明

AI-assisted tools were used during the development, debugging, refactoring, and documentation of this project.
本项目在开发、问题排查、代码修改及文档编写过程中使用了 AI 辅助工具。
