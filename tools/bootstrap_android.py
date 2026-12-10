"""Optional Windows build tools, downloaded to OpenCode's approved temp folder.

Run with Python 3. Does not modify existing Java or Android installations.
"""

from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import os
import shutil
import urllib.request
import zipfile

ROOT = Path(os.environ["LOCALAPPDATA"]) / "Temp" / "opencode" / "baglama-akort-toolchain"
SDK = ROOT / "sdk"
JOBS = [
    (
        "https://cdn.azul.com/zulu/bin/zulu17.70.201-ca-jdk17.0.21.1-win_x64.zip",
        "jdk.zip", ROOT, None,
    ),
    (
        "https://dl.google.com/android/repository/platform-36_r02.zip",
        "platform.zip", ROOT / "extract-platform", SDK / "platforms" / "android-36",
    ),
    (
        "https://dl.google.com/android/repository/build-tools_r36_windows.zip",
        "build-tools.zip", ROOT / "extract-build", SDK / "build-tools" / "36.0.0",
    ),
    (
        "https://dl.google.com/android/repository/platform-tools_r37.0.4-win.zip",
        "platform-tools.zip", SDK, None,
    ),
]


def install(job):
    url, name, destination, final = job
    print(f"Downloading {name}", flush=True)
    archive = ROOT / name
    urllib.request.urlretrieve(url, archive)
    destination.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(archive) as zipped:
        zipped.extractall(destination)
    if final:
        final.parent.mkdir(parents=True, exist_ok=True)
        if final.exists():
            raise FileExistsError(f"Will not overwrite existing SDK package: {final}")
        shutil.move(str(next(destination.iterdir())), str(final))
    print(f"Ready: {name}", flush=True)


if __name__ == "__main__":
    ROOT.mkdir(parents=True, exist_ok=True)
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(install, JOBS))
    print(f"Tools ready: {ROOT}", flush=True)
