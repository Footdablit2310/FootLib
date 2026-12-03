package com.footdablit2310.footlib.api.animation;

import org.joml.Vector3d;

import java.util.Arrays;

/** Immutable hierarchy node that owns one or more OBJ material animation indices. */
public final class AnimationAnchor {
    private final String name;
    private final String parent;
    private final Vector3d pivot;
    private final int[] materialIndices;

    public AnimationAnchor(String name, String parent, Vector3d pivot, int[] materialIndices) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Anchor name cannot be blank");
        }
        if (parent != null && parent.isBlank()) {
            throw new IllegalArgumentException("Anchor parent cannot be blank");
        }
        if (pivot == null || !Double.isFinite(pivot.x) || !Double.isFinite(pivot.y)
                || !Double.isFinite(pivot.z)) {
            throw new IllegalArgumentException("Anchor pivot must contain finite coordinates");
        }
        if (materialIndices == null) {
            throw new IllegalArgumentException("Anchor material indices are required");
        }
        for (int index : materialIndices) {
            if (index < 0) {
                throw new IllegalArgumentException("Material indices must be non-negative");
            }
        }
        this.name = name;
        this.parent = parent;
        this.pivot = new Vector3d(pivot);
        this.materialIndices = Arrays.copyOf(materialIndices, materialIndices.length);
    }

    public String name() { return name; }
    public String parent() { return parent; }
    public Vector3d pivot() { return new Vector3d(pivot); }
    public int[] materialIndices() { return Arrays.copyOf(materialIndices, materialIndices.length); }
}
