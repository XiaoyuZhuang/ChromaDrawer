# Contributing / 参与开发

Please include the Android version, device model, keyboard mode and steps to reproduce in bug reports. Crop private app names from screenshots. Keep changes focused and include a regression case for changes to search or color sorting.

反馈问题时请说明 Android 版本、机型、键盘模式和复现步骤。截图请遮挡私人应用信息。修改搜索或取色逻辑时，请补充回归测试。

| File | Purpose / 用途 |
| --- | --- |
| Main.java | Android UI, installed apps, local settings / 界面、应用列表与设置 |
| Match.java | Pinyin, nine-key and fuzzy matching / 拼音、九宫格和模糊匹配 |
| Tone.java | Color extraction and ordering / 取色与排序 |
| tests/Test.java | JVM smoke tests / 搜索和取色测试 |

Run `./gradlew smokeTest :app:assembleDebug` before opening a pull request. For UI changes, check both grids with labels on and off. Keep signing keys and machine-specific paths out of commits.

提交前运行上述命令。修改界面后请检查常用页、搜索页以及名称显示开关。请勿提交私钥或本机路径。
