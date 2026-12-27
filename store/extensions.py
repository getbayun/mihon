# SPDX-License-Identifier: MPL-2.0
"""Writes the list of extensions for Mihon (ADR-0079) from the package itself.

Usage: extensions.py <tag> <output of "apkanalyzer manifest print"> [<list of the latest release>]

The format: https://github.com/mihonapp/tachiyomix/tree/main/index
"""

import hashlib
import json
import re
import sys
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
WEBSITE = "https://getbayun.com"

# They are in BayunSource too, and never change (ADR-0078).
SOURCE, LANGUAGE, SOURCE_VERSION = "Bayun", "all", 1


def source_id():
    """The same number that Mihon works out for the source."""
    key = f"{SOURCE.lower()}/{LANGUAGE}/{SOURCE_VERSION}"
    return int.from_bytes(hashlib.md5(key.encode()).digest()[:8]) & (2**63 - 1)


def extension_list(tag, manifest, latest=None):
    root = ET.fromstring(manifest)
    version = root.get(ANDROID + "versionName")
    code = int(root.get(ANDROID + "versionCode"))
    meta = {m.get(ANDROID + "name"): m.get(ANDROID + "value") for m in root.iter("meta-data")}
    if tag != f"v{version}":
        sys.exit(f"The tag is {tag}, but the extension has the version {version}")
    if latest and code <= (old := latest["extensions"][0]["versionCode"]):
        sys.exit(f"The version code {code} has to be larger than {old} from the latest release")
    if meta["tachiyomix.contentWarning"] != "1":
        sys.exit("The content warning has changed, so change it here too")
    # The tool that prints the manifest writes 1,6 on a computer with such a language.
    if not re.fullmatch(r"\d+\.\d+", meta["tachiyomix.extensionLib"]):
        sys.exit("The version of the library should look like 1.6")
    files = f"https://github.com/getbayun/mihon/releases/download/{tag}"
    extension = {
        "name": meta["tachiyomix.name"],
        "packageName": root.get("package"),
        "resources": {
            "apkUrl": f"{files}/bayun-mihon-{version}.apk",
            "iconUrl": f"{files}/icon.png",
        },
        "extensionLib": meta["tachiyomix.extensionLib"],
        "versionCode": code,
        "versionName": version,
        "contentWarning": "CONTENT_WARNING_MIXED",
        "sources": [
            {"id": source_id(), "name": SOURCE, "language": LANGUAGE, "homeUrl": WEBSITE}
        ],
    }
    return {"extensions": [extension]}


if __name__ == "__main__":
    tag, *paths = sys.argv[1:]
    manifest, *latest = [open(path, encoding="utf-8").read() for path in paths]
    result = extension_list(tag, manifest, *map(json.loads, latest))
    json.dump(result, sys.stdout, indent=2)
    print()
