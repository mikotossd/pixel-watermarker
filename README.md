<div align="center">
  <img src="./docs/icon-512.png" style="width: 128px; height: 128px;">
</div>

<h1 align="center">
  Pixel Watermarker
</h1>

<p align="center">
  <!-- Kotlin -->
  <a href="https://kotlinlang.org/" target="_blank"><img src="https://img.shields.io/badge/Kotlin-7f52ff.svg?logo=kotlin&logoColor=white&style=for-the-badge" alt="Kotlin"/></a>
  <!-- Android -->
  <a href="https://developer.android.com/" target="_blank"><img src="https://img.shields.io/badge/Android-34a853?logo=android&logoColor=white&style=for-the-badge" alt="Android"/></a>
  <!-- minSdk -->
  <img src="https://img.shields.io/badge/minSdk-30-blue.svg?style=for-the-badge" alt="minSdk 30"/>
  <!-- License -->
  <a href="./LICENSE" target="_blank"><img src="https://img.shields.io/badge/License-MIT-green.svg?style=for-the-badge" alt="MIT License"/></a>
  <!-- CI -->
  <a href="https://github.com/mikotossd/pixel-watermarker/actions/workflows/android.yml" target="_blank"><img src="https://github.com/mikotossd/pixel-watermarker/actions/workflows/android.yml/badge.svg" alt="Android CI"/></a>
</p>

<p align="center">
  <a href="./README_EN.md">English</a> | 简体中文
</p>

> 给 Pixel 照片加一层「原生质感」的水印，只做这一件事，做到顺手。

Pixel Watermarker 是一个轻量的 Android 小工具：选一张照片，机型、镜头、光圈快门 ISO、拍摄时间、经纬度都会从 EXIF 自动填好，改不改都能直接保存。全程本地处理，不联网、无账号、无广告。

## 核心特性

- **两种水印**：**悬浮水印**（四色 / 纯色 G、机型、个性签名，三层居中叠在画面底部）与**底部留白**（白色信息栏：左侧镜头与时间、中间 G 与细分割线、右侧拍摄参数与经纬度）
- **EXIF 自动填写**：机型、等效焦距、光圈/快门/ISO、拍摄时间、GPS 全部自动读取；时间按 `OffsetTimeOriginal` 换算到设备时区，与系统相册一致
- **文字可改**：机型与签名都能改，支持十六进制文字颜色（如 `#FFD540`），纯色 G 跟随文字颜色
- **Google Sans**：正文与数字统一使用 Google Sans，图标取自 Google Photos 的 pinwheel，Material 3 + Material You 动态取色
- **所见即所得**：预览和导出共用同一个渲染器，像素级一致
- **导出不丢元数据**：拍摄时间、机型、参数、GPS 一并写回新 JPEG，方向归一为 1
- **Google Photos 主页可见**：成品写入相机胶卷 `DCIM/Camera` 并写入 `DATE_TAKEN`，不需要手动开"备份设备文件夹"
- **分享进入**：在图库/相机里直接分享照片到本应用即可开始编辑
- **零网络**：没有任何网络代码；唯一权限是 `ACCESS_MEDIA_LOCATION`，只用来读取照片里的 GPS

## 快速开始

### 环境要求
* Android Studio Ladybug (2024.2.1) 或更高版本
* JDK 17
* Android SDK 35 + Build-Tools 36.1.0

### 编译与运行
1. 克隆仓库：
   ```bash
   git clone https://github.com/mikotossd/pixel-watermarker.git
   ```
2. 使用 Android Studio 打开项目，等待 Gradle 同步完成。
3. 首次构建会自动下载 Google Sans（需 Python 3，并已安装 `fonttools`、`brotli`），字体不随仓库分发，原因见 [NOTICE.md](./NOTICE.md)。
4. 点击 Run 部署到设备或模拟器。

命令行：

```bash
./gradlew assembleDebug            # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest   # 渲染与 EXIF 测试，产物在 app/build/preview/
```

## 项目结构

| 目录 | 说明 |
| --- | --- |
| `ui/` | Compose 界面与 `EditorViewModel`（MVVM，StateFlow 单一状态源） |
| `watermark/` | `WatermarkRenderer`（纯函数式渲染）、`GoogleLogo`（官方 G 路径） |
| `data/` | EXIF 读写、解码/降采样、MediaStore 导出、偏好持久化 |
| `tools/` | 字体与图标素材生成脚本（SVG → VectorDrawable） |

## 测试

`./gradlew :app:testDebugUnitTest` 会用**真实渲染器**在 JVM 上出图（Robolectric 原生图形），覆盖悬浮/留白 × 纯色/四色、长文本换行、竖图边距、白底可读性，以及 EXIF 时区换算与元数据写回。

## 许可证

本项目采用 [MIT License](./LICENSE) 许可协议。

## 关于字体与商标

Google Sans 为 Google 专有字体，**不随本仓库分发**，构建时自动获取；Google、Google Photos、Pixel 与 Google "G" 标识均为 Google LLC 的商标，本项目与 Google 无关联。素材授权明细见 [NOTICE.md](./NOTICE.md)。

## 维护与支持

Maintained by [mikotossd](https://github.com/mikotossd)。有任何建议或发现了 Bug，欢迎提 Issue，我会积极回复！

---

<div align="center">

| 悬浮水印 | 底部留白 |
| --- | --- |
| ![](./docs/preview-floating.png) | ![](./docs/preview-footer.png) |

</div>
