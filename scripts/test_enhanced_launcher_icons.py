#!/usr/bin/env python3
"""Check adaptive launcher resources and the compiled manifest's actual icon IDs."""
import argparse
import re
import subprocess
from pathlib import Path
from xml.etree import ElementTree as ET

root = Path("androidApp/src/main/res")
ns = "{http://schemas.android.com/apk/res/android}"
gradle = Path("androidApp/build.gradle.kts").read_text()
manifest = Path("androidApp/src/main/AndroidManifest.xml").read_text()
assert 'isSharedLab -> "enhanced_launcher_lab"' in gradle
assert 'isEnhancedStable -> "enhanced_launcher_stable"' in gradle
assert 'else -> "ic_launcher"' in gradle
assert 'android:icon="${enhancedLauncherIcon}"' in manifest
assert 'android:roundIcon="${enhancedLauncherRoundIcon}"' in manifest

manifest_root = ET.fromstring(manifest)
application = manifest_root.find("application")
assert application is not None
liquid_glass_alias = next(
    alias for alias in application.findall("activity-alias")
    if alias.get(ns + "name") == ".AppIconLiquidGlass"
)
assert liquid_glass_alias.get(ns + "icon") == "${enhancedLauncherIcon}"
assert liquid_glass_alias.get(ns + "roundIcon") == "${enhancedLauncherRoundIcon}"
for kind in ("stable", "lab"):
    for suffix in ("", "_round"):
        adaptive = ET.parse(root / "mipmap-anydpi-v26" / f"enhanced_launcher_{kind}{suffix}.xml").getroot()
        assert adaptive.tag == "adaptive-icon"
        assert adaptive.find("foreground").get(ns + "drawable") == f"@drawable/enhanced_{kind}{suffix}_foreground"
        assert adaptive.find("monochrome").get(ns + "drawable") == f"@drawable/enhanced_{kind}_mono"
        layers = ET.parse(root / "drawable" / f"enhanced_{kind}{suffix}_foreground.xml").getroot()
        assert [x.get(ns + "drawable") for x in layers] == [
            f"@mipmap/ic_launcher{suffix}_foreground", f"@drawable/enhanced_{kind}_overlay"
        ]
    overlay = ET.parse(root / "drawable" / f"enhanced_{kind}_overlay.xml").getroot()
    stars = [p for p in overlay.findall("path") if p.get(ns + "fillColor") == "#FF087DE0"]
    assert len(stars) == 2
    assert stars[0].get(ns + "pathData").startswith("M35,25")
    assert stars[1].get(ns + "pathData").startswith("M29,40")
    assert all(p.get(ns + "strokeColor") == "#FFFFFFFF" for p in stars)
    if kind == "lab":
        assert overlay.find("path").get(ns + "pathData") == "M36,108 L108,36 L108,108 Z"
    assert (overlay.find("group") is not None) == (kind == "lab")
    assert ET.parse(root / "drawable" / f"enhanced_{kind}_mono.xml").getroot().tag == "layer-list"

parser = argparse.ArgumentParser()
parser.add_argument("--apk")
parser.add_argument("--aapt")
parser.add_argument("--channel", default="")
parser.add_argument("--lab-property", default="")
args = parser.parse_args()
if args.apk:
    chosen = ("enhanced_launcher_lab" if args.lab_property == "simpmusicSharedLabExperimental"
              else "enhanced_launcher_stable" if args.channel == "Enhanced Stable" else "ic_launcher")
    resources = subprocess.check_output([args.aapt, "dump", "resources", args.apk], text=True)
    tree = subprocess.check_output([args.aapt, "dump", "xmltree", args.apk, "AndroidManifest.xml"], text=True)

    def resource_id(resource_name):
        resource = re.search(
            r"resource\s+(0x[0-9a-fA-F]+)\s+\S+:mipmap/" + re.escape(resource_name) + r"\b",
            resources,
        )
        assert resource, f"Missing {resource_name} in packaged resources"
        return resource.group(1).lower()

    def alias_block(alias_name):
        lines = tree.splitlines()
        for index, line in enumerate(lines):
            match = re.match(r"^(\s*)E: activity-alias\b", line)
            if not match:
                continue
            indent = len(match.group(1))
            end = next(
                (
                    position for position in range(index + 1, len(lines))
                    if re.match(r"^\s*E: ", lines[position])
                    and len(lines[position]) - len(lines[position].lstrip()) <= indent
                ),
                len(lines),
            )
            block = "\n".join(lines[index:end])
            if alias_name in block:
                return block
        raise AssertionError(f"Missing launcher alias {alias_name} in compiled manifest")

    def assert_icon_resource(xml_tree, attribute, expected_resource, context):
        value = re.search(
            r"A: android:" + attribute + r"\([^)]*\)=@(0x[0-9a-fA-F]+)",
            xml_tree,
        )
        assert value and value.group(1).lower() == resource_id(expected_resource), (
            f"Wrong {context} {attribute}: expected {expected_resource}"
        )

    for attribute, suffix in (("icon", ""), ("roundIcon", "_round")):
        assert_icon_resource(tree, attribute, chosen + suffix, "application manifest")
        assert_icon_resource(
            alias_block("AppIconLiquidGlass"),
            attribute,
            chosen + suffix,
            "Liquid Glass launcher alias",
        )
    print(f"PASS: compiled APK selects {chosen} for application and Liquid Glass alias.")

else:
    print("PASS: adaptive icons and build-channel selection.")
