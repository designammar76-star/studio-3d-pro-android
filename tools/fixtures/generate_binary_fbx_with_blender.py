#!/usr/bin/env python3
"""Run inside Blender to create an original binary FBX 7.4 PBR reference sphere.

Invocation:
  blender --background --python tools/fixtures/generate_binary_fbx_with_blender.py -- --output testdata/renderer-reference/reference_binary.fbx
"""
from __future__ import annotations

import argparse
import struct
import sys
from pathlib import Path

import bpy


def parse_args() -> argparse.Namespace:
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    return parser.parse_args(argv)


def main() -> int:
    args = parse_args()
    args.output.parent.mkdir(parents=True, exist_ok=True)

    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)

    bpy.ops.mesh.primitive_uv_sphere_add(segments=32, ring_count=16, radius=1.0)
    sphere = bpy.context.object
    sphere.name = "Studio3D_BinaryFBX_ReferenceSphere"
    sphere.data.name = "Studio3D_BinaryFBX_ReferenceMesh"

    material = bpy.data.materials.new(name="Studio3D_Reference_PBR")
    material.diffuse_color = (0.82, 0.88, 1.0, 1.0)
    material.use_nodes = True
    bsdf = material.node_tree.nodes.get("Principled BSDF")
    if bsdf is None:
        raise RuntimeError("Blender Principled BSDF node is unavailable")
    bsdf.inputs["Base Color"].default_value = (0.82, 0.88, 1.0, 1.0)
    bsdf.inputs["Metallic"].default_value = 0.72
    bsdf.inputs["Roughness"].default_value = 0.28
    sphere.data.materials.clear()
    sphere.data.materials.append(material)

    bpy.ops.object.select_all(action="DESELECT")
    sphere.select_set(True)
    bpy.context.view_layer.objects.active = sphere

    bpy.ops.export_scene.fbx(
        filepath=str(args.output.resolve()),
        use_selection=True,
        object_types={"MESH"},
        global_scale=1.0,
        apply_unit_scale=True,
        apply_scale_options="FBX_SCALE_UNITS",
        bake_space_transform=False,
        axis_forward="-Z",
        axis_up="Y",
        use_mesh_modifiers=True,
        mesh_smooth_type="FACE",
        use_mesh_edges=False,
        use_tspace=False,
        path_mode="AUTO",
        embed_textures=False,
        add_leaf_bones=False,
        bake_anim=False,
    )

    payload = args.output.read_bytes()
    signature = b"Kaydara FBX Binary  " + bytes((0, 0x1A, 0))
    if not payload.startswith(signature):
        raise RuntimeError("Blender exporter did not produce a binary FBX file")
    version = struct.unpack_from("<I", payload, 23)[0]
    if version != 7400:
        raise RuntimeError(f"Expected FBX 7400, got {version}")

    print(f"PASS: generated {args.output} ({len(payload)} bytes), FBX {version}")
    print(f"Blender version: {bpy.app.version_string}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
