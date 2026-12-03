#!/usr/bin/env python3
"""Structural validator for wardrobe GLB files (standard library only)."""
import json, struct, sys
from pathlib import Path

REQUIRED = {"root", "spine", "chest", "head", "upper_arm.L", "upper_arm.R", "thigh.L", "thigh.R"}

def read_glb(path):
    data = Path(path).read_bytes()
    if len(data) < 20 or data[:4] != b"glTF":
        raise ValueError(f"{path}: not a GLB 2.0 file")
    version, total = struct.unpack_from("<II", data, 4)
    if version != 2 or total != len(data):
        raise ValueError(f"{path}: invalid GLB header")
    offset = 12
    while offset + 8 <= len(data):
        length, kind = struct.unpack_from("<I4s", data, offset)
        offset += 8
        chunk = data[offset:offset+length]
        offset += length
        if kind == b"JSON":
            return json.loads(chunk.decode("utf-8").rstrip(" \t\r\n\0"))
    raise ValueError(f"{path}: missing JSON chunk")

def validate(path):
    doc = read_glb(path)
    nodes = doc.get("nodes", [])
    names = {node.get("name") for node in nodes}
    missing = REQUIRED - names
    if missing:
        raise ValueError(f"{path}: missing skeleton bones: {sorted(missing)}")
    skins = doc.get("skins", [])
    if not skins:
        raise ValueError(f"{path}: no skin/skeleton exported")
    skinned_nodes = [n for n in nodes if "skin" in n and "mesh" in n]
    if not skinned_nodes:
        raise ValueError(f"{path}: no skinned mesh nodes")
    for node in skinned_nodes:
        skin = skins[node["skin"]]
        joint_names = {nodes[i].get("name") for i in skin.get("joints", [])}
        if not REQUIRED.issubset(joint_names):
            raise ValueError(f"{path}: skinned mesh has incomplete joint list")
    for image in doc.get("images", []):
        if image.get("uri", "").startswith(("http:", "https:")):
            raise ValueError(f"{path}: external image URI is not allowed")
    print(f"VALID_WARDROBE: {path} ({len(skinned_nodes)} skinned meshes)")

if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise SystemExit("Usage: validate_wardrobe.py outfit.glb [outfit.glb ...]")
    for filename in sys.argv[1:]:
        validate(filename)
