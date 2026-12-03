# OBJ Animation API

FootLib's OBJ animation API uses named anchors to define a deterministic hierarchy of animated model parts. Animation tracks target anchors by name; each anchor can own multiple MTL material animation indices. Child anchors inherit the complete parent transform and can also have independent local tracks.

## Requirements

- The block must have a BlockEntity extending `FootAnimatedBlockEntity`.
- The block model must use NeoForge's OBJ loader.
- The block's ordinary baked-model render must be suppressed while its BlockEntity renderer draws the animated model. A common setup is `RenderShape.INVISIBLE`.
- Register a subclass of `FootAnimatedBlockEntityRenderer` for the BlockEntity type.
- Assign non-negative `animPartIndex` values to animated MTL materials.

## Resource location

Create one JSON file per block at:

```
src/main/resources/assets/<modid>/animation/<blockid>.json
```

For example, `examplemod:exampleblock` uses `assets/examplemod/animation/exampleblock.json`.

## Playing an animation

Call the API on the logical server:

```java
AnimationAPI.play(blockEntity, "gate_close");
```

The animation name is an exact, case-sensitive key under `animations`. The call returns false if the BlockEntity is not a `FootAnimatedBlockEntity`, the name is blank, or the entity is not attached to a server level.

The server synchronizes only the animation name and start game-time. Definitions, anchors, tracks, and end-state behavior are client resource data.

## Resource format

The root has exactly two properties: `anchors` and `animations`. Unknown properties are rejected so misspellings cannot silently produce a partially loaded animation.

```json
{
  "anchors": {
    "gate_frame": {
      "parent": null,
      "pivot": [0.5, 0.5, 0.5],
      "parts": []
    },
    "main_arm": {
      "parent": "gate_frame",
      "pivot": [0.53125, 0.8125, 0.5],
      "parts": [0, 1, 2]
    },
    "warning_lights": {
      "parent": "main_arm",
      "pivot": [0.41375, 5.095, 0.82],
      "parts": [3, 4]
    }
  },
  "animations": {
    "gate_close": {
      "duration": 3.0,
      "end_state": "hold",
      "tracks": {
        "main_arm": [
          {
            "time": 0.0,
            "rotation": [0, 0, 0],
            "translation": [0, 0, 0],
            "easing": "linear",
            "interpolation": "linear"
          },
          {
            "time": 3.0,
            "rotation": [0, 0, 90],
            "translation": [0, 0, 0],
            "easing": "linear",
            "interpolation": "catmull_rom"
          }
        ],
        "warning_lights": [
          {
            "time": 0.0,
            "rotation": [0, 0, 0],
            "translation": [0, 0, 0],
            "easing": "linear",
            "interpolation": "linear"
          },
          {
            "time": 3.0,
            "rotation": [0, 0, -15],
            "translation": [0, 0, 0],
            "easing": "linear",
            "interpolation": "linear"
          }
        ]
      }
    }
  }
}
```

### Anchors

Every anchor has exactly these properties:

- `parent`: another anchor name, or JSON `null` for a root.
- `pivot`: three model-space coordinates used as the local rotation pivot.
- `parts`: zero or more non-negative MTL material animation indices owned by this anchor.

An anchor may own multiple material indices. Each index must belong to exactly one anchor in the resource. Empty `parts` arrays are useful for transform-only parent anchors.

Parent references must exist. Cycles and duplicate material ownership are rejected. Declaration order does not determine evaluation order: the hierarchy is evaluated parent-first.

### Animation tracks

Every animation has:

- `duration`: explicit duration in seconds; must be greater than zero.
- `end_state`: exactly `hold`, `reset`, or `loop_reverse`.
- `tracks`: an object mapping anchor names to keyframe arrays.

A track can only target a declared anchor. Every keyframe has exactly:

- `time`: seconds from animation start. The first keyframe must be at 0; later times must be strictly increasing and cannot exceed duration.
- `rotation`: Euler XYZ angles in degrees.
- `translation`: local translation in model units.
- `easing`: one of `linear`, `ease_in`, `ease_out`, `ease_in_out`, `ease_out_bounce`, or `ease_in_bounce`.
- `interpolation`: `linear` or `catmull_rom`.

All five keyframe properties are required. Keyframes define complete local rotation and translation values; omitted tracks use an identity local transform. An unanimated child still inherits its parent's world transform.

### Transform composition

For each anchor, FootLib builds its local matrix as:

`T(pivot + translation) * R(rotation) * T(-pivot)`

For a child anchor:

`world(child) = world(parent) * local(child)`

For a root anchor, its world matrix is its local matrix. Matrices are composed parent-first, so child motion remains local to the parent even when the parent rotates. This is rigid-transform composition; Euler angles and translations are never added together.

Every material index owned by an anchor receives that anchor's final world matrix. All parts assigned to one anchor therefore move together.

### End states

- `hold`: keep the evaluated final pose after duration.
- `reset`: return to the unanimated model after duration.
- `loop_reverse`: play forward to duration, then backward to zero, repeating.

### Interpolation

The interpolation setting on a keyframe controls the segment from that keyframe to the next. Linear rotation uses quaternion slerp. Catmull-Rom uses endpoint-repeated control points when a neighboring keyframe is absent; translation uses the standard uniform Catmull-Rom curve and rotation uses hemisphere-aligned quaternion components followed by normalization. Easing is applied to normalized segment progress before interpolation.

## MTL material indices

Indices are assigned in the `.mtl` file, not by OBJ object or group order. Every material defaults to `animPartIndex = -1`, which means it is not animated.

```mtl
newmtl gate_arm
Kd 1.000 1.000 1.000
animPartIndex 0

newmtl warning_light_left
Kd 1.000 1.000 1.000
animPartIndex 3

newmtl warning_light_right
Kd 1.000 1.000 1.000
animPartIndex 4
```

The `parts` arrays in anchors must match these MTL values exactly. A material index cannot be assigned to multiple anchors.

## Rendering

`AnimationAPI.getPose(blockEntity, partialTick)` returns composed world matrices keyed by MTL material index. `AnimationRenderHelper` applies those matrices to temporary copies of indexed baked quads. Cached baked quads are never modified, and animation state is not stored in renderer fields.
