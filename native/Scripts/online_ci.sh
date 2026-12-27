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
[[ "$(plutil -extract UIBackgroundModes.0 raw -o - "$app/Info.plist")" == audio ]]
test -f "$app/Spotify.smplug"
test -f "$app/YouTubeMusic.smplug"
cmp -s "$app/Spotify.smplug" Plugins/Spotify.smplug
cmp -s "$app/YouTubeMusic.smplug" Plugins/YouTubeMusic.smplug
cmp -s "$app/LICENSE" ../LICENSE
python3 - "$app" <<'PY'
from pathlib import Path
import sys

audio_extensions = {".mp3", ".m4a", ".flac", ".lrc", ".aac", ".wav", ".ogg", ".aiff"}
files = [path for path in Path(sys.argv[1]).rglob("*") if path.is_file()]
bundled_music = [str(path) for path in files if path.suffix.lower() in audio_extensions]
assert not bundled_music, f"Online build contains bundled music: {bundled_music}"
print("Verified that the online build contains no music or lyric files.")
PY
stage="$(mktemp -d "$build/package.XXXXXXXX")"
trap 'rm -rf -- "$stage"' EXIT
mkdir -p "$stage/Payload"
ditto "$app" "$stage/Payload/Zhinsound.app"
ipa="$build/Zhinsound-online-unsigned.ipa"
rm -f -- "$ipa"
( cd "$stage" && zip -qry "$ipa" Payload )
unzip -tq "$ipa"
shasum -a 256 "$ipa"
