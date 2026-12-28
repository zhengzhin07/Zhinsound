#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/screens
xcodegen generate
common=(-project ZhinGlass.xcodeproj -scheme ZhinGlass -derivedDataPath "$PWD/build/Derived" -quiet)
if [[ "${1:-device}" == device ]]; then
    xcodebuild "${common[@]}" -configuration Release -destination 'generic/platform=iOS' CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build
    src="build/Derived/Build/Products/Release-iphoneos/ZhinGlass.app"
    test -x "$src/ZhinGlass"
    xcrun lipo -archs "$src/ZhinGlass" | grep -qw arm64
    ls -lh "$src"
    test -s "$src/covers.png"
    for n in {0..5}; do test -s "$src/s$n.m4a"; done
    test "$(plutil -extract CFBundleIdentifier raw -o - "$src/Info.plist")" = app.zhinsound.liquiddemo
    stage="$(mktemp -d "$PWD/build/device.XXXXXXXX")"
    mkdir -p "$stage/Payload"
    ditto "$src" "$stage/Payload/ZhinGlass.app"
    (cd "$stage"; zip -qry ZhinGlass.ipa Payload)
    mv "$stage/ZhinGlass.ipa" build/ZhinGlass.ipa
    unzip -tq build/ZhinGlass.ipa
    shasum -a 256 build/ZhinGlass.ipa
else
    xcodebuild "${common[@]}" -configuration Debug -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO ARCHS=arm64 build
    src="build/Derived/Build/Products/Debug-iphonesimulator/ZhinGlass.app"
    for family in compact large; do
        IFS=$'\t' read -r device name os < <(python3 ../native/Scripts/select_simulator.py "$family")
        echo "$family $name $os" | tee -a build/screens/devices.txt
        xcrun simctl bootstatus "$device" -b
        trap 'xcrun simctl shutdown "$device" || true' EXIT
        xcrun simctl install "$device" "$src"
        for view in Home Tools Player Saved Search; do
            pid=$(xcrun simctl launch --terminate-running-process "$device" app.zhinsound.liquiddemo "-Review$view" -AppleLanguages '(vi)' -AppleLocale vi_VN | awk '{ print $NF }')
            sleep 4
            kill -0 "$pid"
            xcrun simctl io "$device" screenshot "build/screens/$family-$view.png"
        done
        if [[ "$family" == large ]]; then
            xcodebuild "${common[@]}" -configuration Debug -destination "platform=iOS Simulator,id=$device" -parallel-testing-enabled NO CODE_SIGNING_ALLOWED=NO test
        fi
        xcrun simctl shutdown "$device"
        trap - EXIT
    done
fi
