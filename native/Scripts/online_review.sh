#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
xcodegen generate --spec project-online.yml
export ORG_GRADLE_PROJECT_nightly=false

IFS=$'\t' read -r device model runtime < <(python3 Scripts/select_simulator.py compact)
printf '%s on %s\n' "$model" "$runtime"
xcrun simctl boot "$device" || true
build="$PWD/.xcode-build/online-review"
mkdir -p "$build"
trap 'xcrun simctl shutdown "$device" || true' EXIT
xcrun simctl bootstatus "$device" -b

result="$build/catalog.xcresult"
status=0
xcodebuild -project ZhinsoundOnline.xcodeproj -scheme Zhinsound \
    -destination "platform=iOS Simulator,id=$device" \
    -derivedDataPath "$build" -resultBundlePath "$result" -parallel-testing-enabled NO \
    CODE_SIGNING_ALLOWED=NO test || status=$?
if [[ -d "$result" ]]; then
    mkdir -p "$build/screenshots"
    xcrun xcresulttool export attachments --path "$result" --output-path "$build/screenshots" || true
    xcrun xcresulttool get test-results summary --path "$result" > "$build/screenshots/test-summary.json" || true
fi
if ((status != 0)); then
    mkdir -p "$build/screenshots"
    report_dirs=("$HOME/Library/Logs/DiagnosticReports"
                 "$HOME/Library/Developer/CoreSimulator/Devices/$device/data/Library/Logs/CrashReporter")
    for reports in "${report_dirs[@]}"; do
        if [[ -d "$reports" ]]; then
            find "$reports" -type f \( -name 'Zhinsound*.ips' -o -name 'Zhinsound*.crash' \) \
                -exec cp -p {} "$build/screenshots/" \;
        fi
    done
fi
exit "$status"
