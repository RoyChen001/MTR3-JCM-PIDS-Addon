# YJCM-PIDS-Addon

面向 **MTR 3.x + YJCM（Joban Client Mod 1.2.x）** 的独立 PIDS 扩展模组（Mod ID: `jspids`，Forge / Fabric 双端合并），在不修改上游 YJCM 本体代码的前提下，将 **JCM 2.x（MTR 4）** 的脚本型与组件化 PIDS 体系移植到 Minecraft 1.20 / 1.20.1 的 MTR 3 环境中，并扩展了 LED 像素点阵化渲染、PIDS 投影仪、快捷配置工具、到站/发车自动切换预设，以及对 **StationData** 结构化车站数据的可选集成。

---

## 环境与依赖

| 项目 | 要求 / 说明 |
| --- | --- |
| **Minecraft** | `1.20` / `1.20.1` |
| **加载器** | **Forge** (`>= 46`) / **Fabric**（Forgix 单包双端合并，直接放入 `mods/`） |
| **Java** | 编译目标 Java 17 |
| **必需前置** | **MTR 3.x**（基于 **YMTR 3.6.3** 开发测试）、**YJCM / Joban Client Mod 1.2.x**（`jsblock`）、**Architectury API** (`>= 9`)；Fabric 端另需 **Fabric API** |
| **可选联动** | **StationData**（`stationdata`，软依赖，提供多语站名、注音、站号 `Numbering` 与线路扩展元数据）、**Mod Menu**（Fabric 端配置入口） |

---

## 一、核心功能

### 1. 兼容 JCM 2.x JavaScript 脚本型 PIDS
- 支持加载资源包 `assets/jsblock/joban_custom_resources.json` 中的 `scriptFiles`、`scriptTexts` 与 `scriptInput`（注入为全局 `SCRIPT_INPUT`）。
- 可直接运行 `HKL-LCD-PIDS`、`HKL-Split-Flap-Display`、`JPN_PIDS_HKL_IKST`、`JREAST_zairai_lcd_pids`、`JRWest_Style_LED_PIDS`、`JR_Hokkaido_like_PIDS`、`Kintetsu_Pids` 等主流第三方 JCM 2.x PIDS 扩展包。
- 内置补全 JCM 2.x 常用脚本与贴图资源（`assets/jsblock/scripts/pids_util.js`、`builtin/pids_1a.js` 及 `assets/jsblock/textures/block/pids/*`）。

### 2. 兼容 JCM 2.x JSON 组件化与基础换皮预设
- 支持声明式 JSON 组件化布局，共实现 **11 种组件**：
  `station_name`、`platform_text`、`arrival_destination`、`arrival_eta`、`arrival_car`、`clock`、`weather_icon`、`weather_text`、`custom_text`、`custom_texture`、`cycle`。
- 内置 6 个与 JCM 2.3 对齐的基础预设：`rv_pids`、`door_cls_psd`、`door_cls_apg`、`door_cls_train`、`lcd_pids`、`pids_1a`（高优先级资源包可通过同名 `id` 覆盖）。

### 3. 新增实用方块与工具
- **乘客资讯显示屏投影仪（`jspids:pids_projector`）**：独立单格方块，使用 MTR 刷子右键打开配置界面，可将任意 PIDS 预设自由投影至三维空间，支持配置三轴位移（`offset X/Y/Z`）、三轴旋转（`rotate X/Y/Z`）、缩放比例（`scale`）、月台筛选、自定义信息、隐藏行与自动切换预设。
- **PIDS 快捷配置工具（`jspids:pids_config_tool`）**：左键任意 PIDS 复制配置（创造模式下不会破坏方块），右键另一 PIDS 一键粘贴配置。

### 4. 增强上游 YJCM 原有 PIDS 方块
- 无侵入接入 YJCM 的 **RV PIDS**、**LCD PIDS** 与 **PIDS 1A**，提供全新 **AmberUI** 风格配置界面（亦可在设置中切回旧版界面）。
- **到站 / 发车自动切换预设（AutoSwitch）**：分别支持按「到站前倒计时 + 持续时间」与「关门前倒计时 + 持续时间 / 持续至列车关门」自动切换显示预设。
- **全屏 LED 像素点阵化渲染（Pixelation）**：支持 `square`（方形像素）与 `circle`（圆形 LED 灯珠），支持在资源包全局、单预设 JSON 或客户端配置中指定分辨率/缩放。
- **脚本调试与安全防护**：内置脚本调试浮层（`ScriptDebugOverlay`）、聊天栏脚本错误通知与可开关的 Rhino 类访问沙箱。

### 5. 可选集成 StationData 结构化车站数据（软依赖）
当模组环境中同时安装 **StationData** 时，`YJCM-PIDS-Addon` 会自动探测并桥接其只读公共 API（兼容独立包与 Forgix 重定位包名）；未安装时完全静默回退，零硬依赖、零报错。

- **全局脚本对象 `StationData`**：
  - 状态与版本：`StationData.isAvailable()`、`StationData.version()`
  - 车站与换乘：`StationData.station(stationId)`、`StationData.interchangeStations(stationId)`、`StationData.allStations()`
  - 线路与编号：`StationData.line(lineKey)`、`StationData.lineForRoute(routeId)`、`StationData.numbering(stationId, lineKey)`、`StationData.numberingForRoute(stationId, routeId)`、`StationData.allLines()`
- **已同步挂载至 `PIDSWrapper` 帧快照（渲染线程一次性解析，异步脚本线程安全只读）**：
  - `pids.station().stationData`（或 `.getStationData()`）：`StationExt`（包含 `ja` / `en` / `zh` / `ko` / `ruby` / `mtrBilingual` / `interchangeGroup`、`nameForLang(idx)`、`numbering(lineKey)`、`allNumberings()`、`allAreas()`）
  - `pids.station().numbering(lineKey)`：按线路键查询当前车站的 `NumberingExt`
  - `arrival.lineData` / `arrival.route().lineData`：`LineExt`（包含 `lineKey` / `symbol` / 四语与 `ruby` / 徽标 `shape`、`ringColor`、`bgColor`、`textColor`）
  - `arrival.destinationStationData` / `arrival.destinationNumbering`：终到站扩展信息与按当前线路解析的终到站 `NumberingExt`
  - `stop.numbering` / `stop.station.stationData`：沿途停靠站（`RouteStopInfo`）的站号与车站扩展信息
- **核心约定**：
  - `NumberingExt` 提供 `lineKey`、`numbering`（如 `"JY-20"`、`"F-16"`）、`prefix`、`number`、`compact`（如 `"JY20"`）及徽标样式字段（`shape`、`ringColor`、`bgColor`、`textColor`）。
  - 传入 `null`、空字符串或 `"default"` 时，**严格返回 `null`**（`default` 永远不显示 Numbering）。

```javascript
// 脚本中安全读取 StationData 扩展数据（兼容未安装 StationData 的环境）
const st = pids.station();
const sd = st ? st.stationData : null;
const displayName = sd ? sd.nameForLang(2) : TextUtil.cycleString(pids.stationName()); // 0=ja, 1=en, 2=zh, 3=ko

const arrival = pids.arrivals().get(0);
const destNum = arrival ? arrival.destinationNumbering : null; // 如 { numbering: "F-16", shape: "circle", ringColor: "#9C5E31", ... }
```

---

## 二、客户端配置

客户端配置独立保存在游戏目录的 `config/jspids.json`（与 YJCM 的 `config/jsclient.json` 相互隔离），可通过 **Fabric Mod Menu** 或 **Forge 模组列表 -> 配置** 在游戏内调整，也可直接编辑 JSON：

- `renderDisabled`：全局关闭扩展 PIDS 渲染
- `scriptErrorNotifications`：是否在聊天栏提示 PIDS 脚本错误（默认 `true`）
- `scriptDebugMode`：是否显示脚本调试浮层（默认 `false`）
- `skipScriptParsing`：禁用脚本解析与执行（默认 `false`）
- `scriptRestrictionsDisabled`：关闭 Rhino 脚本类沙箱限制（默认 `false`，**开启前会弹出安全警告，不建议对不受信任资源包开启**）
- `scriptShowLogSource`：在日志中显示脚本来源位置
- `legacyConfigUi`：回退使用旧版配置界面
- `pixelShapeDefault` / `pixelShapeByPreset` / `pixelScaleByPreset` / `pixelResolutionByPreset` / `pixelDotsByPreset`：按预设或全局覆盖 LED 像素点阵参数

---

## 三、核心架构与实现

### 1. 多加载器与上游 YJCM 的无侵入集成
- 上游 YJCM 的合并发行版通过 Forgix 将类重定位到了 `fabric.com.jsblock.*` 与 `forge.com.jsblock.*`。
- 本项目采用 **Common + Fabric + Forge + Forgix 合并**结构：
  - `common` 模块（`com.jspids.*`）保持加载器无关，通过 `com.jspids.compat.YjcmBridge` 抽象对上游 YJCM 方块实体、渲染状态与发包的调用。
  - `fabric` 与 `forge` 子模块各自通过 `src/yjcmStub` 编译期存根（打包时绝不混入任何 `com/jsblock/*.class`）、`FabricYjcmBridge` / `ForgeYjcmBridge` 与平台专属 Mixin 完成挂载：
    - `MixinJobanCustomResources` / `MixinPIDSPreset`：挂载资源重载，将扩展预设注册进 `ExtendedPresetRegistry`。
    - `MixinRenderPIDSBase` / `MixinRenderRVPIDS` / `MixinRenderLCDPIDS`（以及 `common` 的 `MixinMTRRenderPIDS`）：拦截渲染流程交由 `ScriptedPIDSRenderer` 执行脚本或组件化渲染。
    - `MixinPIDS1ATileEntity` / `MixinBlockPIDSBaseHorizontal` / `MixinPacketClient`：为 PIDS 1A 补充预设、AutoSwitch 数据存储、界面打开与网络同步。
  - 三个模块分别配置独立 Mixin refmap 名称（`jspids-common-refmap.json`、`jspids-fabric-refmap.json`、`jspids-forge-refmap.json`），避免在 Forgix 合并环境下与其他模组发生默认 refmap 命名冲突。

### 2. JCM 2.x 兼容脚本引擎（`com.jspids.script.*`）
- **JS 运行时与包导入**：内嵌 Mozilla Rhino `1.7.15`（Shadow 重定位至 `com.jspids.lib.org.mozilla.*`），采用 `ImporterTopLevel` 作用域以支持 `importPackage` / `importClass`；并为 `Packages.com.lx862.mtrscripting.lib.org.mozilla.javascript.Synchronizer` 提供兼容重定向别名（适配 `JREAST_zairai_lcd_pids` 等扩展包）。
- **安全沙箱与路径校验**：
  - `ScriptClassShutter` 对允许访问的 Java 类实施白名单+黑名单管控（按平台运行时类名动态注册，兼容 Fabric intermediary 映射与 Forgix 重定位包名）。
  - `ScriptPaths` 拦截 `..`、反斜杠与绝对路径等越界资源读取；`ScriptPackFiles` 为含大写字母的第三方脚本引用提供大小写容错回退。
- **异步执行与不可变帧快照**：
  - `PIDSWrapper` 在渲染线程构造时一次性解析车站、线路、到站与 `StationData` 扩展字段并固化为不可变快照，避免异步脚本线程并发读写 MTR `ClientData`。
  - `ScriptEngine` / `ScriptInstances` 在独立线程运行 `create` / `render` / `dispose`，通过 `ScriptRenderContext` 录制每帧的 `RecordedCall`，渲染线程按顺序回放并配合 `Z_ORDER_STEP`（`-0.0002F`）分离图层深度。
  - 对未对 `arrivals().get(i) == null` 做空值判定的第三方旧脚本，自动回退启用 `withLenientArrivals()` 容错，避免整块屏幕黑屏。
- **已暴露的主要脚本全局对象**：
  - 绘制与画布：`Text`、`Texture`、`Rectangle`（`Rect`）、`QuadDrawCall`、`GraphicsTexture`（Java AWT `Graphics2D` 离屏动态纹理）、`Matrices`、`Vector3f`
  - 数据与状态：`pids`（`PIDSWrapper`）、`MTRClientData`、`MinecraftClient`、`StationData`、`SCRIPT_INPUT`
  - 工具与系统：`Resources`、`TextUtil`、`Timing`、`StateTracker`、`CycleTracker`、`RateLimit`、`BackgroundWorker`、`TickableSoundInstance`、`Networking`、`Files`、`include`、`console`、`print`

### 3. JSON 组件化渲染、视觉增强与无头校验
- `com.jspids.pids.*`（`ComponentParser`、`PIDSLayout`、`PIDSGeometry`）统一使用 JCM 2.x 的 `1/96` 方块坐标比例解析并绘制 JSON 组件。
- `com.jspids.render.PIDSPixelatedPanel` 与 `RenderPIDSProjector` 负责 LED 像素点阵化输出与投影仪 3D 渲染。
- `tools/` 目录下的 `build-and-verify.ps1` 与 `run-pids-check.ps1` 可在不启动 Minecraft 客户端的情况下完成合并 JAR 检查、`javap` Mixin 目标校验、重定位 Rhino 正则测试、`StationData` 双模式校验及外部 PIDS 扩展包试跑。

---

## 四、开源协议与致谢

- 本项目采用 **MIT License**，详见 [LICENSE](LICENSE)。
- PIDS 脚本引擎接口、组件系统、AmberUI 及部分内置 PIDS 贴图移植自 **Joban Client Mod (JCM) 2.x**（MIT License，Copyright (c) 2026 AmberFrost）。
- 内嵌 JavaScript 运行时 **Mozilla Rhino 1.7.15** 采用 **MPL-2.0** 协议（打包时重定位至 `com.jspids.lib.org.mozilla.*`）。

---

## 五、AI 辅助开发声明

本项目在开发、问题排查、代码修改及文档编写过程中使用了 AI 辅助工具（AI-Assisted Development）。
