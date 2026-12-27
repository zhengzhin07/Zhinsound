#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
xcodegen generate --spec project-online.yml
export ORG_GRADLE_PROJECT_nightly=false

IFS=$'\t' read -r device model runtime < <(python3 Scripts/select_simulator.py compact)
printf '%s on %s\n' "$model" "$runtime"
xcrun simctl boot "$device" || true
trap 'xcrun simctl shutdown "$device"' EXIT
xcrun simctl bootstatus "$device" -b

build="$PWD/.xcode-build/online-review"
mkdir -p "$build"
result="$build/provider.xcresult"
xcodebuild -project ZhinsoundOnline.xcodeproj -scheme Zhinsound \
    -destination "platform=iOS Simulator,id=$device" \
    -derivedDataPath "$build" -resultBundlePath "$result" -parallel-testing-enabled NO \
    -only-testing:ZhinsoundUITests/ProviderEntryTests CODE_SIGNING_ALLOWED=NO test
xcrun xcresulttool export attachments --path "$result" --output-path "$build/screenshots"
xcrun xcresulttool get test-results summary --path "$result" > "$build/screenshots/test-summary.json"
