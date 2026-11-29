## 这个 PR 做了什么

<!-- 一句话说明，例如：修复竖屏水印下边距过小 -->

## 相关 Issue

Closes #

## 自查清单

- [ ] `./gradlew :app:testDebugUnitTest` 通过
- [ ] 改了渲染器：已检查 `app/build/preview/` 里新生成的图，确认悬浮/留白两种样式都没退化
- [ ] 没有提交 Google Sans 字体、keystore、个人照片或任何 token
- [ ] 文案改动同时更新了 `values/strings.xml` 与 `values-en/strings.xml`
- [ ] 功能改动在真机（或有代表性的机型）上验证过

## 截图 / 录屏（UI 改动必填）

<!-- 水印渲染相关的改动请贴 app/build/preview 里的成图 -->
