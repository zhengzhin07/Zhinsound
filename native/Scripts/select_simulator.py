"""Choose a compact SE or a large Pro Max for the iOS review."""
import json
import re
import subprocess
import sys


def simulator_list(noun):
    return json.loads(subprocess.check_output(["xcrun", "simctl", "list", noun, "-j"], text=True))[noun]


def version(identifier):
    match = re.search(r"iOS-(\d+(?:-\d+)*)$", identifier)
    return tuple(map(int, match.group(1).split("-"))) if match else (0,)


def selected(family):
    devices = simulator_list("devices")
    types = simulator_list("devicetypes")
    runtimes = [
        runtime for runtime in simulator_list("runtimes")
        if runtime.get("isAvailable") and version(runtime["identifier"]) >= (17,)
    ]
    runtimes.sort(key=lambda runtime: version(runtime["identifier"]), reverse=True)
    predicate = (lambda name: "iPhone SE" in name) if family == "compact" else (
        lambda name: name.startswith("iPhone ") and "Pro Max" in name
    )
    for runtime in runtimes:
        existing = [item for item in devices.get(runtime["identifier"], [])
                    if item.get("isAvailable") and predicate(item["name"])]
        if existing:
            item = existing[-1]
            return item["udid"], item["name"], runtime["name"]
        candidates = [kind for kind in types if predicate(kind["name"])]
        supported = {value["identifier"] for value in runtime.get("supportedDeviceTypes", [])}
        for kind in candidates:
            if supported and kind["identifier"] not in supported:
                continue
            creation = subprocess.run(
                ["xcrun", "simctl", "create", f"Zhinsound {family} {kind['name']}",
                 kind["identifier"], runtime["identifier"]], capture_output=True, text=True
            )
            if creation.returncode == 0:
                return creation.stdout.strip(), kind["name"], runtime["name"]
    raise SystemExit(f"No compatible simulator for the required {family} iPhone")


if __name__ == "__main__":
    choice = sys.argv[1] if len(sys.argv) == 2 else ""
    if choice not in ("compact", "large"):
        raise SystemExit("Use compact or large")
    print("\t".join(selected(choice)))
