# MTR3-JCM-PIDS-Addon

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Minecraft](https://img.shields.io/badge/Minecraft-1.20%20%7C%201.20.1-green.svg)
![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%26%20Forge-orange.svg)

面向 **MTR 3.x（Minecraft 1.20 / 1.20.1）** 的**非官方**第三方 PIDS 脚本与组件扩展模组（Mod ID: `jspids`，Fabric / Forge 双端合并 JAR），将 **JCM 2.x（MTR 4）** 的 JavaScript 脚本型与 JSON 组件化 PIDS 体系带入 MTR 3 环境，并扩展了全屏 LED 像素点阵化渲染、PIDS 投影仪、快捷配置工具、到站/发车自动切换预设，以及对 **MTR3-Line-and-Station-Data**（`StationData` / `LineData`）的只读透传集成。

> **免责声明**：本模组为非官方社区扩展，与上游 JCM 或 MTR 作者无隶属关系。发布包**不包含**任何上游模组的 `.class` 文件或专有资源，运行时仅通过最小化编译期存根与 Mixin 挂载 JCM 核心（MIT）接口。

---

## 环境与依赖

| 依赖 | 类型 | 说明 |
| --- | --- | --- |
| Minecraft `1.20` / `1.20.1` | 必需 | — |
| Fabric Loader **或** Forge | 必需 | 合并 JAR 同时支持 Fabric 与 Forge（Forge 需 `>= 46`） |
| Architectury API `>= 9` | 必需 | 跨加载器运行库 |
| Fabric API | 必需（Fabric） | — |
| Minecraft Transit Railway (`mtr`) | 必需 | MTR 3.x 运行环境 |
| Joban Client Mod (`jsblock`) | 必需 | JCM 1.2.x 基础方块与预设注册体系 |
| Mod Menu | 可选（Fabric） | 游戏内配置界面入口 |
| `MTR3-Line-and-Station-Data` | 可选 | 向 PIDS 脚本透传 `StationData` / `LineData` 只读全局对象 |

---

## 核心功能

### 1. 兼容 JCM 2.x JavaScript 脚本型 PIDS
- 支持加载资源包 `assets/jsblock/joban_custom_resources.json` 中的 `scriptFiles`、`scriptTexts` 与 `scriptInput`（注入为全局 `SCRIPT_INPUT`）。
- 兼容主流第三方 JCM 2.x PIDS 扩展包（已测试 `HKL-LCD-PIDS`、`HKL-Split-Flap-Display`、`JPN_PIDS_HKL_IKST`、`JREAST_zairai_lcd_pids`、`JRWest_Style_LED_PIDS`、`JR_Hokkaido_like_PIDS`、`Kintetsu_Pids` 等）。
- 内置补全 JCM 2.x 常用辅助脚本与贴图资源（`assets/jsblock/scripts/pids_util.js`、`builtin/pids_1a.js` 及 `assets/jsblock/textures/block/pids/*`）。
- 脚本在独立后台线程异步执行，基于渲染线程构造的不可变帧快照（`PIDSWrapper`）录制绘制调用并在渲染线程回放，配备可开关的 Rhino 类访问沙箱。

### 2. 兼容 JCM 2.x JSON 组件化与内置预设
- 支持声明式 JSON 组件化布局，共实现 **11 种组件**：
  `station_name`、`platform_text`、`arrival_destination`、`arrival_eta`、`arrival_car`、`clock`、`weather_icon`、`weather_text`、`custom_text`、`custom_texture`、`cycle`。
- 内置 **6 个**与 JCM 2.3 对齐的基础预设：
  `rv_pids`、`door_cls_psd`、`door_cls_apg`、`door_cls_train`、`lcd_pids`、`pids_1a`（高优先级资源包可通过同名 `id` 覆盖）。

### 3. 新增实用方块与工具
- **乘客资讯显示屏投影仪（`jspids:pids_projector`）**：独立单格方块，使用 MTR 刷子右键打开配置界面，可将任意 PIDS 预设自由投影至三维空间，支持配置三轴位移（`offset X/Y/Z`）、三轴旋转（`rotate X/Y/Z`）、缩放比例（`scale`）、月台筛选、自定义信息、隐藏行与自动切换预设。
- **PIDS 快捷配置工具（`jspids:pids_config_tool`）**：左键任意 PIDS 复制配置（创造模式下不会破坏方块），右键另一 PIDS 一键粘贴配置。

### 4. 视觉与交互增强
- **AmberUI 配置界面**：为 RV PIDS、LCD PIDS 与 PIDS 1A 提供全新配置界面（也可在设置中切回旧版界面）。
- **到站 / 发车自动切换预设（AutoSwitch）**：分别支持按「到站前倒计时 + 持续时间」与「关门前倒计时 + 持续时间 / 持续至列车关门」自动切换显示预设。
- **全屏 LED 像素点阵化渲染**：支持 `square`（方形像素）与 `circle`（圆形 LED 灯珠），可在资源包全局、单预设 JSON 或客户端配置中指定分辨率/缩放。
- **脚本调试与安全防护**：内置脚本调试浮层（`ScriptDebugOverlay`）、聊天栏脚本错误通知与可开关的 Rhino 类访问沙箱。

### 5. 可选透传 `MTR3-Line-and-Station-Data`
当模组环境中同时安装 **MTR3-Line-and-Station-Data** 时，`DataModBridge` 仅按运行时加载器前缀将以下两个只读全局对象原样透传给 Rhino 脚本；本模组自身**不读取、不缓存、不整合**任何车站或线路数据。未安装时自动绑定仅含 `isAvailable() == false` 与 `version() == 0` 的空壳对象。

- **`StationData`**：`isAvailable()`、`version()`、`station(stationId)`、`numberings(stationId, lineId)`、`allStations()`
- **`LineData`**：`isAvailable()`、`version()`、`line(lineId)`、`lineForRoute(routeId)`、`serviceForRoute(routeId)`、`allLines()`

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

## 客户端配置

客户端配置保存在游戏目录的 `config/jspids.json`，可通过 **Mod Menu（Fabric）** 或 **模组列表 → 配置（Forge）** 在游戏内调整：

| 配置项 | 说明 |
| --- | --- |
| `renderDisabled` | 全局关闭扩展 PIDS 渲染 |
| `scriptErrorNotifications` | 是否在聊天栏提示 PIDS 脚本错误（默认 `true`） |
| `scriptDebugMode` | 是否显示脚本调试浮层（默认 `false`） |
| `skipScriptParsing` | 禁用脚本解析与执行（默认 `false`） |
| `scriptRestrictionsDisabled` | 关闭 Rhino 脚本类沙箱限制（默认 `false`，**开启前会弹出安全警告，不建议对不受信任资源包开启**） |
| `scriptShowLogSource` | 在日志中显示脚本来源位置 |
| `legacyConfigUi` | 回退使用旧版配置界面 |
| `pixelShapeDefault` / `pixelShapeByPreset` / `pixelScaleByPreset` / `pixelResolutionByPreset` / `pixelDotsByPreset` | 全局或按预设覆盖 LED 像素点阵参数 |

---

## 架构概要

- **Common + Fabric + Forge + Forgix 合并结构**：
  - `common`（`com.jspids.*`）：加载器无关的脚本引擎、JSON 组件解析与渲染、AmberUI、像素点阵化、投影仪与桥接接口。
  - `fabric` / `forge`：使用最小化编译期存根与平台专属 Mixin 挂载 JCM 核心类（`JobanCustomResources`、`PIDSPreset`、`RenderPIDSBase`、`RenderRVPIDS`、`RenderLCDPIDS`、`PIDS1ATileEntity`、`BlockPIDSBaseHorizontal`、`PacketClient`），并配置独立 Mixin refmap 避免合并冲突。
- **脚本引擎（`com.jspids.script.*`）**：
  - 内嵌 **Mozilla Rhino `1.7.15`**（重定位至 `com.jspids.lib.org.mozilla.*`），支持 `importPackage` / `importClass`、`ScriptClassShutter` 沙箱、`ScriptPaths` 越界路径拦截与 `Synchronizer` 兼容重定向。
  - 暴露的主要全局对象：`Text`、`Texture`、`Rectangle`（`Rect`）、`QuadDrawCall`、`GraphicsTexture`、`Matrices`、`Vector3f`、`pids`、`MTRClientData`、`MinecraftClient`、`StationData`、`LineData`、`SCRIPT_INPUT`、`Resources`、`TextUtil`、`Timing`、`StateTracker`、`CycleTracker`、`RateLimit`、`BackgroundWorker`、`TickableSoundInstance`、`Networking`、`Files`、`include`、`console`、`print`。
- **无头校验工具**：`tools/build-and-verify.ps1` 与 `tools/run-pids-check.ps1` 可在不启动游戏的情况下校验合并 JAR、Mixin 目标、重定位 Rhino、`StationData` 桥接及外部扩展包。

---

## 从源码构建

```bash
./gradlew clean build
```

合并后的 Fabric + Forge JAR 输出位于 `build/MTR3-JCM-PIDS-Addon-<mc>-<version>.jar`。
每次推送至 `main` 分支后，GitHub Actions 会自动构建、校验合并 JAR 内的 License 文件，并将产物发布至 [Releases](https://github.com/RoyChen001/MTR3-JCM-PIDS-Addon/releases)。

---

## 开源协议与致谢

- 本项目采用 **MIT License**（Copyright (c) 2026 AmberFrost, StrikeSNC, AozoraSky；Copyright (c) 2026 RoyChen001），详见 [LICENSE](LICENSE) 与 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- **Joban Client Mod (JCM) 2.x**（MIT License）：PIDS 脚本引擎接口、组件系统、AmberUI 布局概念及部分内置 `assets/jsblock/` 辅助脚本与贴图。
- **Mozilla Rhino `1.7.15`**（MPL-2.0，源码：<https://github.com/mozilla/rhino>）：打包时重定位至 `com.jspids.lib.org.mozilla.*`，Rhino 本身继续受 **MPL-2.0** 协议约束，不会被重授权为 MIT。
- 运行时依赖的上游模组均不包含在本 JAR 内（零上游 `.class` 文件）。

---

## AI 辅助开发声明

本项目在开发、问题排查、代码修改及文档编写过程中使用了 AI 辅助工具。
