# Pixel 水印 · Pixel Watermarker

给 Google Pixel 系列照片加「原生质感」水印的轻量 Android 小工具。两种样式、一次点击、全程本地处理。

![应用图标](docs/icon-512.png)

![悬浮水印](docs/preview-floating.png)
![底部留白](docs/preview-footer.png)

---

## 一、先说用户：怎样才会想用、才会觉得好用

写代码之前先想清楚三件事：**打开成本、决策成本、回头成本**。

| 顾虑 | 设计上的回答 |
| --- | --- |
| 「是不是又要注册/连网/传云端？」 | 无账号、无网络权限、无广告，照片只在手机上处理，首页直接写清楚。 |
| 「选图要跳好几层吧？」 | 打开就是「选择照片」；更快的路径是**在图库/相机里直接把照片分享到本应用**，落地即编辑。 |
| 「水印参数要我自己填？」 | 机型、镜头、光圈快门 ISO、拍摄时间、经纬度全部从 EXIF 自动读，**什么都不改也能直接保存**。 |
| 「每次都要重新设？」 | 样式、G 标识（纯色/四色）、个性签名会记住，换一张照片不用重来。 |
| 「预览和成品不一样吧？」 | 预览和导出走**同一个渲染器**，像素级一致。 |
| 「保存完还得去相册翻？」 | 保存后 Snackbar 直接给「打开」，标题栏的分享按钮保存后立刻调起分享。 |
| 「工具别太重。」 | 单 Activity、无导航库、无图片加载库、无网络库；冷启动只加载一张位图。 |
| 「改字的时候键盘把界面挡住？」 | 键盘弹出时预览自动收起、控件区占满键盘上方，正在编辑的输入框会自动滚入视野；底部保存栏也跟着键盘上移。 |

动线（最省事的路径只有 2 步）：

```
图库 → 分享到「Pixel 水印」 → 点「保存到相册」
```

从应用内进入也只有 3 步：选图 →（可选：换样式/改签名）→ 保存。

---

## 二、两种水印

### 1. 悬浮水印（对应参考图一）

透明叠加、无白边无黑框，画面正下方居中三层堆叠：

1. Google「G」标识（纯色 / 四色二选一）
2. 机型名称，Google Sans Medium
3. 个性签名，更小字号 + 字距

文字颜色可填十六进制色值（如 `#FFFFFF`、`#FFD540`），纯色 G 会跟随同一个颜色；输入非 6 位色值时字段标红且不生效，不会把水印改成不可见的颜色。

尺寸全部按照片宽度等比推导（Logo ≈ 7.4% 宽、机型 ≈ 3.35% 宽），12MP 和 50MP 出来的观感一致；白色文字带柔和投影，保证在亮背景下仍可读（不引入任何边框）。

### 2. 底部留白（对应参考图二）

照片下方追加一条纯白信息栏（高度 ≈ 图片宽度 × 12.8%）：

- 左栏：第一行黑色加粗「机型 · 镜头 · 等效焦距」，第二行浅灰「拍摄时间」
- 中间锚点：G 标识 + 一条浅灰竖分割线
- 右栏：第一行黑色加粗「f/1.68 · 1/120s · ISO 320」，第二行浅灰「纬度 经度」

两栏与竖向锚点都做了重新排版：优先整体缩字号（两栏共用同一字号，基线永远对齐）；仍然放不下时标题自动折成两行、白色信息栏随之增高，不会出现「文字被截断」；最后才省略号收尾。

---

## 三、实现

### 架构（MVVM）

```
ui/                 Compose 界面（Material 3）+ EditorViewModel（StateFlow 单一状态源）
watermark/          WatermarkRenderer（纯函数式渲染）、GoogleLogo（官方 G 路径）
data/               ExifReader、PhotoBitmaps（解码/旋转/降采样）、ImageExporter、SettingsRepository
model/              WatermarkSpec、PhotoMetadata、样式枚举
```

- **View**：Compose + Material 3，Android 12 及以上自动使用 Material You 动态取色，字体统一 Google Sans。
- **ViewModel**：持有 `StateFlow<EditorUiState>`，所有用户动作（选图、切换样式、改字、保存、分享）都是它的方法；渲染在 `Dispatchers.Default` 上执行并做防抖 + 取消，快速输入不会堆积任务。
- **Model/Data**：EXIF 解析、位图解码、MediaStore 写入、偏好持久化，全部与 UI 解耦，可单测。

### 关键细节

- **几乎零权限**：读图用系统 Photo Picker（`PickVisualMedia`），写图用 MediaStore 的 `IS_PENDING` 插入。唯一声明的权限是 `ACCESS_MEDIA_LOCATION`——Android 10 起会**默认抹掉照片里的 GPS**，没有它水印右侧的经纬度永远是空的；它只解锁照片内的位置元数据，不涉及设备定位。此外，系统相册选择器（Photo Picker）只有在**启动时显式请求位置元数据**的情况下才会返回未脱敏的原图，所以选图用的是带 `android.provider.extra.REQUEST_LOCATION_METADATA_ACCESS` 的 `ACTION_PICK_IMAGES`，选择器里会显示「Location included」并让用户决定是否共享该照片的位置。拒绝也不影响其它功能。
- **内存安全**：预览按 1600px 长边降采样；导出按 `Runtime.maxMemory` 预算计算最大可解码像素，50MP 原图在 16GB 机型上可直接出图，内存不足时自动降采样而不是崩溃。
- **方向正确**：EXIF Orientation（含翻转/转置 8 种）都在解码后应用，导出不会出现躺倒的照片。
- **保存位置**：写入 `DCIM/Camera/`（相机胶卷）。原因是 Google Photos 的「照片」主页只显示已备份的文件夹，而 Pixel 出厂只把相机胶卷放进备份范围；`Pictures/任何子目录`、甚至 `DCIM/某某子目录` 默认都不在范围内，存进去只能去「合集 → 本机」里找。代价是水印副本会出现在相机胶卷/相机应用的缩略图里，用 `PixelWatermark_` 文件名前缀区分。
- **元数据不丢**：导出时把原片的拍摄时间、机型、光圈/快门/ISO、焦距、GPS 一并写回新 JPEG（方向归一为 1，像素尺寸更新为含水印栏的尺寸），所以相册里看到的日期和位置仍然是拍摄时的。
- **字体**：Google Sans Regular / Medium / Bold（由 fonts.googleapis.com 的 v76 变量字体静态化成 TTF 后打包），正文与数字全部走这款字体；中文自动回退系统 CJK 字形。
- **应用图标**：自绘 SVG（`docs/icon.svg`，由 `tools/build_app_icon.py` 生成）。主体是 Google Photos 的四色 pinwheel（照片），下方两条同色系说明线代表水印里的「机型 / 签名」；自适应图标分背景（浅色径向渐变）、前景、单色主题层三张矢量图。
- **图标**：全部来自 <https://fonts.google.com/icons> 的 Material Symbols Rounded（矢量，见 `tools/fetch_icons.py`）；G 标识使用官方 G 的四段路径，纯色与四色由同一几何绘制（`tools/build_logo_assets.py` 生成）。

---

## 四、构建

环境：JDK 17+、Android SDK Platform 35、Build-Tools 36.1.0（已验证 Gradle 8.13 / AGP 8.7.3 / Kotlin 2.0.21）。

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # 用 debug 签名，便于个人侧载
./gradlew :app:testDebugUnitTest   # Robolectric 渲染测试
```

也可以用 Android Studio 直接打开工程根目录（已内置 Gradle Wrapper）。

### 安装到手机

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### 测试产物

`./gradlew :app:testDebugUnitTest` 会用**真实渲染器**在 JVM 上出图（Robolectric 原生图形），输出到 `app/build/preview/`：三种样例照片 × 悬浮/留白 × 纯色/四色，以及白底极限场景，用来回归排版与对比度。

---

## 五、交互测评修复记录（v1.1.0）

针对黑盒交互测评报告逐项处理：

| # | 问题 | 处理 |
| --- | --- | --- |
| 1 | 分享进入不加载图片（P0） | 冷启动时读取 activity intent（之前只在 `onNewIntent` 处理），并兼容 `EXTRA_STREAM` 的 Uri / ArrayList / ClipData 三种形态；解析失败会弹出「无法读取这张照片」。 |
| 2 | 返回即丢编辑（P0） | 有未保存修改时，返回箭头与系统返回手势都先弹「放弃修改？」确认；确认后才回首页，不再直接退出应用。 |
| 3 | Signature 被保存条压住（P1） | 面板改为紧凑布局（G 标识与标题同行、去掉样式说明行），可视高度 400dp，Floating 下 Signature / 颜色 / Reset 全部可见。 |
| 4 | 保存产物命名与重复（P1） | 文件名改为 `PixelWatermark_yyyyMMdd_HHmmss.jpg`；提示里带保存位置、文件名与实际像素；同一张图同内容重复保存会提示，并提供「再存一份」。 |
| 5 | 导出尺寸不告知（P1） | 保存提示回显实际分辨率（如 `4080×3619`）。导出仍按内存预算降采样，避免 50MP 原图 OOM。 |
| 6 | 水印时间与相册不一致（P1） | 读取 `OffsetTimeOriginal` 并换算到设备时区（无该字段时按本地墙上时间输出），与系统相册一致。 |
| 7 | 设置沿用 / Reset 语义（P2） | 换图时只沿用全局默认（样式 / G 标识 / 签名 / 颜色），型号、日期、曝光、经纬度一律取本图 EXIF，不再继承上一张；Reset 改名「仅恢复照片信息」并支持撤销。 |
| 8 | 竖图水印贴底（P2） | 悬浮水印下边距改为 `max(宽×5.2%, 高×4.5%)`，并设上限，9:16 竖图不再贴边。 |
| 9 | 分享入口重复 / 无设置入口（P2） | 去掉底部重复的分享按钮（保留顶栏）；首页新增「关于」，显示版本、隐私说明与默认值沿用说明；横屏按建议锁定竖屏。 |

## 六、素材与许可

| 素材 | 来源 | 说明 |
| --- | --- | --- |
| Google Sans | fonts.googleapis.com（v76 变量字体静态化） | Google 专有字体，仅随本应用个人使用 |
| Material Symbols Rounded | google/material-design-icons（fonts.google.com/icons） | Apache License 2.0 |
| Google「G」标识 | Wikimedia Commons（四色 G） | Google 商标，仅用于生成本工具的水印 |
| 示例照片 | picsum.photos | Unsplash License，仅用于测试 |

## 七、已知取舍

- 悬浮样式按需求为**纯白无边框**，遇到纯白背景（雪景、白墙）对比度天然偏低；需要绝对可读时切换到「底部留白」即可。
- 中文文案由系统 CJK 字体回退渲染，与 Google Sans 的拉丁字形会有细微差异。
- 一次处理一张照片，没有批量队列：这是为了把动线压到最短，批量需求可以后续再加。