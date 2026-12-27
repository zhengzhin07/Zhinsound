"""Verify a Zhinmusic device archive before offering it for signing."""
import argparse
from pathlib import Path, PurePosixPath
import plistlib
import struct
import zipfile


def require(condition, reason):
    if not condition:
        raise ValueError(reason)


def verify(ipa):
    base = "Payload/Zhinmusic.app/"
    root = Path(__file__).resolve().parents[1]
    with zipfile.ZipFile(ipa) as archive:
        broken = archive.testzip()
        require(broken is None, f"Invalid CRC in {broken}")
        files = set(archive.namelist())
        require(len(files) == len(archive.infolist()), "Duplicate ZIP entries")
        for name in files:
            path = PurePosixPath(name)
            require(not path.is_absolute() and ".." not in path.parts, f"Invalid archive path {name}")
        info = plistlib.loads(archive.read(base + "Info.plist"))
        for key in ("CFBundleDisplayName", "CFBundleExecutable"):
            require(info[key] == "Zhinmusic", f"Wrong product for {key}")
        require("audio" in info["UIBackgroundModes"], "Background audio missing")
        require("iPhoneOS" in info["CFBundleSupportedPlatforms"], "A device build is required")
        require(bool(info["CFBundleIdentifier"]), "Missing bundle identifier")
        resources = base + "compose-resources/composeResources/spotube.composeapp.generated.resources/"
        for resource in ("drawable/zhin_mark.png", "values-vi/strings.commonMain.cvr"):
            require(archive.getinfo(resources + resource).file_size > 0, f"Empty {resource}")
        for item, source in (("LICENSE.txt", "LICENSE"), ("NOTICE.txt", "iosApp/iosApp/NOTICE.txt")):
            require(archive.read(base + item) == (root / source).read_bytes(), f"Wrong {item}")
        binary = base + info["CFBundleExecutable"]
        with archive.open(binary) as stream:
            magic, cpu, subtype, kind = struct.unpack("<IIII", stream.read(16))
        require((magic, cpu, kind) == (0xFEEDFACF, 0x0100000C, 2), "Expected arm64 iOS executable")
        require(archive.getinfo(binary).external_attr >> 16 & 0o111, "Missing executable permission")
        framework = base + "Frameworks/MobileVLCKit.framework/MobileVLCKit"
        require(archive.getinfo(framework).file_size > 0, "Missing playback framework")
        print("Product", info["CFBundleDisplayName"], info["CFBundleShortVersionString"],
              "build", info["CFBundleVersion"], info["CFBundleIdentifier"])
        print("Archive verified for arm64, iOS", info["MinimumOSVersion"], "or newer.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("ipa", type=Path)
    verify(parser.parse_args().ipa)
