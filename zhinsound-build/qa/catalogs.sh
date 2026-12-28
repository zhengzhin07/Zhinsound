#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
[[ "$(uname -s)" == Linux ]] || { echo 'This check needs Linux XDG directories.' >&2; exit 2; }
mkdir -p build/tmp
scratch="$(mktemp -d "$PWD/build/tmp/zhin-catalogs.XXXXXXXX")"
./gradlew -I zhinsound-build/qa/catalogs.gradle "-Dzhin.test.home=$scratch" \
    :composeApp:probeClasspath --no-configuration-cache -Pnightly=false "$@"
export HOME="$scratch" XDG_DATA_HOME="$scratch/data" XDG_CACHE_HOME="$scratch/cache"
mkdir -p "$XDG_DATA_HOME" "$XDG_CACHE_HOME"
run_scenario() {
    timeout 40 java -Duser.home="$scratch" -Djava.awt.headless=true \
        -cp "$(cat "$scratch/probe.classpath")" org.spotube.spotube.catalogtest.OfflineCatalogProbeKt "$@"
}
run_scenario first 'YouTube Music'
run_scenario switch 'YouTube Music'
run_scenario remove Spotify
run_scenario removed Spotify
export XDG_DATA_HOME="$scratch/upgrade-data" XDG_CACHE_HOME="$scratch/upgrade-cache"
mkdir -p "$XDG_DATA_HOME" "$XDG_CACHE_HOME"
run_scenario seed21 Spotify
run_scenario upgrade Spotify
run_scenario switch Spotify
