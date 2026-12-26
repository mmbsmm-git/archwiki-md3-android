# ArchWiki MD3

一个**纯原生**的 ArchWiki Android 客户端：Kotlin + Jetpack Compose + **Material 3 Expressive**（`MaterialExpressiveTheme`，Android 12+ 支持 Material You 动态取色）。**不使用 WebView / 套壳**，也不依赖官网的 CSS 或移动皮肤。

## 工作方式

```
wiki.archlinux.org/api.php  →  MediaWiki HTML  →  Jsoup 转 Markdown  →  Compose 原生组件渲染
```

- **跟随官网更新**：每次打开页面都实时请求 `action=parse`，可选本地缓存兜底；
- **中文搜索**：中文、英文或中英混合关键词原样发给 `list=search`（CirrusSearch 全文检索），简体中文页面可一键排前；另有 `opensearch` 联想词；
- **正文 Markdown**：用 [multiplatform-markdown-renderer-m3](https://github.com/mikepenz/multiplatform-markdown-renderer) 渲染成原生 Compose 组件（标题、列表、代码块、表格、引用、提示框、链接），排版取自当前 `MaterialTheme`；
- **Wiki 目录**：独立导航页，解析官方 `Table_of_contents` 分类树（可切 `Table_of_contents_(简体中文)`），按官方编号层级缩进显示；点分类用 `list=categorymembers` 展开子分类与页面，面包屑逐层返回，文章页还能从「所属分类」直接跳进对应分类；
- **章节目录**：正文按标题切成章节块，用 `LazyColumn` 分块渲染，目录面板点击即 `animateScrollToItem` 跳转；
- **站内链接**：HTML 中的 `/title/Foo` 转成 `archwiki://page/Foo`，由自定义 `UriHandler` 在 App 内打开；外链交给系统浏览器（可设置拦截）。

## 界面结构

底部导航五个页：**简介 / 目录 / 搜索 / 收藏 / 设置**，文章页覆盖在导航之上。

- **简介**：项目介绍、工作原理、技术栈、常用页面、最近阅读、随机条目与致谢；
- **目录**：Wiki 官方分类树、中英文目录切换、分类成员浏览、面包屑与章节跳转；
- **搜索**：搜索框、联想词、搜索历史、结果列表（显示摘要、日期、中文标记）；
- **收藏**：收藏与历史双视图，可清空；
- **设置**：三大类共 20+ 项（见下）；
- **文章**：操作条（章节目录、所属分类、收藏、复制 Markdown、分享、官网）、章节目录面板与所属分类弹层、按章节渲染的正文、最后修订日期与缓存状态、目录悬浮按钮。

## 主题：ColorBlendr 的 10 种 Monet 风格

配色由 [MaterialKolor](https://github.com/jordond/MaterialKolor) 6.1.0 生成（Google material-color-utilities 的 Kotlin 实现），风格列表对齐 [ColorBlendr](https://github.com/Mahmud0808/ColorBlendr) 的 `monetStyle` 预设：

| # | ColorBlendr | MaterialKolor |
|---|---|---|
| 1 | TONAL_SPOT | TonalSpot |
| 2 | SPRITZ | Neutral（近似替代，ColorBlendr 的 Spritz 无直接对应） |
| 3 | VIBRANT | Vibrant |
| 4 | EXPRESSIVE | Expressive |
| 5 | RAINBOW | Rainbow |
| 6 | FRUIT_SALAD | FruitSalad |
| 7 | MONOCHROMATIC | Monochrome |
| 8 | FIDELITY | Fidelity |
| 9 | CONTENT | Content |
| 10 | CMF | Cmf（2026 双种子规范） |

配合自定义种子色、对比度（标准/中/高）、AMOLED 纯黑、深色策略与圆角幅度，构成完整的 M3 Expressive 主题体系。动态取色开启时，Android 12+ 会用系统壁纸配色覆盖种子色与风格。

## 自定义选项

- **主题与外观**：动态取色、10 种 Monet 风格、8 个预设种子色 + 自定义 HEX、深色模式、纯黑深色、对比度、圆角幅度；
- **阅读体验**：字号（12–22sp）、行距（1.2–2.0×）、正文字体（系统/等宽/衬线）、阅读宽度、目录悬浮按钮、代码块语言标签；
- **搜索与数据**：每页结果数、简体中文优先、保存搜索历史（及清空）、仅 Wi-Fi 加载、缓存最近阅读（及清除）、默认起始页（含目录）、Wiki 目录语言、显示更新时间、主页快捷入口、外链确认、清空阅读历史。

另外还有：随机条目、分享、复制链接、复制全文 Markdown、页面最后修订日期、搜索联想、文章内目录跳转、离线缓存兜底。

## 编译

GitHub Actions（`Build Android APK`）在 push 到 main 或手动触发时执行：

```bash
gradle :app:assembleDebug --no-daemon --stacktrace
```

产物 `app/build/outputs/apk/debug/app-debug.apk` 会同时上传为 artifact 并发布到 `apk` 分支。

工具链：AGP 9.1.1 / Gradle 9.3.1 / Kotlin 2.4.21 / Compose BOM 2026.12.00（Compose 1.13.1、Material3 1.5.0）/ compileSdk 37 / JDK 21。AGP 9 起 Kotlin 编译由插件内置提供，因此不再声明 `org.jetbrains.kotlin.android`，只保留 Compose compiler 插件。

## 首版边界

- 在线 API + 全文搜索，离线能力是「最近阅读缓存」而非完整离线包（ZIM / Markdown 快照可后续接入）；
- 图片以链接形式呈现，不做内嵌加载；
- 调试版签名，未做混淆与发布签名配置；
- 正文渲染依赖 Markdown 转换保真度，极复杂的 MediaWiki 模板可能被简化。
