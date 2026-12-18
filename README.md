# ChromaDrawer · 彩虹抽屉

**极简到连设置也只是一个图标。** 打开常用页，整屏就是一张图标网格。加号、放大镜和设置齿轮占据前三格，和应用并排。没有常驻顶栏、标签栏或应用计数。关掉名称，就只剩图标。

**A minimalist Android app drawer. Even Settings is an icon.** Favorites opens straight to a grid. Add, Search and Settings sit alongside your apps in the first three cells. Hide labels for an icons-only view with no toolbar, tab bar or app count.

[中文](#中文) · [English](#english) · [Download APK / 下载](https://github.com/XiaoyuZhuang/ChromaDrawer/releases/latest) · [MIT](LICENSE)

<p align="center">
  <img src="docs/drawer-preview.png" width="620" alt="左边是常用页，添加、搜索和设置都在第一行。右边是带内置键盘的搜索页。Favorites on the left and Search with the built-in keyboard on the right.">
</p>
<p align="center">
  <em>界面模拟图 · 左侧为常用，右侧为搜索 · 均已隐藏应用名称</em><br>
  <em>UI mockups · Favorites (left) and Search (right) with app labels hidden</em>
</p>

## 中文

按图标颜色找应用，或输入拼音首字母搜索。把彩虹抽屉放在原来的桌面上，不用更换启动器。支持 Android 10 及以上，界面为简体中文。

### 第一次使用

1. 从 [Releases](https://github.com/XiaoyuZhuang/ChromaDrawer/releases/latest) 下载并安装 APK。首次打开时，勾选常用应用，点「完成」。
2. 在常用页点第一个加号调整收藏。点第二个放大镜查看全部应用，点第三个齿轮进入设置。
3. 在搜索页点星标回到常用，点齿轮进入设置。设置自动保存，返回即可。

| 页面 | 固定入口 | 其余网格 |
| --- | --- | --- |
| 常用 | ＋ 添加 · 搜索 · 设置 | 自己选定的应用 |
| 搜索 | ★ 常用 · 设置 | 空输入时显示全部应用，输入后显示匹配结果 |

### 按颜色找，或直接输入

白底带小黄点的图标，用「全图平均」通常归到白色，改用「忽略底色」可以突出黄色。也可以选「面积最大色」或「鲜艳色优先」。长按图标可以单独指定颜色。

试着用 `XY` 搜「闲鱼」。忘记一个字母时可以输入 `XANY`，错按一个字母时可以试试 `XOANY`。九宫格输入 `99` 也能匹配首字母。拼音转换依赖设备系统，部分多音字可能与预期不同。想直接输入中文，可以打开「系统键盘」。

在设置中统一调整列数、间距、形状和应用名称。想让图标紧密排列，可以关闭名称、选正方形、把间距调到零。图标自身的透明留白仍会保留。主题可跟随系统，也可选深色或浅色。主页支持纯色和相册图片，文字支持自动黑白、反色、自定义颜色和描边。

> **从早期测试版升级**　公开版使用全新的签名。若已安装同包名的本地测试版，请先记录常用列表和设置，再卸载旧版并安装此 APK。卸载会清除应用数据。首次安装无需此步骤。
>
> **Earlier local builds**　The public release uses a new signing key. If you have the earlier local build with the same package ID, record your preferences and favorites before uninstalling it. Uninstalling clears app data. New users can install the APK directly.

### 数据与构建

应用在本机读取可启动应用的名称和图标，偏好、常用列表和所选背景副本保存在应用私有目录。应用没有申请联网权限。选择系统键盘后，输入由你选用的输入法处理。

使用 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。用 Android Studio 打开仓库根目录，或运行下方命令。调试版的包名带 `.debug`，可与发布版共存。[签名与校验](docs/SIGNING.md) · [参与开发](CONTRIBUTING.md)

## English

Find apps by icon color or Pinyin initials. Open ChromaDrawer from your existing home screen and keep your default launcher. Requires Android 10 or later. The interface is in Simplified Chinese.

### Get started

Download the APK from [Releases](https://github.com/XiaoyuZhuang/ChromaDrawer/releases/latest). On first launch, select your favorites and tap **完成** (Done).

| Screen | First grid shortcuts | Remaining cells |
| --- | --- | --- |
| 常用 · Favorites | Add, Search, Settings | Your selected apps |
| 搜索 · Search | Favorites, Settings | All launchable apps until you type |

Settings save automatically. Use Back to return to the grid.

### Find an app

- **Color.** A small yellow mark on a white icon usually sorts with white under whole-image averaging. Ignore the connected background to emphasize yellow. You can also prioritize the largest color group or vivid colors. Long-press an icon to override its color.
- **Search.** Try `XY`, `XANY` or `XOANY` for 闲鱼 (Xianyu), or enter `99` on the nine-key layout. Pinyin conversion uses Android's transliterator and can misread characters with multiple pronunciations. Enable the system keyboard for Chinese input.
- **Layout.** Set one column count for all grids. Adjust icon spacing, shape, labels and sorting. Choose a theme, solid color or background photo, then adjust text color and outlines.

### Privacy

ChromaDrawer reads launchable app names and icons locally. Preferences, favorites and the selected wallpaper copy stay in app-private storage. The app requests no Internet permission. If you enable the system keyboard, your chosen input method processes your input.

### Build / 构建

Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` or open the project in Android Studio. On Windows replace `./gradlew` with `.\gradlew.bat`.

```sh
./gradlew smokeTest :app:assembleDebug
./gradlew :app:assembleRelease
```

- Debug · 调试版 — `app/build/outputs/apk/debug/app-debug.apk` (separate `.debug` package)
- Release · 未签名发布版 — `app/build/outputs/apk/release/app-release-unsigned.apk`

[Signing and verification](docs/SIGNING.md) · [Contributing](CONTRIBUTING.md) · [Changelog](CHANGELOG.md) · [MIT license](LICENSE)
