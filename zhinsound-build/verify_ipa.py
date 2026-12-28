"""Verify a Zhinsound device archive before offering it for signing."""
import argparse
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import plistlib
import struct
import zipfile


def require(condition, reason):
    if not condition:
        raise ValueError(reason)


def verify(ipa, base_only=False):
    base = "Payload/Zhinsound.app/"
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
            require(info[key] == "Zhinsound", f"Wrong product for {key}")
        require(info["CFBundleShortVersionString"] == "1.0.1", "Signing version must be 1.0.1")
        require(int(info["CFBundleVersion"]) >= 21, "Outdated build number")
        require("audio" in info["UIBackgroundModes"], "Background audio missing")
        require("iPhoneOS" in info["CFBundleSupportedPlatforms"], "A device build is required")
        require(info["CFBundleIdentifier"] == "app.zhinsound.player", "Wrong bundle identifier")
        require(not any(base + f"s{n}.m4a" in files for n in range(6)), "Demo audio found")
        require(not any(name.startswith("Payload/ZhinGlass.app/") for name in files), "Unexpected demo app")
        resources = base + "compose-resources/composeResources/spotube.composeapp.generated.resources/"
        for resource in ("drawable/zhin_mark.png", "values-vi/strings.commonMain.cvr", "files/public_suffix_list.dat"):
            require(archive.getinfo(resources + resource).file_size > 0, f"Empty {resource}")
        for item, source in (("LICENSE.txt", "LICENSE"), ("NOTICE.txt", "iosApp/iosApp/NOTICE.txt")):
            require(archive.read(base + item) == (root / source).read_bytes(), f"Wrong {item}")
        if base_only:
            require(base + "ZhinsoundSnow.mp4" not in files, "Private video in public base")
        else:
            intro = archive.read(base + "ZhinsoundSnow.mp4")
            require(intro == (root / "iosApp/iosApp/ZhinsoundSnow.mp4").read_bytes(), "Different snow intro")
            print("Intro", len(intro), "bytes, SHA256", hashlib.sha256(intro).hexdigest())
        for filename, digest in (
            ("YouTubeMusic.smplug", "8f13d727a048be4fafb350026414a889e70cc7325ff5618fd8a5dbd25296faf3"),
            ("Spotify.smplug", "5d83f273d425b18288c9d0bad37f1c4b357182a8f8625a71f161942cb211082e"),
            ("SpicyLyrics.smplug", "b836c13a13cd1c0d5bd74d47b0c604886b1d4be77d7892f4acc7f71d6f491610"),
            ("YouTubeAudio.smplug", "7c87af44df9e1a1fd87cdc46008f9e7a7ea498e75582feb849cbb28ef1b6adc7"),
            ("Piped.smplug", "740731cb1896504d37d56f468871199ed2e165319288837cba7964fd40228daa"),
            ("BilibiliAudio.smplug", "405b904fc117f75e8ccac4d06999af098eab383b895aad945e600a76cffc02be"),
            ("JioSaavn.smplug", "0fd57de014747b41f68f770e45a74593d610755fd865a827c9798c1b75349858"),
            ("SoundCloudAudio.smplug", "119618bade64f3128942827f1a12da991565ae209f8f218279b40d9f04a68710"),
        ):
            package = archive.read(base + filename)
            require(hashlib.sha256(package).hexdigest() == digest, f"Unexpected package {filename}")
            with zipfile.ZipFile(io.BytesIO(package)) as plugin:
                require(plugin.testzip() is None, f"Damaged plugin {filename}")
                entry = json.loads(plugin.read("plugin.json"))
                ability = {"YouTubeMusic.smplug": "metadata", "Spotify.smplug": "metadata",
                           "SpicyLyrics.smplug": "lyrics"}.get(filename, "audio")
                require(ability in entry["abilities"], f"Missing {ability} capability")
                modules = json.loads(plugin.read("manifest.zipline.json"))["modules"]
                require(bool(modules), "No modules")
                for module in modules.values():
                    data = plugin.read(module["url"])
                    require(hashlib.sha256(data).hexdigest() == module["sha256"], "Module mismatch")
                print("Catalog", entry["name"], entry["version"], len(modules), "modules")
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
    parser.add_argument("--base-only", action="store_true", help="Check the public base before adding the private intro")
    args = parser.parse_args()
    verify(args.ipa, base_only=args.base_only)
