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

## 三、JCM 2.x PIDS 扩展包内置贴图缺失（紫黑块）排查与修复经验

### 现象
使用面向 JCM 2.x 编写的脚本型 PIDS 扩展包（例如 `HKL-LCD-PIDS-1.0.2.zip` 的 `hklcd` 预设）时，屏幕大部分内容渲染正常，但左上角时钟栏右侧的天气图标显示为 Minecraft 紫黑缺失贴图（`missingno`）。

### 排查思路
1. **定位脚本**：根据屏幕上的特征文案（如 `Displayed in DEP. Time`、`Please stand behind the yellow line`）在资源包中检索，定位到具体脚本（`assets/jsblock/scripts/hklcd.js`）。
2. **核对贴图路径**：检查脚本中 `Texture.create(...).texture(...)` 传入的资源路径。`hklcd.js` 中 `weatherPath()` 引用的是 JCM 2.x 的内置路径：
   - `jsblock:textures/block/pids/weather_sunny.png`
   - `jsblock:textures/block/pids/weather_rainy.png`
   - `jsblock:textures/block/pids/weather_thunder.png`
3. **对比资源差异**：
   - 上游 **YJCM / Joban Client 1.2.x** 的天气贴图位于 `assets/jsblock/textures/block/weather_*.png`，**不存在** `assets/jsblock/textures/block/pids/` 目录。
   - `ScriptTextures.resolve()` 会直接向 `ResourceManager` 按 `assets/<namespace>/<path>` 查找文件；找不到时不会崩溃，而是保留未注册状态，导致渲染出紫黑缺失贴图。
   - 同类 JCM 2.x 扩展包（如 `JPN_PIDS_HKL_IKST.zip`）也会直接引用 `jsblock:textures/block/pids/weather_*.png` 和 `jsblock:textures/block/pids/plat_circle.png`。

### 解决方案
在 `common/src/main/resources/assets/jsblock/textures/block/pids/` 下补全 JCM 2.x 的内置 PIDS 贴图，使其随 `YJCM-PIDS-Addon` 一起打包进 Fabric / Forge 产物：

- `weather_sunny.png`
- `weather_rainy.png`
- `weather_raining.png`
- `weather_thunder.png`
- `plat_circle.png`
- `black.png`
- `rv_default.png`

> **经验提示**：后续如遇到其他 JCM 2.x PIDS 扩展包出现局部紫黑贴图，可优先扫描该扩展包脚本中的 `jsblock:` 路径，确认是否引用了 JCM 2.x 独有、但上游 YJCM 1.2.x 缺失的内置资源。

---

## 四、编译环境常见问题与常用指令

### 问题 A：Loom 报 `This version of loom does not support the mixin remap type value`
- **原因**：依赖 `maven.modrinth:ymtr:tW2FT3tx` 使用较新版本 Loom（1.4+）编译，其 `META-INF/MANIFEST.MF` 中包含 `Fabric-Loom-Mixin-Remap-Type: static`。旧版 `dev.architectury.loom` `1.0-SNAPSHOT` 无法识别该字段。
- **解决**：将根目录 `build.gradle` 中的 Loom 插件版本升级为与 Gradle 8.8 兼容的 `1.6-SNAPSHOT`：
  ```groovy
  id "dev.architectury.loom" version "1.6-SNAPSHOT" apply false
  ```

### 问题 B：离线模式缺少 `ymtr` 缓存
- **报错信息**：`Could not download ymtr-tW2FT3tx.jar (maven.modrinth:ymtr:tW2FT3tx): No cached version available for offline mode`
- **解决**：首次构建时不要加 `-Offline` / `--offline`，让 Gradle 联网下载并缓存依赖；缓存完成后再使用离线参数。

### 常用编译与打包指令（Windows PowerShell）

进入项目根目录：
```powershell
cd YJCM-PIDS-Addon
```

**1. 完整编译并执行项目自带校验：**
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\build-and-verify.ps1
```
（依赖已全部缓存后可加 `-Offline`。）

**2. 仅编译打包：**
```powershell
.\gradlew.bat build --no-daemon --max-workers=1
```
如需通过本地代理（示例端口 `7890`）下载依赖：
```powershell
.\gradlew.bat build --no-daemon --max-workers=1 -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890 -Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=7890
```

**3. 产物路径：**
- 合并版（Forge + Fabric）：`build\YJCM-PIDS-Addon-1.20-1.0.0.jar`
- 单独 Forge 版：`forge\build\libs\forge-1.20-1.0.0.jar`
- 单独 Fabric 版：`fabric\build\libs\fabric-1.20-1.0.0.jar`

**4. 仅修改资源文件时的快速更新（可选）：**
若未改动任何 Java 代码、仅增删 `common/src/main/resources` 下的贴图等资源，可直接增量更新到已有 jar 进行快速验证：
```powershell
jar uf build\YJCM-PIDS-Addon-1.20-1.0.0.jar -C common\src\main\resources assets/jsblock/textures/block/pids
```

---

## 五、开源协议与致谢

- 本项目采用 **MIT License**，详见 [LICENSE](LICENSE)。
- PIDS 脚本引擎接口、组件系统、AmberUI 及部分内置 PIDS 贴图移植自 **Joban Client Mod (JCM) 2.x**（MIT License，Copyright (c) 2026 AmberFrost）。
- 内嵌 JavaScript 运行时 **Mozilla Rhino 1.7.15** 采用 **MPL-2.0** 协议（打包时重定位至 `com.jspids.lib.org.mozilla.*`）。

---

## 六、AI 辅助开发声明

本项目在开发、问题排查、代码修改及文档编写过程中使用了 AI 辅助工具（AI-Assisted Development）。


