# HyperLight Pro

面向 **HyperLight（`com.kiminonawa.HyperLight`，已实测 `1.2.4(API-102)-LiquidGlass`）** 的轻量级 **LSPosed / 传统 Xposed API 82** 模块。  
专为老机型设计：按开关精简 HyperLight 设置界面中不必要的全屏实时模糊、42 参数柔光玻璃着色器、按钮拖动果冻动效、列表堆叠缩放，并将悬浮液态玻璃二级弹窗替换为流畅的系统原生 `AlertDialog`。

> **安全边界**：本模块默认作用域 **仅勾选 `com.kiminonawa.HyperLight`**，不 Hook `SystemUI` 或系统桌面，完全不影响 HyperLight 对系统效果本身的美化配置。

## 功能分类（默认全部开启）

- **A. 全局模糊与材质（A1–A3）**：禁用全应用 `RenderEffect`/RenderScript 模糊总闸、42 参数柔光玻璃着色器（自动回退内置纯色圆角）与顶栏 `Haze` 毛玻璃。
- **B. 页面切换与返回手势（B1–B4）**：禁用进入/退出二级页时的底层 20dp 模糊、0.9x 缩小 + -12.5% 左移、50% 黑色遮罩以及预见性返回与动态圆角裁剪。
- **C. 弹窗样式与动效（C1–C2）**：悬浮菜单/下拉选择器替换为系统原生 `AlertDialog`（并消除触发按钮 16dp 模糊）；禁用模态弹窗 25px 背景模糊与缩放。
- **D. 按钮与控件交互动效（D1–D6）**：禁用按住拖动位移与橡皮筋挤压、邻近排斥波纹、按下缩小与触摸光晕、Switch 滑动模糊、分段标签果冻形变与滚动跳变模糊。
- **E. 页面滚动与布局动效（E1–E5）**：禁用主页卡片底部堆叠与模糊、关于页开发者区 3 卡片堆叠与 18dp 展开模糊、主页搜索栏上滑模糊/缩小、大标题下拉 1.16x 放大与折叠模糊、列表橡皮筋过滚回弹。
- **F. 调参预览保护（F1）**：在开启 A1/A2 时，单独豁免柔光玻璃与通知样式调参页中的预览卡片，方便用户实时观察 HyperOS 目标参数效果。

## 构建说明（GitHub Actions 自动编译）

如果本机未安装 JDK / Android SDK，可直接将本目录推送至 GitHub 仓库：
1. `.github/workflows/build.yml` 已配置 JDK 21 + Android SDK 自动编译任务。
2. 推送到 `main` / `master` 分支或手动在 GitHub **Actions -> Build APK** 触发构建。
3. 构建完成后即可下载 `HyperLightPro-debug-apk` 或 `HyperLightPro-release-apk`。

## 使用方法

1. 安装编译好的 **HyperLight Pro** APK。
2. 在 **LSPosed** 中启用 **HyperLight Pro**，确认作用域仅勾选 **`HyperLight`（`com.kiminonawa.HyperLight`）**。
3. 强行停止并重新打开 HyperLight。
4. 可随时打开 **HyperLight Pro** 独立配置页面（采用轻量级 HyperOS / MiuiX 风格，无模糊负担）按项微调开关。
