#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

for command in xcodebuild pod java rustup zip ditto; do
    if ! command -v "$command" >/dev/null; then
        printf 'Missing build tool: %s\n' "$command" >&2
        exit 1
    fi
done

output="$PWD/build/zhinsound-ios"
ipa="$output/Zhinmusic-unsigned-1.0.ipa"
if [[ -e "$ipa" ]]; then
    printf 'Output already exists: %s\n' "$ipa" >&2
    exit 1
fi

pod install --project-directory=iosApp
touch iosApp/Pods/.ensure-pods-stamp

export ORG_GRADLE_PROJECT_nightly=false
xcodebuild -workspace iosApp/iosApp.xcworkspace -scheme iosApp \
    -configuration Release -sdk iphoneos -destination 'generic/platform=iOS' \
    -derivedDataPath "$output" CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO \
    CODE_SIGN_IDENTITY= DEVELOPMENT_TEAM= build

app="$output/Build/Products/Release-iphoneos/Zhinmusic.app"
[[ -x "$app/Zhinmusic" ]]
cmp -s "$app/LICENSE.txt" LICENSE
cmp -s "$app/NOTICE.txt" iosApp/iosApp/NOTICE.txt
test -f "$app/Frameworks/MobileVLCKit.framework/MobileVLCKit"
[[ "$(plutil -extract CFBundleDisplayName raw -o - "$app/Info.plist")" == Zhinmusic ]]
[[ "$(plutil -extract UIBackgroundModes.0 raw -o - "$app/Info.plist")" == audio ]]
stage="$(mktemp -d "$output/package.XXXXXXXX")"
trap 'rm -rf -- "$stage"' EXIT
mkdir -p "$stage/Payload"
ditto "$app" "$stage/Payload/Zhinmusic.app"
( cd "$stage" && zip -qry "$ipa" Payload )
printf '%s\n' "$ipa"
