#!/usr/bin/env bash
set -euo pipefail
device="$1"
container="$2"
output="$3"
family="$4"
probe="$output/tap"
mkdir -p "$probe"
fixtureScript="$PWD/zhinsound-build/qa/silence.py"
cp zhinsound-build/qa/tap/{Host.swift,PlaybackUITests.swift,project.yml} "$probe/"
cd "$probe"
if ! command -v xcodegen >/dev/null; then
    HOMEBREW_NO_AUTO_UPDATE=1 brew install xcodegen
fi
xcodegen generate
proof="$container/Library/Caches/zhin-tap.txt"
test ! -e "$proof"
skip="$container/Library/Caches/zhin-intro-skipped.txt"
test ! -e "$skip"
python3 "$fixtureScript" "$container/Library/Caches" > "$probe/http.log" &
fixture=$!
trap 'kill "$fixture" 2>/dev/null || true' EXIT
for _ in {1..50}; do [[ -s "$container/Library/Caches/zhin-test-port.txt" ]] && break; sleep 0.1; done
test -s "$container/Library/Caches/zhin-test-port.txt"
xcodebuild test -project PlaybackProbe.xcodeproj -scheme PlaybackProbe \
    -destination "platform=iOS Simulator,id=$device" -derivedDataPath "$probe/Derived" \
    -parallel-testing-enabled NO CODE_SIGNING_ALLOWED=NO
for _ in {1..65}; do [[ -s "$proof" ]] && break; sleep 0.2; done
grep -E '^tap=played proxyPort=[1-9][0-9]* startupMs=[0-9]+ forwardMs=[0-9]+ backMs=[0-9]+$' "$proof"
cp "$proof" "$output/screens/$family-tap.txt"
grep -q '^served' "$probe/http.log"
network="$container/Library/Caches/zhin-http-start.txt"
grep -Ex 'http=playing firstPositionMs=[1-9][0-9]*' "$network"
cp "$network" "$output/screens/$family-http-start.txt"
grep -Fx skipped "$skip"
cp "$skip" "$output/screens/$family-intro-skipped.txt"
