#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
output="$PWD/build/zhin-review"
screens="$output/screens"
mkdir -p "$screens"
pod install --project-directory=iosApp
touch iosApp/Pods/.ensure-pods-stamp
export ORG_GRADLE_PROJECT_nightly=false
xcodebuild -workspace iosApp/iosApp.xcworkspace -scheme iosApp \
  -configuration Debug -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath "$output" CODE_SIGNING_ALLOWED=NO ARCHS=arm64 ONLY_ACTIVE_ARCH=YES build

app="$output/Build/Products/Debug-iphonesimulator/Zhinmusic.app"
bundle="$(plutil -extract CFBundleIdentifier raw -o - "$app/Info.plist")"
for family in compact large; do
    IFS=$'\t' read -r device model runtime < <(python3 native/Scripts/select_simulator.py "$family")
    printf '%s %s %s\n' "$family" "$model" "$runtime" >> "$screens/devices.txt"
    xcrun simctl bootstatus "$device" -b
    trap 'xcrun simctl shutdown "$device" || true' EXIT
    xcrun simctl install "$device" "$app"
    container="$(xcrun simctl get_app_container "$device" "$bundle" data)"
    for scene in first plugins settings library search welcome home; do
        launch="$(xcrun simctl launch --terminate-running-process "$device" "$bundle" -ZhinReview "$scene" -AppleLanguages '(vi)' -AppleLocale vi_VN)"
        pid="$(echo "$launch" | awk '{print $NF}')"
        if [[ "$scene" == first || "$scene" == home ]]; then
            proof="$container/Library/Caches/zhin-$scene.txt"
            for _ in {1..30}; do
                [[ -s "$proof" ]] && break
                kill -0 "$pid" 2>/dev/null || break
                sleep 1
            done
            if [[ -s "$proof" ]]; then
                cp "$proof" "$screens/$family-$scene.txt"
                echo "$family $scene $(cat "$proof")"
            fi
        fi
        sleep 7
        xcrun simctl io "$device" screenshot "$screens/$family-$scene.png"
        if ! kill -0 "$pid" 2>/dev/null; then
            find "$HOME/Library/Logs/DiagnosticReports" -name 'Zhinmusic*.ips' -exec cp {} "$screens" \;
            exit 1
        fi
    done
    grep -qx 'ready generation=2' "$screens/$family-first.txt"
    cmp "$screens/$family-first.txt" "$screens/$family-home.txt"
    xcrun simctl shutdown "$device"
    trap - EXIT
done
