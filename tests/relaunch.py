"""Exercise the launcher -> drawer -> ordinary activity -> Home -> drawer path on a fresh emulator."""
import os
import re
from pathlib import Path
from subprocess import check_output
from tempfile import TemporaryDirectory
from time import sleep
from xml.etree import ElementTree as ET

DRAWER = "app.ink.chromadrawer.debug"
TARGET = "example.chromadrawer.target"
SDK = Path(os.environ["ANDROID_HOME"])
TOOLS = SDK / "build-tools/35.0.0"


def run(*args):
    return check_output(args, text=True).strip()


def shell(*args):
    return run("adb", "shell", *args)


def resumed():
    return next((s for s in shell("dumpsys", "activity", "activities").splitlines()
                 if "ResumedActivity" in s and "ActivityRecord{" in s), "")


def expect(package):
    for _ in range(30):
        line = resumed()
        if package + "/" in line:
            print(line.strip(), flush=True)
            return re.search(r" t(\d+)", line).group(1)
        sleep(.4)
    raise AssertionError((package, line))


def open_drawer():
    shell("am", "start", "-W", "-a", "android.intent.action.MAIN",
          "-c", "android.intent.category.LAUNCHER", "-f", "0x10200000",
          "-n", DRAWER + "/app.ink.chromadrawer.Main")
    return expect(DRAWER)


def tap(label):
    for _ in range(6):
        shell("uiautomator", "dump", "/sdcard/grid.xml")
        tree = ET.fromstring(shell("cat", "/sdcard/grid.xml"))
        for node in tree.iter("node"):
            if node.get("content-desc") == label or node.get("text") == label:
                x, y, r, b = map(int, re.findall(r"\d+", node.get("bounds")))
                shell("input", "tap", str((x + r) // 2), str((y + b) // 2))
                return
        sleep(.4)
    raise AssertionError((label, [n.get("content-desc") for n in tree.iter("node")]))


# A standard activity with no custom launch mode or task flags.
with TemporaryDirectory() as tmp:
    manifest = Path(tmp) / "AndroidManifest.xml"
    manifest.write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android"
        package="{TARGET}"><uses-sdk android:minSdkVersion="29" android:targetSdkVersion="34" />
        <application android:hasCode="false" android:label="AAAProbe">
          <activity android:name="android.app.Activity" android:exported="true">
            <intent-filter>
              <action android:name="android.intent.action.MAIN"/>
              <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
          </activity>
        </application></manifest>''')
    apk = Path(tmp) / "probe.apk"
    run(TOOLS / "aapt2", "link", "-I", SDK / "platforms/android-35/android.jar",
        "--manifest", manifest, "-o", apk)
    key = Path(tmp) / "probe.p12"
    run("keytool", "-genkeypair", "-alias", "probe", "-keyalg", "RSA", "-keystore", key,
        "-storepass", "android", "-dname", "CN=Probe", "-validity", "2")
    run(TOOLS / "apksigner", "sign", "--ks", key,
        "--ks-pass", "pass:android", apk)
    run("adb", "install", "-r", apk)

run("adb", "install", "-r", "app/build/outputs/apk/debug/app-debug.apk")
shell("input", "keyevent", "KEYCODE_WAKEUP")
shell("wm", "dismiss-keyguard")
shell("wm", "size", "1080x2200")
shell("wm", "density", "320")
sleep(2)
open_drawer()
tap("AAAProbe")
tap("完成")
for search in (False, True):
    if search:
        tap("搜索")
    before = expect(DRAWER)
    tap("AAAProbe")
    other = expect(TARGET)
    assert other != before, "Target was stacked inside the drawer task"
    shell("input", "keyevent", "KEYCODE_HOME")
    sleep(1)
    assert open_drawer() == before
    print("Passed:", "Search" if search else "Favorites", flush=True)
