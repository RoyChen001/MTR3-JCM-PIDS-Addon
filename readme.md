# YJCM-PIDS-Addon

面向 **MTR 3.x + YJCM（Joban Client Mod 1.2.x）** 的独立 PIDS 扩展模组（Mod ID: `jspids`，支持 Forge / Fabric 双端合并），用于在不修改上游 YJCM 本体代码的前提下，将 **JCM 2.x（MTR 4）** 的脚本型与组件化 PIDS 体系移植到 MTR 3 + YJCM 1.2.x 环境中。

---

## 一、YJCM-PIDS-Addon 做了什么

1. **兼容 JCM 2.x 脚本型 PIDS（JavaScript）**
   - 支持加载 JCM 2.x 资源包中的 `scriptFiles` 脚本预设，可直接运行 `HKL-LCD-PIDS`、`HKL-Split-Flap-Display`、`JPN_PIDS_HKL_IKST`、`JREAST_zairai_lcd_pids`、`JRWest_Style_LED_PIDS`、`JR_Hokkaido_like_PIDS`、`Kintetsu_Pids` 等主流第三方 PIDS 扩展包。
   - 补全 JCM 2.x 常用内置脚本与资源（如 `assets/jsblock/scripts/pids_util.js`、`builtin/pids_1a.js` 以及 `assets/jsblock/textures/block/pids/*` 内置天气/月台等贴图）。
2. **兼容 JCM 2.x JSON 组件化 PIDS 预设**
   - 支持在资源包的 `joban_custom_resources.json` 中使用声明式组件构建 PIDS 界面，包含：站名（`station_name`）、目的地（`arrival_destination`）、到站倒计时（`arrival_eta`）、编组数（`arrival_car`）、月台号（`platform`）、时钟（`clock`）、天气图标/文本（`weather_icon` / `weather_text`）、自定义贴图（`custom_texture`）、静态自定义文本（`static_custom_message`）、轮播组件（`cycle`）等。
   - 内置 `rv_pids`、`door_cls_psd`、`door_cls_apg`、`door_cls_train`、`lcd_pids`、`pids_1a` 基础预设。
3. **新增实用方块与工具**
   - **PIDS 投影仪（`jspids:pids_projector`）**：将任意 PIDS 预设自由投影到场景中，支持配置宽高、偏移、旋转与对齐方式。
   - **PIDS 配置工具（`jspids:pids_config_tool`）**：支持在 PIDS 方块之间一键复制/粘贴预设与配置参数。
4. **增强上游 YJCM 原有 PIDS 方块**
   - 为 YJCM 的 RV PIDS、LCD PIDS 与 PIDS 1A 接入扩展预设列表与配置界面。
   - 支持**进站/发车自动切换预设（AutoSwitch）**（按倒计时与持续时间自动切换显示预设）。
   - 支持 **LED 像素点阵化渲染（Pixelation）** 效果与调试叠层（`ScriptDebugOverlay`）。

---

## 二、如何实现的（核心架构）

### 1. 多加载器与上游 YJCM 的无侵入集成
- 上游 YJCM 的发行版通过 Forgix 将其类重定位到了 `fabric.com.jsblock.*` 与 `forge.com.jsblock.*`。
- 本项目采用 **Common + Fabric + Forge + Forgix 合并**结构：
  - `common` 模块（`com.jspids.*`）完全平台无关，通过 `com.jspids.compat.YjcmBridge` 抽象对上游 YJCM 方块实体、渲染状态、配置发包的调用。
  - `fabric` 与 `forge` 子模块各自提供 `src/yjcmStub` 编译期存根、`FabricYjcmBridge` / `ForgeYjcmBridge` 桥接实现，以及指向各自重定位包名的 Mixin：
    - `MixinJobanCustomResources` / `MixinPIDSPreset`：挂载资源重载，将扩展预设注册进 `ExtendedPresetRegistry`。
    - `MixinRenderPIDSBase` / `MixinRenderRVPIDS` / `MixinRenderLCDPIDS`（以及 `common` 中的 `MixinMTRRenderPIDS`）：拦截 PIDS 渲染流程，交由 `ScriptedPIDSRenderer` 执行脚本或组件化渲染。
    - `MixinPIDS1ATileEntity` / `MixinBlockPIDSBaseHorizontal` / `MixinPacketClient`：为 PIDS 1A 补充预设与自动切换数据存储、界面打开与网络同步。

### 2. JCM 2.x 兼容脚本引擎（`com.jspids.script.*`）
- **JS 运行时**：内嵌 Mozilla Rhino `1.7.15`，由 Shadow 插件重定位至 `com.jspids.lib.org.mozilla.*`，避免与其他模组的 Rhino 冲突。
- **安全沙箱与路径校验**：
  - `ScriptClassShutter` 限制脚本允许访问的 Java 类（可在配置中关闭限制并弹出风险提示）。
  - `ScriptPaths` 校验所有资源路径，拒绝 `..`、绝对路径、反斜杠等越界读取。
- **异步执行与指令录制回放**：
  - `ScriptEngine` / `ScriptInstances` 在独立线程运行脚本的 `create` / `render` / `dispose`，通过 `ScriptRenderContext` 将每帧的绘制调用录制为 `RecordedCall` 列表。
  - 渲染线程按调用顺序即时回放并配合 `Z_ORDER_STEP`（`-0.0002F`）分离图层深度，避免批处理排序导致的闪烁或层叠错位。
- **API 兼容层**：
  - 绘制接口：`ScriptDrawCalls`（`Text` / `Texture` / `Rectangle`）、`ScriptQuadDrawCall`（`QuadDrawCall`）、`ScriptRenderManager`。
  - 离屏画布：`GraphicsTexture` 允许脚本使用 Java AWT `Graphics2D` 绘制高分辨率画面并上传为 OpenGL 动态纹理。
  - 数据桥接：`MTRClientDataBridge` 与 `PIDSWrapper` 将 MTR 3 的车站、线路、到站信息转换为 JCM 2.x 脚本习惯的接口；`ScriptEngine.MinecraftClient` 提供世界时间、天气（`worldIsRaining` / `worldIsThundering`）等状态。
  - 纹理与字体：`ScriptTextures` 按 JCM 2.x 规则直接从 `assets/<namespace>/<path>` 读取纹理并注册到 `TextureManager`（兼容不带 `textures/` 前缀的写法）；`ScriptFonts` 提供字体加载与中文字体自动回退。

### 3. JSON 组件化渲染与视觉增强（`com.jspids.pids.*`、`com.jspids.render.*`）
- `ComponentParser` 与 `PIDSLayout` 解析资源包中的 JSON 组件定义，统一坐标到 JCM 2.x 的 `1/96` 方块单位（`PIDSGeometry`）。
- `PIDSPixelatedPanel` 将渲染结果以像素点阵方式输出，模拟真实 LED 屏观感。
- `RenderPIDSProjector` 负责投影仪方块的 3D 变换与画面渲染。

### 4. 配置界面、网络同步与无头校验
- `com.jspids.amberui.*` 与 `com.jspids.screen.*` 提供统一的 PIDS / 投影仪 / 扩展设置 GUI（支持 Fabric ModMenu 与 Forge 配置入口）。
- `com.jspids.packet.*` 注册 C2S/S2C 数据包，同步投影仪配置、PIDS 1A 配置与配置工具复制粘贴。
- `tools/` 目录下的 `build-and-verify.ps1` 与 `run-pids-check.ps1` 可在不启动 Minecraft 客户端的情况下完成合并 jar 检查、`javap` Mixin 目标校验、重定位 Rhino 正则测试，以及对外部 PIDS 扩展包的无头试跑校验。

---

## 三、开源协议与致谢

- 本项目采用 **MIT License**，详见 [LICENSE](LICENSE)。
- PIDS 脚本引擎接口、组件系统、AmberUI 及部分内置 PIDS 贴图移植自 **Joban Client Mod (JCM) 2.x**（MIT License，Copyright (c) 2026 AmberFrost）。
- 内嵌 JavaScript 运行时 **Mozilla Rhino 1.7.15** 采用 **MPL-2.0** 协议（打包时重定位至 `com.jspids.lib.org.mozilla.*`）。

---

## 四、AI 辅助开发声明

本项目在开发、问题排查、代码修改及文档编写过程中使用了 AI 辅助工具（AI-Assisted Development）。


