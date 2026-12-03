#!/usr/bin/env python3
"""Validate the structural requirements of a generated glTF 2.0 binary."""
import json
import struct
import sys
from pathlib import Path

REQUIRED_CLIPS = {
    "Idle_Breathing", "Listening", "Thinking", "Speaking",
    "Happy", "Sad", "Surprised", "Wave", "Nod", "Walk", "Sleep",
    "LookAround", "Confident", "Concerned", "Explain", "Laugh", "Attention",
}

def read_glb(path: Path):
    data = path.read_bytes()
    if len(data) < 20:
        raise ValueError("GLB is too small to contain a header and JSON chunk.")
    magic, version, declared_length = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2 or declared_length != len(data):
        raise ValueError("Invalid GLB header, version, or declared file length.")
    offset = 12
    document = None
    while offset + 8 <= len(data):
        chunk_length, chunk_type = struct.unpack_from("<I4s", data, offset)
        offset += 8
        chunk = data[offset:offset + chunk_length]
        if len(chunk) != chunk_length:
            raise ValueError("Truncated GLB chunk.")
        if chunk_type == b"JSON":
            document = json.loads(chunk.decode("utf-8").rstrip("\x00 \t\r\n"))
            break
        offset += chunk_length
    if document is None:
        raise ValueError("GLB JSON chunk is missing.")
    return document

def validate(path: Path):
    doc = read_glb(path)
    skins = doc.get("skins", [])
    animations = {item.get("name", "") for item in doc.get("animations", [])}
    nodes = {item.get("name", "") for item in doc.get("nodes", [])}
    primitives = [
        primitive
        for mesh in doc.get("meshes", [])
        for primitive in mesh.get("primitives", [])
    ]
    skinned = any(
        "JOINTS_0" in primitive.get("attributes", {}) and
        "WEIGHTS_0" in primitive.get("attributes", {})
        for primitive in primitives
    )
    morph_count = max(
        (len(primitive.get("targets", [])) for primitive in primitives),
        default=0,
    )

    errors = []
    if not skins:
        errors.append("no glTF skin/skeleton was exported")
    if not skinned:
        errors.append("no mesh primitive has JOINTS_0 and WEIGHTS_0")
    if morph_count < 8:
        errors.append(f"expected all 8 facial morph targets; found maximum {morph_count}")
    if not {"head", "eye.L", "eye.R"}.issubset(nodes):
        errors.append("head and independently rigged eye bones are required")
    missing = REQUIRED_CLIPS - animations
    if missing:
        errors.append("missing animation clips: " + ", ".join(sorted(missing)))
    if errors:
        raise ValueError("; ".join(errors))
    print(
        f"VALID {path}: {len(skins)} skin(s), {len(primitives)} primitive(s), "
        f"{morph_count} morph targets, {len(animations)} animation clips"
    )

if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise SystemExit("Usage: validate_glb.py <model.glb> [model.glb ...]")
    for filename in sys.argv[1:]:
        validate(Path(filename))
