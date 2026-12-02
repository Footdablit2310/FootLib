# OBJ Animation API

FootLib's animation API animates OBJ materials assigned numeric indices in their MTL file for BlockEntity-backed blocks. Animation definitions are client resources; the server stores only the requested animation name and its start game-time.

## Requirements

- The block must have a BlockEntity extending `FootAnimatedBlockEntity`.
- The block model must use NeoForge's OBJ loader.
- The block's ordinary baked-model render must be suppressed while its BlockEntity renderer draws the animated model. A common setup is `RenderShape.INVISIBLE`.
- Register a subclass of `FootAnimatedBlockEntityRenderer` for the BlockEntity type.

## Resource location

Create one JSON file per block at:

```
src/main/resources/assets/<modid>/animation/<blockid>.json
```

For example, the animation file for `examplemod:exampleblock` is:

```
assets/examplemod/animation/exampleblock.json
```

The root object maps animation names to animation definitions.

## Playing an animation

Call the API on the logical server:

```java
AnimationAPI.play(blockEntity, "gate_close");
```

The call returns `false` if the BlockEntity does not extend `FootAnimatedBlockEntity`, the animation name is blank, or the entity is not attached to a server level.

Animation changes are immediate; there is no blending between animations. The last requested animation name is persisted in the BlockEntity's NBT, along with its start game-time, and synchronized to clients. The animation endstate is **not** stored in NBT: it is read only from the JSON definition.

## Animation definition format

Times are seconds. Every animation must either define `endstate` or inherit one using `inheritAnim`.

Supported endstates:

- `holdframe`: keep the final transform after the animation finishes.
- `reset`: return to the original, unanimated model after the animation finishes.
- `loopandreverse`: play to the end and then play backwards repeatedly.

Each timestamp maps to an array of operations. Multiple operations at the same timestamp are supported, including operations targeting different MTL animation indices. The numeric indices in the animation JSON must match the `animPartIndex` values assigned in the MTL file.

```json
{
  "gate_close": {
    "endstate": "holdframe",
    "0.0": [
      {
        "multiIndexOp": {
          "indices": [1, 4],
          "pivot": [0.5, 0.75, 0.5],
          "rotate": [0.0, 0.0, 0.0],
          "translate": [0.0, 0.0, 0.0],
          "easing": "ease_in_out"
        }
      },
      {
        "singleIndexOp": {
          "index": 2,
          "pivot": [0.5, 0.5, 0.5],
          "rotate": [0.0, 0.0, 0.0],
          "easing": "linear"
        }
      }
    ],
    "2.2": [
      {
        "multiIndexOp": {
          "indices": [1, 4],
          "rotate": [-90.0, 0.0, 0.0],
          "easing": "ease_out_bounce"
        }
      },
      {
        "singleIndexOp": {
          "index": 2,
          "rotate": [0.0, 45.0, 0.0]
        }
      }
    ],
    "2.5": [
      {
        "multiIndexOp": {
          "indices": [1, 4],
          "rotate": [-90.0, 0.0, 0.0]
        }
      }
    ]
  },
  "gate_open": {
    "inheritAnim": {
      "name": "gate_close",
      "reverse": true
    },
    "endstate": "reset",
    "2.2": [
      {
        "singleIndexOp": {
          "index": 2,
          "rotate": [0.0, 0.0, 0.0],
          "easing": "ease_out"
        }
      }
    ]
  },
  "bell_ring": {
    "endstate": "loopandreverse",
    "0.0": [
      {
        "singleIndexOp": {
          "index": 3,
          "pivot": [0.5, 1.8, 0.5],
          "rotate": [0.0, 0.0, -15.0],
          "easing": "ease_in_out"
        }
      }
    ],
    "0.15": [
      {
        "singleIndexOp": {
          "index": 3,
          "rotate": [0.0, 0.0, 15.0]
        }
      }
    ]
  }
}
```

### Operations

- `singleIndexOp` targets one MTL animation index using `index`.
- `multiIndexOp` targets every MTL animation index listed in `indices`.
- `pivot` is the rotation pivot in model coordinates.
- `rotate` is Euler XYZ rotation in degrees.
- `translate` is a model-space translation.
- `easing` controls interpolation from this keyframe to the next.

Omitted transform properties use their defaults for that keyframe; they do not inherit values from the previous keyframe. Defaults are pivot `[0.5, 0.5, 0.5]`, zero rotation, and zero translation.

Supported easing names are `linear`, `ease_in`, `ease_out`, `ease_in_out`, `ease_out_bounce`, and `ease_in_bounce`.

### Inheritance

`inheritAnim` copies the parent animation's timeline and endstate. Child timestamps override inherited keyframes for matching material indices and timestamps. The child may override the inherited endstate.

When `reverse` is `true`, the inherited timeline is reversed, including the direction of its easing curves.

## MTL animation indices

Animation indices are assigned inside each material definition in the `.mtl` file, not by OBJ object or group order. Every material defaults to `animPartIndex = -1`, which means it is not animated.

Use `animPartIndex <number>` as an MTL material property anywhere after that material's `newmtl` declaration. It does not need to be adjacent to `newmtl`. For example:

```mtl
newmtl housing
Kd 1.000 1.000 1.000
map_Kd create_realistic_railroad_crossings:block/polish_signal_with_cross_2

newmtl light_left
Kd 1.000 1.000 1.000
map_Kd create_realistic_railroad_crossings:block/polish_signal_with_cross_2
animPartIndex 0

newmtl light_right
Kd 1.000 1.000 1.000
map_Kd create_realistic_railroad_crossings:block/polish_signal_with_cross_2
animPartIndex 1
```

In this example, `light_left` uses animation index `0`, `light_right` uses index `1`, and `housing` remains unanimated because it has no `animPartIndex` property.

Valid values are `-1` or any non-negative integer. `-1` is the default and explicitly disables animation for that material. All OBJ meshes using the same MTL material share its animation index, so materials with the same index animate together. The index is attached to the baked quads produced from that material; OBJ hierarchy order does not affect it.

## Rendering

The base renderer obtains the BlockEntity's current pose through `AnimationAPI.getPose(blockEntity, partialTick)`, wraps the original baked model, and renders temporary transformed quad copies. Cached baked quads are never modified, and animation state is not stored in renderer fields.

Override `getRenderType(blockEntity, state)` in your renderer subclass when the model uses a render type other than solid.
```
