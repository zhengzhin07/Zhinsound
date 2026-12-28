"""Make the touch preview work on an ordinary static server."""
from pathlib import Path
from shutil import copyfile

root = Path(__file__).resolve().parents[1]
build = root / "build" / "web"
build.mkdir(exist_ok=True, parents=True)
for name in ["index.html", "ui.css", "app.js"]:
    copyfile(root / "web" / name, build / name)
for name in ["covers.png", *[f"s{i}.m4a" for i in range(6)]]:
    copyfile(root / "media" / name, build / name)
copyfile(root.parent / "iosApp/iosApp/Assets.xcassets/ZhinLogo.imageset/zhin-logo.png", build / "mark.png")
print(build)
