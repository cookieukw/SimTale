#!/usr/bin/env python3
"""Render only UI-referenced SVGs to temporary PNG resources for the mod build."""

from __future__ import annotations

import argparse
import posixpath
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src/main/resources"
UI_ROOT = RESOURCES / "Common/UI"
CUSTOM_ROOT = UI_ROOT / "Custom"
SVG_ROOT = ROOT / "src/main/ui-icons/svg"
ICON_RE = re.compile(r'(?:TexturePath|Background|Image|Icon)\s*:\s*"([^"]+\.png)"')
FORBIDDEN = {"script", "foreignObject", "image"}
SIZE = 128


def strip_comments(text: str) -> str:
    text = re.sub(r"/\*.*?\*/", "", text, flags=re.S)
    return re.sub(r"//.*", "", text)


def validate_svg(path: Path) -> None:
    root = ET.parse(path).getroot()
    if root.tag.rsplit("}", 1)[-1] != "svg" or not root.get("viewBox"):
        raise ValueError(f"SVG root/viewBox missing: {path}")
    for node in root.iter():
        if node.tag.rsplit("}", 1)[-1] in FORBIDDEN:
            raise ValueError(f"Unsupported element in {path}: {node.tag}")
        for key, value in node.attrib.items():
            if key.rsplit("}", 1)[-1].lower().startswith("on"):
                raise ValueError(f"Event attribute in {path}: {key}")
            if key.rsplit("}", 1)[-1] == "href" and not value.startswith("#"):
                raise ValueError(f"External reference in {path}: {value}")


def referenced_icons() -> dict[str, Path]:
    """Map each packaged custom-UI PNG path to its one canonical SVG source."""
    outputs: dict[str, Path] = {}
    for ui_file in sorted(CUSTOM_ROOT.rglob("*.ui")):
        resource_parent = ui_file.relative_to(RESOURCES).parent.as_posix()
        text = strip_comments(ui_file.read_text(encoding="utf-8"))
        for reference in ICON_RE.findall(text):
            target = posixpath.normpath(posixpath.join(resource_parent, reference))
            if not target.startswith("Common/UI/Custom/") or "/Icons/" not in target:
                continue

            icon_path = Path(target)
            if icon_path.suffix.lower() != ".png":
                continue
            parts = icon_path.parts
            theme = next((part for part in parts if part in {"color", "white"}), "white")
            source = SVG_ROOT / theme / f"{icon_path.stem}.svg"
            if not source.is_file():
                raise FileNotFoundError(
                    f"{ui_file.relative_to(ROOT)} references {reference}, "
                    f"but its SVG source is missing: {source.relative_to(ROOT)}"
                )
            outputs[target] = source
    return outputs


def render(source: Path, destination: Path) -> None:
    validate_svg(source)
    destination.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        [
            "inkscape", str(source), "--export-background-opacity=0",
            f"--export-width={SIZE}", f"--export-height={SIZE}",
            f"--export-filename={destination}",
        ],
        check=True,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.PIPE,
        text=True,
    )
    if not destination.is_file() or destination.stat().st_size < 32:
        raise RuntimeError(f"Inkscape produced an empty PNG: {destination}")
    header = destination.read_bytes()[:24]
    if header[:8] != b"\x89PNG\r\n\x1a\n":
        raise RuntimeError(f"Invalid PNG output: {destination}")
    width = int.from_bytes(header[16:20], "big")
    height = int.from_bytes(header[20:24], "big")
    if (width, height) != (SIZE, SIZE):
        raise RuntimeError(f"Expected {SIZE}x{SIZE}, got {width}x{height}: {destination}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    output_root = args.output.resolve()
    expected_prefix = (ROOT / "build/generated/ui-icons").resolve()
    if output_root != expected_prefix:
        raise ValueError(f"Refusing to write outside generated build directory: {output_root}")
    icons = referenced_icons()
    if not icons:
        raise RuntimeError("No custom UI icon PNG references were found.")
    if output_root.exists():
        shutil.rmtree(output_root)
    for relative, source in sorted(icons.items()):
        render(source, output_root / relative)
    print(f"Generated {len(icons)} referenced UI PNGs at {SIZE}x{SIZE}.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, ValueError, RuntimeError, subprocess.CalledProcessError) as error:
        print(error, file=sys.stderr)
        raise SystemExit(1)
