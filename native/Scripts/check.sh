#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
swift test
find App UITests -name '*.swift' -print0 | xargs -0 swiftc -frontend -parse

python3 - <<'PY'
import json
import plistlib
from pathlib import Path

info = plistlib.loads(Path("App/Info.plist").read_bytes())
assert info["UIBackgroundModes"] == ["audio"], "Enable background audio"
assert info["CFBundleDisplayName"] == "$(APP_DISPLAY_NAME)", "Display name is configurable"
catalog = Path("App/Assets.xcassets/AppIcon.appiconset")
for entry in json.loads((catalog / "Contents.json").read_text())["images"]:
    assert (catalog / entry["filename"]).is_file()
files = {name.suffix for name in Path("App/Media").iterdir()}
assert {".mp3", ".m4a", ".flac", ".lrc"} <= files
print("Checked info plist, assets and demo formats.")
PY
