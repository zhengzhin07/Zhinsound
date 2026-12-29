#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
output="$PWD/build/zhin-review"
screens="$output/screens"
mkdir -p "$screens"
bash zhinsound-build/install_pods.sh
export ORG_GRADLE_PROJECT_nightly=false
xcodebuild -workspace iosApp/iosApp.xcworkspace -scheme iosApp \
  -configuration Debug -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath "$output" CODE_SIGNING_ALLOWED=NO ARCHS=arm64 ONLY_ACTIVE_ARCH=YES build

app="$output/Build/Products/Debug-iphonesimulator/Zhinsound.app"
if [[ ! -e "$app/ZhinsoundSnow.mp4" ]]; then
    xcrun swift zhinsound-build/intro_fixture.swift "$app/ZhinsoundSnow.mp4"
fi
bundle="$(plutil -extract CFBundleIdentifier raw -o - "$app/Info.plist")"
for family in compact large; do
    IFS=$'\t' read -r device model runtime < <(python3 native/Scripts/select_simulator.py "$family")
    printf '%s %s %s\n' "$family" "$model" "$runtime" >> "$screens/devices.txt"
    xcrun simctl bootstatus "$device" -b
    trap 'xcrun simctl shutdown "$device" || true' EXIT
    xcrun simctl install "$device" "$app"
    container="$(xcrun simctl get_app_container "$device" "$bundle" data)"
    rm -f "$container/Library/Caches/zhin-glass-state.txt" \
          "$container/Library/Caches/zhin-intro-title.txt" "$container/Library/Caches/zhin-intro-completed.txt" \
          "$container/Library/Caches/zhin-intro-dissolved.txt" "$container/Library/Caches/zhin-artwork.txt"
    # Real VLC end-of-media test. These files live only inside the simulator cache.
    python3 - "$container/Library/Caches" <<'PY'
from pathlib import Path
import shutil, sys, wave
cache = Path(sys.argv[1])
cache.mkdir(parents=True, exist_ok=True)
shutil.copyfile("composeApp/src/commonMain/composeResources/drawable/zhin_mark.png", cache / "review-cover.png")
for letter, seconds in (("a", 4), ("b", 60)):
    with wave.open(str(cache / f"review-{letter}.wav"), "wb") as stream:
        stream.setparams((1, 2, 44100, 0, "NONE", "NONE"))
        stream.writeframes(bytes(seconds * 44100 * 2))
PY
    for scene in first plugins settings playback library search welcome glass home mini lyrics player; do
        # Simulators share the Mac loopback interface. Hold the default port for the second player run.
        if [[ "$family" == large && "$scene" == player ]]; then
            xcrun simctl terminate "$device" "$bundle"
            marker="$output/hold-port-$$"
            python3 - "$marker" <<'PY' &
import pathlib, socket, sys, time
with socket.socket() as listener:
    listener.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    listener.bind(("127.0.0.1", 14769))
    listener.listen()
    pathlib.Path(sys.argv[1]).touch()
    time.sleep(180)
PY
            holder=$!
            trap 'kill "$holder" 2>/dev/null || true; xcrun simctl shutdown "$device" || true' EXIT
            for _ in {1..50}; do [[ -e "$marker" ]] && break; sleep 0.1; done
            [[ -e "$marker" ]]
        fi
        launch="$(xcrun simctl launch --terminate-running-process "$device" "$bundle" -ZhinReview "$scene" -AppleLanguages '(vi)' -AppleLocale vi_VN)"
        pid="$(echo "$launch" | awk '{print $NF}')"
        if [[ "$scene" == first ]]; then
            for _ in {1..150}; do
                [[ -s "$container/Library/Caches/zhin-intro-title.txt" ]] && break
                sleep 0.1
            done
            xcrun simctl io "$device" screenshot "$screens/$family-intro.png"
        fi
        proof="$container/Library/Caches/zhin-$scene.txt"
        for _ in {1..120}; do
            [[ -s "$proof" ]] && break
            kill -0 "$pid" 2>/dev/null || break
            sleep 1
        done
        sleep 8
        if [[ -s "$proof" ]]; then
            cp "$proof" "$screens/$family-$scene.txt"
            echo "$family $scene $(cat "$proof")"
        fi
        xcrun simctl io "$device" screenshot "$screens/$family-$scene.png"
        if [[ "$scene" == first ]]; then
            for phase in title completed dissolved; do
                path="$container/Library/Caches/zhin-intro-$phase.txt"
                grep -qx "$phase" "$path"
                cp "$path" "$screens/$family-intro-$phase.txt"
            done
        fi
        if [[ "$scene" == home ]]; then
            marker="$container/Library/Caches/zhin-zing.txt"
            grep -Ex 'zing=(live|saved) rows=[1-9][0-9]*' "$marker"
            cp "$marker" "$screens/$family-zing.txt"
        fi
        if [[ "$scene" == glass ]]; then
            grep -qx expanded "$container/Library/Caches/zhin-glass-state.txt"
        fi
        if ! kill -0 "$pid" 2>/dev/null; then
            find "$HOME/Library/Logs/DiagnosticReports" -name 'Zhinsound*.ips' -exec cp {} "$screens" \;
            exit 1
        fi
    done
    if [[ -f "$container/Library/Caches/zhin-artwork.txt" ]]; then
        cp "$container/Library/Caches/zhin-artwork.txt" "$screens/$family-artwork.txt"
    fi
    cp "$container/Library/Caches/zhin-player-metrics.txt" "$screens/$family-player-metrics.txt"
    cat "$screens/$family-player-metrics.txt"
    echo
    grep -Eq '^proxyPort=[1-9][0-9]* naturalEnd=01->02 ' "$screens/$family-player-metrics.txt"
    if [[ "$family" == large ]]; then
        if grep -q '^proxyPort=14769 ' "$screens/$family-player-metrics.txt"; then exit 1; fi
        kill "$holder"
        wait "$holder" || true
        trap 'xcrun simctl shutdown "$device" || true' EXIT
    fi
    for state in first plugins settings playback library search welcome glass home mini lyrics player; do
        grep -qx 'ready generation=15' "$screens/$family-$state.txt"
    done
    cmp "$screens/$family-first.txt" "$screens/$family-home.txt"
    if [[ "$family" == large ]]; then
        bash zhinsound-build/qa/tap.sh "$device" "$container" "$output" "$family"
    fi
    xcrun simctl shutdown "$device"
    trap - EXIT
done
xcrun swift zhinsound-build/check_glass.swift "$screens"
