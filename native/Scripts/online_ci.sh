#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
xcodegen generate --spec project-online.yml
export ORG_GRADLE_PROJECT_nightly=false

build="$PWD/.xcode-build/online"
xcodebuild -project ZhinsoundOnline.xcodeproj -scheme Zhinsound \
    -configuration Release -sdk iphoneos -destination 'generic/platform=iOS' \
    -derivedDataPath "$build" CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO \
    CODE_SIGN_IDENTITY= DEVELOPMENT_TEAM= build

app="$build/Build/Products/Release-iphoneos/Zhinsound.app"
test -x "$app/Zhinsound"
test -f "$app/NOTICE.txt"
[[ "$(plutil -extract CADisableMinimumFrameDurationOnPhone raw -o - "$app/Info.plist")" == true ]]
cmp -s "$app/LICENSE" ../LICENSE
stage="$(mktemp -d "$build/package.XXXXXXXX")"
trap 'rm -rf -- "$stage"' EXIT
mkdir -p "$stage/Payload"
ditto "$app" "$stage/Payload/Zhinsound.app"
ipa="$build/Zhinsound-SwiftUI-provider-unsigned.ipa"
rm -f -- "$ipa"
( cd "$stage" && zip -qry "$ipa" Payload )
unzip -tq "$ipa"
shasum -a 256 "$ipa"
