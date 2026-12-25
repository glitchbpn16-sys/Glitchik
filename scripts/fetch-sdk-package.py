#!/usr/bin/env python3
"""Download an Android SDK package zip directly from Google's repository XMLs.

Usage: fetch-sdk-package.py <package-path> <dest-dir>
Example: fetch-sdk-package.py "platforms;android-37.0" /opt/sdk/platforms/android-37.0

Finds the linux archive URL for the package in the SDK repository XML files
(bypassing sdkmanager, whose 2024 build cannot install the 37.x packages),
downloads the zip with curl, and extracts it into dest-dir, unwrapping a
single top-level folder when present. Prints progress lines to stdout.
Exit codes: 0 ok, 2 package not found, 3 download failed, 4 extract failed.
"""
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

XML_URLS = [
    "https://dl.google.com/android/repository/repository2-3.xml",
    "https://dl.google.com/android/repository/repository2-channel3.xml",
    "https://dl.google.com/android/repository/repository2-channel2.xml",
    "https://dl.google.com/android/repository/repository2-channel1.xml",
]
BASE = "https://dl.google.com/android/repository/"


def local(tag):
    return tag.rsplit("}", 1)[-1]


def find_url(xml_path, pkg_path):
    """Return the linux archive url for pkg_path from a repository XML file."""
    try:
        context = ET.iterparse(str(xml_path), events=("end",))
        for _event, elem in context:
            if local(elem.tag) == "remotePackage" and elem.get("path") == pkg_path:
                result = None
                for arch in elem.iter():
                    if local(arch.tag) != "archive":
                        continue
                    host_os = None
                    url = None
                    for child in arch:
                        name = local(child.tag)
                        if name == "host-os":
                            host_os = (child.text or "").strip()
                        elif name in ("complete", "incomplete"):
                            for sub in child:
                                if local(sub.tag) == "url":
                                    url = (sub.text or "").strip()
                    if url and host_os in (None, "", "linux", "any"):
                        result = url
                        break
                elem.clear()
                return result
            elem.clear()
    except ET.ParseError as e:
        print(f"  XML parse error in {xml_path}: {e}", flush=True)
    return None


def extract(zpath, dest):
    with zipfile.ZipFile(zpath) as z:
        names = [n for n in z.namelist() if n.strip("/")]
        tops = {n.split("/")[0] for n in names}
        dest.mkdir(parents=True, exist_ok=True)
        if len(tops) == 1 and all("/" in n for n in names):
            top = next(iter(tops))
            for member in names:
                if member.startswith(top + "/") and not member.endswith("/"):
                    target = dest / member[len(top) + 1:]
                    target.parent.mkdir(parents=True, exist_ok=True)
                    with z.open(member) as src, open(target, "wb") as out:
                        out.write(src.read())
        else:
            z.extractall(dest)
    # zipfile drops unix permissions; restore +x on executables (ELF / scripts).
    for f in dest.rglob("*"):
        if not f.is_file():
            continue
        try:
            with open(f, "rb") as fh:
                magic = fh.read(4)
            if magic[:4] == b"\x7fELF" or magic[:2] == b"#!":
                f.chmod(0o755)
        except OSError:
            pass


def main():
    if len(sys.argv) < 3:
        print("usage: fetch-sdk-package.py <package-path> <dest-dir>")
        return 2
    pkg, dest = sys.argv[1], Path(sys.argv[2])
    dest.mkdir(parents=True, exist_ok=True)

    url = None
    for xu in XML_URLS:
        xp = Path("/tmp") / ("repo-" + xu.rsplit("/", 1)[-1])
        print(f"fetching {xu}", flush=True)
        r = subprocess.run(["curl", "-fsSL", "--retry", "3", "-o", str(xp), xu],
                           stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        if r.returncode != 0:
            print(f"  (unavailable, rc={r.returncode})", flush=True)
            continue
        url = find_url(xp, pkg)
        print(f"  -> {url}", flush=True)
        if url:
            break
    if not url:
        print(f"ERROR: package {pkg} not found in repository XMLs", flush=True)
        return 2

    full = BASE + url
    zpath = Path("/tmp") / url.rsplit("/", 1)[-1]
    print(f"downloading {full}", flush=True)
    r = subprocess.run(["curl", "-fSL", "--retry", "3", "-o", str(zpath), full])
    if r.returncode != 0:
        print(f"ERROR: download failed rc={r.returncode}", flush=True)
        return 3

    print(f"extracting to {dest}", flush=True)
    try:
        extract(zpath, dest)
    except (zipfile.BadZipFile, OSError) as e:
        print(f"ERROR: extraction failed: {e}", flush=True)
        return 4
    print(f"OK {pkg} -> {dest}", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
