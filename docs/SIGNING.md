# Signing and verification / 签名与校验

下载 APK 后，先比较发布页的 SHA-256，再用 Android SDK 的 apksigner 核对证书指纹。公开证书仅用于验证。个人构建请使用自己的密钥，妥善备份并保持私密。不同签名的同包名 APK 无法直接覆盖安装，调试版可独立安装。

Compare the APK hash against SHA256SUMS from the release, then check the signer. The [public certificate](release-cert.pem) identifies the release signer. Keep your own signing key outside the repository and back it up. Android requires a matching signer to update this package. Debug builds use a separate application ID.

**Certificate SHA-256 / 证书指纹**

```text
3293fc6e0e55f27a3a8da953ceab3998038e6f8de92552bad14a7203f213ce9e
```

```sh
# Linux
sha256sum -c SHA256SUMS
# Windows PowerShell
Get-FileHash .\ChromaDrawer-0.6.1.apk -Algorithm SHA256
# Android SDK Build Tools
apksigner verify --verbose --print-certs ChromaDrawer-0.6.1.apk
```

## Sign a personal build / 签署个人版本

Add the JDK and Android SDK Build Tools to PATH. Run from the repository root. Choose a new key path outside the project. Enter passwords at the prompts. Generate the key once and reuse it for your own updates.

将 JDK 和 SDK Build Tools 加入 PATH，在仓库根目录执行。首次生成密钥时按提示输入密码，后续更新沿用自己的密钥。Windows 使用 `.\gradlew.bat`。

```sh
keytool -genkeypair -keystore ../my-drawer.p12 -storetype PKCS12 -alias drawer -keyalg RSA -keysize 3072 -validity 10000
./gradlew :app:assembleRelease
apksigner sign --ks ../my-drawer.p12 --out personal.apk app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify --verbose personal.apk
```
