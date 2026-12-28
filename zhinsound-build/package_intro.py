"""Add the owner's local launch movie to the unsigned app before signing."""
import argparse
from pathlib import Path
import shutil
import stat
import zipfile

from verify_ipa import verify, require


def package(source, destination):
    root = Path(__file__).resolve().parents[1]
    clip = root / "iosApp/iosApp/ZhinsoundSnow.mp4"
    if not clip.is_file():
        raise FileNotFoundError(f"Supply the private video at {clip}")
    with clip.open("rb") as stream:
        require(stream.read(12)[4:8] == b"ftyp", "Expected an MP4 container")
    verify(source, base_only=True)
    with zipfile.ZipFile(source) as archive:
        require("Payload/Zhinsound.app/_CodeSignature/CodeResources" not in archive.namelist(),
                "Use an unsigned IPA before signing")
    with source.open("rb") as original, destination.open("xb") as output:
        shutil.copyfileobj(original, output)
    with zipfile.ZipFile(destination, "a") as archive:
        name = "Payload/Zhinsound.app/ZhinsoundSnow.mp4"
        item = zipfile.ZipInfo.from_file(clip, arcname=name)
        item.external_attr = (stat.S_IFREG | 0o644) << 16
        archive.writestr(item, clip.read_bytes(), compress_type=zipfile.ZIP_STORED)
    verify(destination)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    package(args.source, args.destination)
