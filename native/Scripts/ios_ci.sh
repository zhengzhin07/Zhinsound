#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
mkdir -p .xcode-build/screenshots
xcodegen generate --spec project.yml
xcodebuild -list -project ZhinsoundNative.xcodeproj

package_ipa() {
xcodebuild build -project ZhinsoundNative.xcodeproj -scheme Zhinsound \
    -configuration Release -destination 'generic/platform=iOS' \
    -derivedDataPath .xcode-build/device CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO
app=".xcode-build/device/Build/Products/Release-iphoneos/Zhinsound.app"
[[ -x "$app/Zhinsound" ]]
stage="$(mktemp -d '.xcode-build/package.XXXXXXXX')"
mkdir "$stage/Payload"
ditto "$app" "$stage/Payload/Zhinsound.app"
output="$PWD/.xcode-build/Zhinsound-native-unsigned.ipa"
( cd "$stage" && zip -qry "$output" Payload )
unzip -tq "$output"
python3 - <<'PY'
import plistlib
import zipfile

prefix = "Payload/Zhinsound.app/"
with zipfile.ZipFile(".xcode-build/Zhinsound-native-unsigned.ipa") as bundle:
    meta = plistlib.loads(bundle.read(prefix + "Info.plist"))
    assert meta["CFBundleIdentifier"] == "app.zhinsound.native"
    assert meta["UIBackgroundModes"] == ["audio"]
    for name in ["Zhinsound", "neon-rain.mp3", "first-light.m4a", "horizon.flac", "neon-rain.lrc", "LICENSE"]:
        assert prefix + name in bundle.namelist(), name
PY
shasum -a 256 "$output"
rm -rf -- "$stage"
}

review_simulators() {
    local failed=0
    for family in "$@"; do
        if ! IFS=$'\t' read -r device model runtime < <(python3 Scripts/select_simulator.py "$family"); then
            echo "Unavailable simulator: $family" | tee -a .xcode-build/screenshots/devices.txt
            failed=1
            continue
        fi
        echo "$family: $model on $runtime" | tee -a .xcode-build/screenshots/devices.txt
        xcrun simctl boot "$device" || true
        xcrun simctl bootstatus "$device" -b
        result=".xcode-build/ui-$family.xcresult"
        status=0
        xcodebuild test -project ZhinsoundNative.xcodeproj -scheme Zhinsound \
            -destination "platform=iOS Simulator,id=$device" -parallel-testing-enabled NO \
            -derivedDataPath .xcode-build/simulator -resultBundlePath "$result" \
            CODE_SIGNING_ALLOWED=NO || status=$?
        if [[ -d "$result" ]]; then
            output=".xcode-build/screenshots/$family"
            xcrun xcresulttool export attachments --path "$result" --output-path "$output"
            xcrun xcresulttool get test-results summary --path "$result" > "$output/test-summary.json"
        fi
        xcrun simctl shutdown "$device"
        if ((status != 0)); then
            echo "UI tests failed on $model" >&2
            failed=1
        fi
    done
    return "$failed"
}

case "${1:-all}" in
    package) package_ipa ;;
    review)
        case "${2:-all}" in
            compact|large) review_simulators "$2" ;;
            all) review_simulators compact large ;;
            *) echo "Use review compact, review large or review all" >&2; exit 2 ;;
        esac
        ;;
    all) package_ipa; review_simulators compact large ;;
    *) echo "Use package, review or all" >&2; exit 2 ;;
esac
