# 如何制作一个 YJCM-PIDS-Addon 的 PIDS

在 **YJCM-PIDS-Addon** 中，所有自定义 PIDS 都以 **Minecraft 资源包（Resource Pack）** 的形式加载。模组会自动扫描所有已启用资源包下的 `assets/jsblock/joban_custom_resources.json`，并支持**基础换皮**、**JSON 组件化布局**与 **JavaScript 脚本**三种制作方式。

---

## 一、准备资源包目录结构

在 `.minecraft/resourcepacks/` 目录下新建文件夹（发布时可打包为 `.zip`）：

```text
MyCustomPIDS/
├── pack.mcmeta
└── assets/
    ├── jsblock/
    │   └── joban_custom_resources.json   # 核心入口，注册所有 PIDS 预设
    └── mypids/                           # 建议自定义命名空间，存放贴图、脚本、字体
        ├── textures/
        │   └── pids/
        │       └── bg.png
        └── scripts/
            └── my_pids.js
```

### `pack.mcmeta` 示例
Minecraft 1.20.1 常用 `pack_format` 为 `15`：

```json
{
  "pack": {
    "pack_format": 15,
    "description": "My Custom YJCM PIDS Pack"
  }
}
```

---

## 二、编写 `joban_custom_resources.json`

所有预设条目都写在顶层的 `"pids_images"` 数组中。你可以按需求选择以下三种制作方式之一（参考内置预设文件 `common/src/main/resources/assets/jspids/builtin_pids_presets.json`）。

### 方式 1：基础换皮预设（最简单，沿用默认排版）

适合只想更换背景图、文字颜色、字体或隐藏特定行的场景：

```json
{
  "pids_images": [
    {
      "id": "my_simple_pids",
      "name": "我的基础 PIDS",
      "background": "mypids:textures/pids/bg.png",
      "thumbnail": "mypids:textures/pids/bg.png",
      "color": "FFFFFF",
      "fonts": "mtr:mtr",
      "showClock": true,
      "showWeather": true,
      "customTextPushArrival": false,
      "hideRow": [false, false, false, false],
      "blacklist": ["pids_1a"]
    }
  ]
}
```

**常用字段说明：**
- `id`：预设唯一标识符（必填；若与内置预设或低优先级资源包同名，会覆盖前者）。
- `name`：在游戏内选择界面显示的预设名称。
- `background`：背景贴图路径。
- `thumbnail`：配置界面中的预览缩略图（不填则默认复用 `background`）。
- `color`：文字十六进制色号（如 `"FFFFFF"` 或 `"#FFFFFF"`）。
- `fonts`（或 `font`）：字体资源 ID（如 `"mtr:mtr"`、`"jsblock:pids_lcd"`）。
- `showClock` / `showWeather`：是否显示时钟与天气（默认为 `true`）。
- `hideRow`：长度为 4 的布尔数组，控制默认隐藏哪些行。
- `carLengthColor`：按编组数指定颜色的十六进制数组（索引 0 对应 1 节编组）。
- `blacklist`：禁止该预设显示的 PIDS 方块类型列表（如 `["pids_1a"]`）。

---

### 方式 2：JSON 组件化布局（无需写 JS，自由排版）

通过 `size` 声明设计画布宽高，在 `components` 数组中按坐标摆放组件。渲染时整个画布会按比例等比缩放到目标面板，因此在普通 PIDS 方块和投影仪上都能保持一致的比例：

```json
{
  "pids_images": [
    {
      "id": "my_component_pids",
      "name": "组件化 PIDS 示例",
      "background": "mypids:textures/pids/bg.png",
      "size": [100, 50],
      "color": "FFFFFF",
      "components": [
        { "component": "station_name",        "x": 2,  "y": 2,  "width": 50, "height": 8 },
        { "component": "clock",               "x": 78, "y": 2,  "width": 20, "height": 8 },
        { "component": "arrival_destination", "x": 2,  "y": 14, "width": 60, "height": 8, "row": 0 },
        { "component": "arrival_eta",         "x": 78, "y": 14, "width": 20, "height": 8, "row": 0 },
        { "component": "arrival_destination", "x": 2,  "y": 24, "width": 60, "height": 8, "row": 1 },
        { "component": "arrival_eta",         "x": 78, "y": 24, "width": 20, "height": 8, "row": 1 }
      ]
    }
  ]
}
```

**支持的 11 种组件类型（`component` 字段）：**

| 组件名 | 说明 |
| --- | --- |
| `station_name` | 当前车站名称 |
| `platform_text` | 月台编号 |
| `arrival_destination` | 指定行（`row`）的列车目的地 |
| `arrival_eta` | 指定行（`row`）的到站倒计时 |
| `arrival_car` | 指定行（`row`）的列车编组数 |
| `clock` | 游戏内时钟 |
| `weather_icon` | 天气图标 |
| `weather_text` | 天气文本 |
| `custom_text` | 静态自定义文字 |
| `custom_texture` | 自定义贴图 |
| `cycle` | 轮播容器（按周期切换子组件） |

---

### 方式 3：JavaScript 脚本型预设（自由度最高，兼容 JCM 2.x）

适合制作高度还原真实地铁/铁路的动态 LCD/LED 屏、复杂排版、滚动文字、条件判断或离屏高清渲染。

#### 1. 在 `joban_custom_resources.json` 中注册脚本

```json
{
  "pids_images": [
    {
      "id": "my_script_pids",
      "name": "我的脚本 PIDS",
      "thumbnail": "mypids:textures/pids/bg.png",
      "scriptFiles": [
        "mypids:scripts/my_pids.js"
      ],
      "scriptInput": {
        "accentColor": "0x00A8FF"
      }
    }
  ]
}
```

> - 也可使用 `scriptTexts` 直接在 JSON 中写内联 JS（会先于 `scriptFiles` 执行）。
> - `scriptInput` 中的任意 JSON 数据会作为全局对象 `SCRIPT_INPUT` 传入脚本，方便一套脚本复用为多个不同配色的预设。

#### 2. 编写 `assets/mypids/scripts/my_pids.js`

脚本包含 `create(ctx, state, pids)`、`render(ctx, state, pids)`、`dispose(ctx, state, pids)` 三个生命周期函数（完整参考见内置脚本 `common/src/main/resources/assets/jsblock/scripts/builtin/pids_1a.js` 与工具库 `pids_util.js`）：

```javascript
include(Resources.id("jsblock:scripts/pids_util.js"));

function create(ctx, state, pids) {
    // 面板首次初始化时执行，可在 state 上挂载缓存变量或 GraphicsTexture
}

function render(ctx, state, pids) {
    // 1. 绘制背景（也可使用 Texture.create().texture("mypids:pids/bg.png")...）
    Rectangle.create("bg")
        .color(0x101820)
        .pos(0, 0)
        .size(pids.width, pids.height)
        .draw(ctx);

    // 2. 顶部栏：站名 + 时钟
    let stationName = pids.stationName();
    if (stationName) {
        Text.create("station")
            .text(TextUtil.cycleString(stationName))
            .pos(4, 3)
            .size(pids.width - 40, 10)
            .color(0xFFFFFF)
            .draw(ctx);
    }

    Text.create("clock")
        .text(PIDSUtil.formatTime(MinecraftClient.worldDayTime(), true))
        .pos(pids.width - 4, 3)
        .size(32, 10)
        .rightAlign()
        .color(0xFFD700)
        .draw(ctx);

    // 3. 列车到站列表（前 3 班）
    let arrivals = pids.arrivals();
    for (let i = 0; i < 3; i++) {
        let customMsg = pids.getCustomMessage(i);
        let y = 18 + i * 16;

        if (customMsg != "") {
            Text.create("custom_" + i)
                .text(TextUtil.cycleString(customMsg))
                .pos(4, y)
                .size(pids.width - 8, 10)
                .color(0xFFCC00)
                .draw(ctx);
            continue;
        }

        let arrival = arrivals.get(i);
        if (arrival == null || pids.isRowHidden(i)) continue;

        Text.create("dest_" + i)
            .text(TextUtil.cycleString(arrival.destination()))
            .pos(4, y)
            .size(pids.width - 42, 10)
            .color(0x00FFAA)
            .draw(ctx);

        Text.create("eta_" + i)
            .text(TextUtil.cycleString(PIDSUtil.getETAText(arrival.arrivalTime(), "即将进站|Arriving")))
            .pos(pids.width - 4, y)
            .size(34, 10)
            .rightAlign()
            .color(0xFFFFFF)
            .draw(ctx);
    }
}

function dispose(ctx, state, pids) {
    // 面板卸载或重载时释放资源（例如 GraphicsTexture.close()）
}
```

#### 3. 脚本常用内置全局 API

- **绘制类**：
  - `Text.create(name)`：绘制文字，支持 `.text()`、`.pos(x, y)`、`.size(w, h)`、`.scale()`、`.color(0xRRGGBB)`、`.leftAlign()` / `.centerAlign()` / `.rightAlign()`、`.stretchXY()`、`.font(...)` / `.fontMC()`、`.draw(ctx)`。
  - `Texture.create(name)`：绘制贴图，支持 `.texture("ns:path.png")`、`.pos(x, y)`、`.size(w, h)`、`.color()`、`.draw(ctx)`。
  - `Rectangle.create(name)`（别名 `Rect`）：绘制纯色矩形。
  - `QuadDrawCall`：自定义四边形绘制。
  - `GraphicsTexture`：基于 Java AWT `Graphics2D` 的离屏画布，适合绘制高分辨率矢量/抗锯齿内容后上传为动态贴图。
- **数据与状态**：
  - `pids`：当前面板快照，包含 `pids.width`、`pids.height`、`pids.rows`、`pids.type`、`pids.arrivals()`、`pids.station()`、`pids.stationName()`、`pids.getCustomMessage(i)`、`pids.isRowHidden(i)`、`pids.blockPos()`、`pids.isKeyBlock()` 等。
  - `MinecraftClient`：获取游戏时间（`worldDayTime()`）、天气（`worldIsRaining()`、`worldIsThundering()`）等。
  - `MTRClientData`：访问 MTR 客户端车站/线路/月台数据。
- **辅助工具**：
  - `include(Resources.id("..."))`：引入其他脚本文件（内置提供 `jsblock:scripts/pids_util.js`）。
  - `TextUtil`：处理 MTR 双语竖线分隔字符串（如 `TextUtil.cycleString("中文|English")`）。
  - `Timing`、`StateTracker`、`CycleTracker`、`RateLimit`：动画计时与状态轮播控制。
  - `BackgroundWorker`、`Networking`、`Files`、`console`：后台任务、网络请求、持久化读写与日志输出。

---

## 三、可选视觉增强：LED 像素点阵化（Pixelation）

若想模拟真实 LED 屏的点阵灯珠效果，可在单个预设中配置，或放在 `joban_custom_resources.json` 顶层的 `"pixelation"` 对象中作用于整个资源包：

### 单预设配置示例
```json
{
  "id": "my_led_pids",
  "name": "LED 点阵示例",
  "pixelShape": "circle",
  "pixelResolution": [192, 96],
  "scriptFiles": ["mypids:scripts/my_led.js"]
}
```

### 资源包全局配置示例
```json
{
  "pixelation": {
    "enabled": true,
    "shape": "circle",
    "resolution": [192, 96]
  },
  "pids_images": [
    ...
  ]
}
```

**参数说明：**
- `pixelShape` / `shape`：`"square"`（方形像素）或 `"circle"`（圆形 LED 灯珠）。
- `pixelResolution` / `resolution`（或 `pixelDots` / `dots`）：目标点阵分辨率，支持 `[宽, 高]`、单数字 `宽`（按画布比例自动计算高度）或 `{ "width": 192, "height": 96 }`，单边上限 `4096`。
- `pixelScale` / `scale`：整倍降采样系数（整数，默认 `1`，不启用分辨率指定时生效）。

---

## 四、测试与校验方法

### 1. 游戏内测试
1. 将制作好的资源包放入 `.minecraft/resourcepacks/` 并在游戏中启用。
2. 放置 YJCM 的 PIDS 方块（RV PIDS / LCD PIDS / PIDS 1A）或本模组新增的 **PIDS 投影仪（`jspids:pids_projector`）**，右键打开配置界面选择你的预设 ID。
3. 使用 **PIDS 配置工具（`jspids:pids_config_tool`）** 可在多个 PIDS 方块之间一键复制/粘贴配置；在 PIDS 设置中还可配置**进站/发车自动切换预设（AutoSwitch）**。
4. 修改贴图、JSON 或脚本后，在游戏内按 **`F3 + T`** 重载资源包即可生效。

### 2. 无头校验（无需启动游戏）
本仓库提供了无头校验脚本 `tools/run-pids-check.ps1`，可直接对外部 PIDS 资源包进行 JSON 解析、脚本沙箱与试跑检查：

```powershell
cd YJCM-PIDS-Addon
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\run-pids-check.ps1 -ExternalPacksDir "你的扩展包目录"
```

---

## 五、常见问题与注意事项

1. **路径必须规范**：所有资源 ID 必须使用小写字母与正斜杠 `/`，禁止包含 `..`、反斜杠 `\` 或绝对路径，否则会被安全校验（`ScriptPaths`）拦截。
2. **注意贴图紫黑块（`missingno`）**：
   - 脚本中 `Texture.create().texture("ns:path.png")` 会按 `assets/<ns>/<path>` 查找；若路径拼错或文件缺失会显示紫黑块但不会崩溃。
   - 本模组已在 `assets/jsblock/textures/block/pids/` 下内置补全了 JCM 2.x 常用贴图（`weather_sunny.png`、`weather_rainy.png`、`weather_raining.png`、`weather_thunder.png`、`plat_circle.png`、`black.png`、`rv_default.png`），脚本可直接引用。
3. **绘制顺序即层级**：脚本中后调用 `.draw(ctx)` 的元素会覆盖在先绘制的元素上方，背景务必最先绘制。
4. **控制边界防溢出**：脚本绘制内容位于 3D 面板空间中，坐标超出 `[0, pids.width]` 或 `[0, pids.height]` 会溢出到方块外部，请合理设置 `.pos()` 与 `.size()`。
