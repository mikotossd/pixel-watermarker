# 参与贡献

欢迎 Issue 和 PR。这个项目刻意保持很小：只做"给照片加水印"这一件事，所以评审会更看重**主路径是否更短、更稳**，而不是功能的数量。

## 环境要求

| 依赖 | 版本 |
| --- | --- |
| JDK | 17+ |
| Android SDK | Platform 35 |
| Build-Tools | 36.1.0 |
| Python | 3.9+（仅用于构建前拉取字体） |

首次构建会自动下载 Google Sans（专有字体，不随仓库分发），因此需要：

```bash
python -m pip install fonttools brotli
```

## 本地构建

```bash
./gradlew assembleDebug              # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest     # 单元测试 + Robolectric 渲染产物
```

渲染测试会把成图写到 `app/build/preview/`，改水印排版时请先看这些图再提 PR：

- `*-floating-color/solid.png`：悬浮水印两种 G 标识
- `*-footer-color.png`：留白栏
- `portrait-footer-long-text.png`：长标题换行
- `white-floating-solid.png`：纯白背景下的可读性下限

## 代码约定

- Kotlin official style（`.editorconfig` 由 Android Studio 默认提供），Compose 声明式 UI，MVVM：所有 UI 状态来自 `EditorViewModel` 的 `StateFlow`，不要在 Composable 里存业务状态。
- **渲染器是唯一真源**：预览与导出都走 `WatermarkRenderer.render()`，不要为预览另写一套排版。
- 尺寸一律按图片宽度等比推导，不要写死像素值；新增文案必须同时加到 `values/strings.xml`（zh）与 `values-en/strings.xml`（en）。
- 提交信息用 `feat:` / `fix:` / `docs:` / `chore:` / `build:` / `ci:` 前缀。

## 不要提交的内容

- `app/src/main/res/font/*.ttf`（Google Sans，专有字体）
- `*.jks`、`keystore.properties`（签名材料）
- 任何含个人照片、GPS 坐标、账号 token 的截图或日志
- `docs/shots/`（真机截图目录，已 gitignore）

## 发布流程（维护者）

1. 确认 `app/build.gradle.kts` 里的 `versionCode` / `versionName` 已递增；
2. 打 tag 并推送：

   ```bash
   git tag v1.2.0 && git push origin v1.2.0
   ```

3. `release` workflow 会自动构建签名 APK 并附到对应的 GitHub Release；签名材料从仓库 Secrets 读取（`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`），没有配置时会回退成 debug 签名。

## English summary

Issues and PRs are welcome. Keep the app small: the main path (pick a photo → save) matters more than feature count. Run `./gradlew :app:testDebugUnitTest` before opening a PR and review the generated previews under `app/build/preview/`. Never commit Google Sans fonts, keystores, personal photos or tokens.
