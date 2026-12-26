#!/usr/bin/env python3
"""Generate deterministic, synthetic Studio 3D Pro renderer/reference fixtures.

Uses only the Python standard library. The output is test data, not application
runtime code. Run:
  python tools/fixtures/generate_reference_fixtures.py --output testdata/renderer-reference --verify
"""
from __future__ import annotations

import argparse
import hashlib
import json
import math
import struct
import tempfile
import zipfile
import zlib
from pathlib import Path


def png_chunk(kind: bytes, payload: bytes) -> bytes:
    return (struct.pack(">I", len(payload)) + kind + payload
            + struct.pack(">I", zlib.crc32(kind + payload) & 0xFFFFFFFF))


def make_png(width: int = 64, height: int = 32) -> bytes:
    rows = []
    for y in range(height):
        row = bytearray([0])
        for x in range(width):
            checker = ((x // 8) + (y // 8)) % 2
            row.extend((
                int(24 + 190 * x / max(1, width - 1)),
                int(32 + 160 * y / max(1, height - 1)),
                210 if checker else 80,
                255,
            ))
        rows.append(bytes(row))
    raw = b"".join(rows)
    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    return (b"\x89PNG\r\n\x1a\n" + png_chunk(b"IHDR", header)
            + png_chunk(b"IDAT", zlib.compress(raw, 9))
            + png_chunk(b"IEND", b""))


def make_glb(texture_png: bytes) -> bytes:
    longitude, latitude = 24, 12
    positions: list[tuple[float, float, float]] = []
    normals: list[tuple[float, float, float]] = []
    texcoords: list[tuple[float, float]] = []
    indices: list[int] = []

    for row in range(latitude + 1):
        theta = math.pi * row / latitude
        for col in range(longitude + 1):
            phi = 2.0 * math.pi * col / longitude
            x = math.sin(theta) * math.cos(phi)
            y = math.cos(theta)
            z = math.sin(theta) * math.sin(phi)
            positions.append((x, y, z))
            normals.append((x, y, z))
            texcoords.append((col / longitude, 1.0 - row / latitude))

    for row in range(latitude):
        for col in range(longitude):
            a = row * (longitude + 1) + col
            b = a + longitude + 1
            if row != 0:
                indices.extend((a, b, a + 1))
            if row != latitude - 1:
                indices.extend((a + 1, b, b + 1))

    binary = bytearray()
    views = []

    def append_view(payload: bytes, target: int | None = None) -> int:
        while len(binary) % 4:
            binary.append(0)
        offset = len(binary)
        binary.extend(payload)
        view = {"buffer": 0, "byteOffset": offset, "byteLength": len(payload)}
        if target is not None:
            view["target"] = target
        views.append(view)
        return len(views) - 1

    pos_view = append_view(b"".join(struct.pack("<3f", *v) for v in positions), 34962)
    nrm_view = append_view(b"".join(struct.pack("<3f", *v) for v in normals), 34962)
    uv_view = append_view(b"".join(struct.pack("<2f", *v) for v in texcoords), 34962)
    idx_view = append_view(struct.pack("<" + "H" * len(indices), *indices), 34963)
    image_view = append_view(texture_png)

    accessors = [
        {"bufferView": pos_view, "componentType": 5126, "count": len(positions),
         "type": "VEC3", "min": [-1.0, -1.0, -1.0], "max": [1.0, 1.0, 1.0]},
        {"bufferView": nrm_view, "componentType": 5126, "count": len(normals), "type": "VEC3"},
        {"bufferView": uv_view, "componentType": 5126, "count": len(texcoords), "type": "VEC2"},
        {"bufferView": idx_view, "componentType": 5123, "count": len(indices), "type": "SCALAR",
         "min": [min(indices)], "max": [max(indices)]},
    ]

    material_specs = [
        ("Dielectric White", [0.78, 0.78, 0.78, 1.0], 0.0, 0.78, False),
        ("Polished Gold", [1.0, 0.61, 0.24, 1.0], 1.0, 0.09, False),
        ("Textured Blue Alloy", [0.82, 0.88, 1.0, 1.0], 0.72, 0.28, True),
        ("Brushed Steel", [0.72, 0.78, 0.84, 1.0], 1.0, 0.42, False),
        ("Dark Rough Metal", [0.11, 0.13, 0.16, 1.0], 0.82, 0.72, False),
    ]
    materials = []
    meshes = []
    nodes = []
    for index, (name, base_color, metallic, roughness, use_texture) in enumerate(material_specs):
        pbr = {
            "baseColorFactor": base_color,
            "metallicFactor": metallic,
            "roughnessFactor": roughness,
        }
        if use_texture:
            pbr["baseColorTexture"] = {"index": 0}
        materials.append({"name": name, "pbrMetallicRoughness": pbr})
        meshes.append({
            "name": f"{name} Mesh",
            "primitives": [{
                "attributes": {"POSITION": 0, "NORMAL": 1, "TEXCOORD_0": 2},
                "indices": 3,
                "material": index,
            }]
        })
        nodes.append({
            "mesh": index,
            "name": f"{name} Sphere",
            "translation": [(index - 2) * 2.35, 0.0, 0.0],
            "scale": [0.78, 0.78, 0.78],
        })

    gltf = {
        "asset": {"version": "2.0", "generator": "Studio 3D Pro synthetic PBR calibration fixture"},
        "scene": 0,
        "scenes": [{"nodes": list(range(len(nodes)))}],
        "nodes": nodes,
        "meshes": meshes,
        "materials": materials,
        "textures": [{"sampler": 0, "source": 0}],
        "samplers": [{"magFilter": 9729, "minFilter": 9987,
                      "wrapS": 10497, "wrapT": 10497}],
        "images": [{"bufferView": image_view, "mimeType": "image/png",
                    "name": "Reference Checker"}],
        "bufferViews": views,
        "accessors": accessors,
        "buffers": [{"byteLength": len(binary)}],
        "extras": {"purpose": "Five-material PBR calibration strip; compare roughness and metallic response under controlled lighting."}
    }
    json_bytes = json.dumps(gltf, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    json_bytes += b" " * ((4 - len(json_bytes) % 4) % 4)
    bin_bytes = bytes(binary) + b"\x00" * ((4 - len(binary) % 4) % 4)
    total_length = 12 + 8 + len(json_bytes) + 8 + len(bin_bytes)
    return (struct.pack("<4sII", b"glTF", 2, total_length)
            + struct.pack("<I4s", len(json_bytes), b"JSON") + json_bytes
            + struct.pack("<I4s", len(bin_bytes), b"BIN\x00") + bin_bytes)


def make_obj() -> tuple[bytes, bytes]:
    mtl = b"""newmtl ReferenceMetal
Ka 0.05 0.05 0.05
Kd 0.82 0.88 1.00
Ks 0.90 0.90 0.90
Ns 180
illum 2
map_Kd studio_checker.png
"""
    obj = b"""# Synthetic UV-mapped reference quad; original project test data.
mtllib reference.obj.mtl
o ReferencePanel
v -1.0 -1.0 0.0
v  1.0 -1.0 0.0
v  1.0  1.0 0.0
v -1.0  1.0 0.0
vt 0.0 0.0
vt 1.0 0.0
vt 1.0 1.0
vt 0.0 1.0
vn 0.0 0.0 1.0
usemtl ReferenceMetal
f 1/1/1 2/2/1 3/3/1 4/4/1
"""
    return obj, mtl


def make_stl() -> tuple[bytes, bytes]:
    vertices = ((0.0, 0.0, 0.0), (1.0, 0.0, 0.0), (0.0, 1.0, 0.0))
    normal = (0.0, 0.0, 1.0)
    ascii_data = (
        "solid studio_reference\n"
        " facet normal 0 0 1\n"
        "  outer loop\n"
        "   vertex 0 0 0\n"
        "   vertex 1 0 0\n"
        "   vertex 0 1 0\n"
        "  endloop\n"
        " endfacet\n"
        "endsolid studio_reference\n"
    ).encode("ascii")
    header = b"Studio 3D Pro deterministic binary STL fixture".ljust(80, b"\x00")
    binary_data = header + struct.pack("<I", 1)
    binary_data += struct.pack("<12fH", *(normal + vertices[0] + vertices[1] + vertices[2]), 0)
    return ascii_data, binary_data


def make_fbx_ascii() -> bytes:
    return b"""; FBX 7.4.0 project file - synthetic triangle reference fixture
FBXHeaderExtension:  {
    FBXHeaderVersion: 1003
    FBXVersion: 7400
    Creator: "Studio 3D Pro fixture generator"
}
GlobalSettings:  {
    Version: 1000
    Properties70:  {
        P: "UpAxis", "int", "Integer", "",1
        P: "UpAxisSign", "int", "Integer", "",1
        P: "FrontAxis", "int", "Integer", "",2
        P: "FrontAxisSign", "int", "Integer", "",1
        P: "CoordAxis", "int", "Integer", "",0
        P: "CoordAxisSign", "int", "Integer", "",1
        P: "UnitScaleFactor", "double", "Number", "",1
    }
}
Definitions:  {
    Version: 100
    Count: 2
    ObjectType: "Geometry" { Count: 1 }
    ObjectType: "Model" { Count: 1 }
}
Objects:  {
    Geometry: 1001, "Geometry::ReferenceTriangle", "Mesh" {
        GeometryVersion: 124
        Vertices: *9 {
            a: 0,0,0,1,0,0,0,1,0
        }
        PolygonVertexIndex: *3 {
            a: 0,1,-3
        }
    }
    Model: 1002, "Model::ReferenceTriangle", "Mesh" {
        Version: 232
        Shading: T
        Culling: "CullingOff"
    }
}
Connections:  {
    C: "OO",1001,1002
    C: "OO",1002,0
}
"""


def rgbe(red: float, green: float, blue: float) -> tuple[int, int, int, int]:
    maximum = max(red, green, blue)
    if maximum < 1.0e-32:
        return (0, 0, 0, 0)
    mantissa, exponent = math.frexp(maximum)
    scale = mantissa * 256.0 / maximum
    return (min(255, int(red * scale)), min(255, int(green * scale)),
            min(255, int(blue * scale)), max(0, min(255, exponent + 128)))


def make_hdr(width: int = 256, height: int = 128) -> bytes:
    """Build a repeatable studio HDRI with distinct softboxes for PBR reflections."""
    if not (8 <= width <= 32767 and 1 <= height <= 32767):
        raise ValueError("Radiance RLE dimensions must be width 8..32767 and height 1..32767")

    header = (
        f"#?RADIANCE\\nFORMAT=32-bit_rle_rgbe\\n\\n-Y {height} +X {width}\\n"
    ).encode("ascii")
    output = bytearray(header)

    for y in range(height):
        v = y / max(1, height - 1)
        pixels = []
        for x in range(width):
            u = x / max(1, width - 1)

            # Neutral studio cyclorama: restrained background energy with a soft
            # vertical gradient. The panels below supply high-frequency highlights.
            base = 0.105 + 0.11 * (1.0 - abs(v - 0.48) / 0.58)
            if v > 0.70:
                base *= 0.72
            red = base * (0.97 + 0.10 * (1.0 - u))
            green = base
            blue = base * (1.04 - 0.10 * (1.0 - u))

            # Large overhead softbox.
            if 10 <= y < 26 and int(width * 0.16) <= x < int(width * 0.76):
                red, green, blue = 8.5, 8.2, 7.7

            # Cool vertical fill panel on the right.
            if int(height * 0.27) <= y < int(height * 0.82) and int(width * 0.84) <= x < int(width * 0.94):
                red, green, blue = 4.8, 6.2, 8.5

            # Broad neutral key panel on the left.
            if int(height * 0.24) <= y < int(height * 0.80) and int(width * 0.055) <= x < int(width * 0.14):
                red, green, blue = 7.8, 7.4, 6.8

            # Warm secondary softbox for useful chromatic reflection references.
            if int(height * 0.34) <= y < int(height * 0.58) and int(width * 0.22) <= x < int(width * 0.34):
                red, green, blue = 8.0, 4.8, 2.8

            # Narrow reflector-card highlight.
            if int(height * 0.38) <= y < int(height * 0.62) and int(width * 0.56) <= x < int(width * 0.59):
                red, green, blue = 3.6, 3.8, 4.2

            pixels.append(rgbe(red, green, blue))

        # Each Radiance RLE literal packet is limited to at most 128 samples.
        output.extend((2, 2, (width >> 8) & 255, width & 255))
        for channel in range(4):
            values = [pixel[channel] for pixel in pixels]
            for offset in range(0, width, 128):
                packet = values[offset:offset + 128]
                output.append(len(packet))
                output.extend(packet)

    return bytes(output)


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def write_fixtures(output: Path) -> dict:
    output.mkdir(parents=True, exist_ok=True)
    texture = make_png()
    glb = make_glb(texture)
    obj, mtl = make_obj()
    stl_ascii, stl_binary = make_stl()
    hdr = make_hdr()

    files = {
        "studio_checker.png": texture,
        "reference_sphere.glb": glb,
        "reference.obj": obj,
        "reference.obj.mtl": mtl,
        "reference_ascii.stl": stl_ascii,
        "reference_binary.stl": stl_binary,
        "reference_ascii.fbx": make_fbx_ascii(),
        "studio_environment.hdr": hdr,
    }
    for name, data in files.items():
        (output / name).write_bytes(data)

    asset_rows = [
        {"id": "model-reference-sphere", "kind": "model", "path": "assets/reference_sphere.glb",
         "sha256": sha256(glb), "sizeBytes": len(glb)},
        {"id": "texture-checker", "kind": "texture", "path": "assets/studio_checker.png",
         "sha256": sha256(texture), "sizeBytes": len(texture)},
        {"id": "environment-studio", "kind": "environment", "path": "assets/studio_environment.hdr",
         "sha256": sha256(hdr), "sizeBytes": len(hdr)},
    ]
    manifest = {
        "format": "Studio3DProject",
        "schemaVersion": 1,
        "projectId": "synthetic-render-reference",
        "assets": asset_rows,
        "license": "CC0-1.0; original synthetic test data generated by this project"
    }
    scene = {
        "schemaVersion": 1,
        "entities": [{
            "id": "reference-material-strip", "name": "Five-Material PBR Calibration Strip",
            "modelAssetId": "model-reference-sphere",
            "transform": {"position": [0, 0, 0], "rotation": [0, 0, 0], "scale": [1, 1, 1]},
            "materialOverrides": {"metallic": 0.72, "roughness": 0.28}
        }],
        "lighting": {"preset": "studio", "environmentAssetId": "environment-studio",
                     "environmentIntensity": 1.0, "environmentRotation": 0.0},
        "colorGrade": {"preset": "natural", "exposure": 1.0, "contrast": 1.0, "saturation": 1.0, "brightness": 1.0, "hueRotate": 0.0, "sepia": 0.0, "temperature": 0.0, "tint": 0.0},
        "camera": {"position": [7.2, 3.8, 13.0], "target": [0, 0, 0], "fovDegrees": 42}
    }
    (output / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    (output / "scene.json").write_text(json.dumps(scene, indent=2) + "\n", encoding="utf-8")

    bundle_path = output / "reference_project.s3d"
    with zipfile.ZipFile(bundle_path, "w", compression=zipfile.ZIP_DEFLATED) as bundle:
        bundle.writestr("manifest.json", json.dumps(manifest, separators=(",", ":")))
        bundle.writestr("scene.json", json.dumps(scene, separators=(",", ":")))
        bundle.writestr("assets/reference_sphere.glb", glb)
        bundle.writestr("assets/studio_checker.png", texture)
        bundle.writestr("assets/studio_environment.hdr", hdr)

    sums = []
    for path in sorted(p for p in output.iterdir() if p.is_file() and p.name != "SHA256SUMS"):
        sums.append(f"{sha256(path.read_bytes())}  {path.name}")
    (output / "SHA256SUMS").write_text("\n".join(sums) + "\n", encoding="ascii")

    return {"files": len(files) + 3, "asset_rows": len(asset_rows), "output": str(output)}


def verify_fixtures(output: Path, require_binary_fbx: bool = False) -> None:
    required = {
        "studio_checker.png", "reference_sphere.glb", "reference.obj",
        "reference.obj.mtl", "reference_ascii.stl", "reference_binary.stl",
        "reference_ascii.fbx", "studio_environment.hdr", "manifest.json",
        "scene.json", "reference_project.s3d", "SHA256SUMS"
    }
    if require_binary_fbx:
        required.add("reference_binary.fbx")
    missing = sorted(name for name in required if not (output / name).is_file())
    if missing:
        raise AssertionError(f"Missing fixtures: {missing}")

    png = (output / "studio_checker.png").read_bytes()
    if not png.startswith(b"\x89PNG\r\n\x1a\n"):
        raise AssertionError("PNG signature invalid")

    glb = (output / "reference_sphere.glb").read_bytes()
    if len(glb) < 20:
        raise AssertionError("GLB is unexpectedly small")
    magic, version, total = struct.unpack_from("<4sII", glb, 0)
    if magic != b"glTF" or version != 2 or total != len(glb):
        raise AssertionError("GLB header/length invalid")
    json_length, json_type = struct.unpack_from("<I4s", glb, 12)
    if json_type != b"JSON":
        raise AssertionError("GLB JSON chunk missing")
    gltf = json.loads(glb[20:20 + json_length].decode("utf-8"))
    if len(gltf.get("accessors", [])) < 4 or len(gltf.get("materials", [])) != 5:
        raise AssertionError("GLB geometry or five PBR calibration materials are missing")
    if len(gltf.get("meshes", [])) != 5 or len(gltf.get("nodes", [])) != 5:
        raise AssertionError("GLB material calibration strip must contain five sphere meshes/nodes")
    scene_nodes = gltf["scenes"][gltf["scene"]]["nodes"]
    if len(scene_nodes) != 5:
        raise AssertionError("GLB default scene must reference all five calibration spheres")
    material_values = [
        (0.0, 0.78),
        (1.0, 0.09),
        (0.72, 0.28),
        (1.0, 0.42),
        (0.82, 0.72),
    ]
    for index, (metallic, roughness) in enumerate(material_values):
        pbr = gltf["materials"][index]["pbrMetallicRoughness"]
        if abs(pbr["metallicFactor"] - metallic) > 1e-6:
            raise AssertionError(f"GLB material {index} metallic factor mismatch")
        if abs(pbr["roughnessFactor"] - roughness) > 1e-6:
            raise AssertionError(f"GLB material {index} roughness factor mismatch")

    binary_stl = (output / "reference_binary.stl").read_bytes()
    if len(binary_stl) < 84:
        raise AssertionError("Binary STL is truncated")
    triangle_count = struct.unpack_from("<I", binary_stl, 80)[0]
    if len(binary_stl) != 84 + triangle_count * 50 or triangle_count != 1:
        raise AssertionError("Binary STL triangle count/length invalid")
    if not (output / "reference_ascii.stl").read_text(encoding="ascii").startswith("solid "):
        raise AssertionError("ASCII STL header invalid")

    fbx = (output / "reference_ascii.fbx").read_text(encoding="ascii")
    if "FBXVersion: 7400" not in fbx or "Geometry::ReferenceTriangle" not in fbx:
        raise AssertionError("ASCII FBX fixture missing version/geometry")

    if require_binary_fbx:
        binary_fbx = (output / "reference_binary.fbx").read_bytes()
        binary_signature = b"Kaydara FBX Binary  \x00\x1a\x00"
        if not binary_fbx.startswith(binary_signature):
            raise AssertionError("Binary FBX signature invalid")
        if len(binary_fbx) < 27:
            raise AssertionError("Binary FBX file is truncated")
        binary_version = struct.unpack_from("<I", binary_fbx, 23)[0]
        if binary_version != 7400:
            raise AssertionError(f"Expected binary FBX 7400, received {binary_version}")

    hdr = (output / "studio_environment.hdr").read_bytes()
    if not hdr.startswith(b"#?RADIANCE"):
        raise AssertionError("Radiance HDR signature invalid")
    try:
        separator = hdr.find(b"\\n\\n")
        if separator < 0:
            raise ValueError("missing header terminator")
        resolution_start = separator + 2
        resolution_end = hdr.find(b"\\n", resolution_start)
        if resolution_end < 0:
            raise ValueError("missing resolution-line terminator")
        resolution_line = hdr[resolution_start:resolution_end].decode("ascii")
        fields = resolution_line.split()
        if len(fields) != 4 or fields[0] != "-Y" or fields[2] != "+X":
            raise ValueError("unexpected Radiance resolution line")
        height, width = int(fields[1]), int(fields[3])
    except (ValueError, UnicodeDecodeError, IndexError) as error:
        raise AssertionError(f"Radiance HDR resolution header invalid: {error}") from error

    if (width, height) != (256, 128):
        raise AssertionError(f"Expected 256x128 studio HDRI, got {width}x{height}")

    # Validate every scanline marker and all four channel packet lengths.
    cursor = resolution_end + 1
    for row in range(height):
        if cursor + 4 > len(hdr):
            raise AssertionError(f"Radiance HDR scanline {row} header is truncated")
        marker = hdr[cursor:cursor + 4]
        cursor += 4
        expected_marker = bytes((2, 2, (width >> 8) & 255, width & 255))
        if marker != expected_marker:
            raise AssertionError(f"Radiance HDR scanline {row} has an invalid RLE marker")

        for channel in range(4):
            decoded_samples = 0
            while decoded_samples < width:
                if cursor >= len(hdr):
                    raise AssertionError(f"Radiance HDR row {row}, channel {channel} is truncated")
                packet_length = hdr[cursor]
                cursor += 1
                if packet_length == 0:
                    raise AssertionError("Radiance HDR RLE packet length cannot be zero")
                if packet_length > 128:
                    run_length = packet_length - 128
                    if cursor >= len(hdr):
                        raise AssertionError("Radiance HDR run packet is missing its value")
                    cursor += 1
                    decoded_samples += run_length
                else:
                    cursor += packet_length
                    decoded_samples += packet_length
                if cursor > len(hdr) or decoded_samples > width:
                    raise AssertionError("Radiance HDR RLE packet overruns its scanline")

    if cursor != len(hdr):
        raise AssertionError("Radiance HDR contains trailing or unparsed payload bytes")

    with zipfile.ZipFile(output / "reference_project.s3d") as bundle:
        if bundle.testzip() is not None:
            raise AssertionError("Project bundle ZIP integrity check failed")
        names = set(bundle.namelist())
        expected = {"manifest.json", "scene.json", "assets/reference_sphere.glb",
                    "assets/studio_checker.png", "assets/studio_environment.hdr"}
        if not expected.issubset(names):
            raise AssertionError("Project bundle is missing expected content")
        inner_manifest = json.loads(bundle.read("manifest.json").decode("utf-8"))
        for asset in inner_manifest["assets"]:
            payload = bundle.read(asset["path"])
            if len(payload) != asset["sizeBytes"] or sha256(payload) != asset["sha256"]:
                raise AssertionError(f"Embedded asset integrity mismatch: {asset['path']}")

    for line in (output / "SHA256SUMS").read_text(encoding="ascii").splitlines():
        digest, name = line.split("  ", 1)
        if sha256((output / name).read_bytes()) != digest:
            raise AssertionError(f"SHA-256 mismatch: {name}")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=Path("testdata/renderer-reference"))
    parser.add_argument("--verify", action="store_true", help="Generate and validate all fixtures")
    parser.add_argument("--require-binary-fbx", action="store_true", help="Require Blender-generated binary FBX 7.4 fixture")
    args = parser.parse_args()

    if args.verify:
        write_fixtures(args.output)
        verify_fixtures(args.output, require_binary_fbx=args.require_binary_fbx)
        print(f"PASS: generated and verified renderer fixtures in {args.output}")
        formats = "GLB, OBJ/MTL, ASCII STL, binary STL, ASCII FBX, Radiance HDR, PNG, S3D ZIP"
        if args.require_binary_fbx:
            formats += ", binary FBX 7.4"
        print(f"Formats: {formats}")
        print("Integrity: embedded asset SHA-256 and external SHA256SUMS verified")
    else:
        summary = write_fixtures(args.output)
        print(json.dumps(summary, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
