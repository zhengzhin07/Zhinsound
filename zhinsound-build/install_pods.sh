#!/usr/bin/env bash
# GitHub's fresh Macs occasionally lose the CocoaPods CDN before the first spec download.
set -euo pipefail
cd "$(dirname "$0")/.."
for delay in 0 12 30; do
    if (( delay > 0 )); then sleep "$delay"; fi
    if pod install --project-directory=iosApp; then
        touch iosApp/Pods/.ensure-pods-stamp
        exit 0
    fi
done
echo "CocoaPods failed after three attempts" >&2
exit 1
