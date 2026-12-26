# ArchWiki MD3

一个**纯原生**的 ArchWiki Android 客户端：Kotlin + Jetpack Compose + Material 3（Android 12+ 支持 Material You 动态取色）。**不使用 WebView / 套壳**，也不依赖官网的 CSS 或移动皮肤。

## 工作方式

```
wiki.archlinux.org/api.php  →  MediaWiki HTML  →  Jsoup 转 Markdown  →  Compose 原生组件渲染
```

- **跟随官网更新**：每次打开页面都实时请求 `action=parse`，无缓存、无快照；
- **全文搜索**：`action=query&list=search`（MediaWiki 全文检索），结果带摘要与日期；
- **正文 Markdown**：用 [mikepenz/multiplatform-markdown-renderer-m3](https://github.com/mikepenz/multiplatform-markdown-renderer) 把 Markdown 渲染成原生 Compose 组件（标题、列表、代码块、表格、引用、提示框、链接）。M3 主题色与排版取自当前 `MaterialTheme`，因此外观与 App 一致，不会出现"网页塞进 App"的割裂感；
- **站内链接**：HTML 中的 `/title/Foo` 被转成 `archwiki://page/Foo`，通过自定义 `UriHandler` 在 App 内打开；外链交给系统浏览器；
- **本地功能**：书签与最近访问存在 SharedPreferences；收藏、刷新、浏览器打开在文章页顶栏。

设计参照：[WikiReader](https://github.com/nsh07/WikiReader)（M3 Expressive 的交互与组件选型）、Kiwix Android（M3 组件体系）。正文渲染选了现成的 Markdown 渲染库而不是自绘 HTML，就是为了避免类似 [ArchWiki Viewer](https://github.com/kevinhinterlong/archwiki-viewer) 因"抓页换 CSS"在 ArchWiki 换 Vector 2022 皮肤后排版崩坏的问题。

## 编译

GitHub Actions（`Build Android APK`）会在 push 到 main 或手动触发时执行：

```bash
gradle :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`，作为 artifact `archwiki-md3-debug` 上传。

本地编译需要 JDK 21、Gradle 8.13、Android SDK 35。

## 首版边界

- 在线 API + 全文搜索，**无离线包**（ZIM / Markdown 快照可后续接入）；
- 图片以链接形式呈现，不做内嵌加载；
- 目录不作页内滚动跳转；
- 调试版签名，未做混淆与发布签名配置。
