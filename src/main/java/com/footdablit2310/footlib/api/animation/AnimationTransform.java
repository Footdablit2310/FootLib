package com.footdablit2310.footlib.api.animation;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/** A complete, absolute transform for one OBJ part. */
public final class AnimationTransform {
    public static final Vector3d DEFAULT_PIVOT = new Vector3d(0.5, 0.5, 0.5);

    private final Vector3d pivot;
    private final Quaterniond rotation;
    private final Vector3d translation;

    public AnimationTransform(Vector3d pivot, Quaterniond rotation, Vector3d translation) {
        if (pivot == null || rotation == null || translation == null) {
            throw new IllegalArgumentException("Animation transform values cannot be null");
        }
        if (!finite(pivot) || !finite(translation) || !finite(rotation)) {
            throw new IllegalArgumentException("Animation transform values must be finite");
        }
        if (rotation.lengthSquared() < 1.0E-24) {
            throw new IllegalArgumentException("Animation rotation must be non-zero");
        }
        this.pivot = new Vector3d(pivot);
        this.rotation = new Quaterniond(rotation).normalize();
        this.translation = new Vector3d(translation);
    }

    public static AnimationTransform identity() {
        return new AnimationTransform(DEFAULT_PIVOT, new Quaterniond(), new Vector3d());
    }

    public Vector3d pivot() { return new Vector3d(pivot); }
    public Quaterniond rotation() { return new Quaterniond(rotation); }
    public Vector3d translation() { return new Vector3d(translation); }

    public AnimationTransform interpolate(AnimationTransform other, double alpha) {
        double t = Math.max(0.0, Math.min(1.0, alpha));
        Vector3d interpolatedPivot = new Vector3d(pivot).lerp(other.pivot, t);
        Vector3d interpolatedTranslation = new Vector3d(translation).lerp(other.translation, t);
        Quaterniond interpolatedRotation = new Quaterniond(rotation)
                .slerp(other.rotation, t).normalize();
        return new AnimationTransform(interpolatedPivot, interpolatedRotation, interpolatedTranslation);
    }

    private static boolean finite(Vector3d value) {
        return Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
    }

    private static boolean finite(Quaterniond value) {
        return Double.isFinite(value.x) && Double.isFinite(value.y)
                && Double.isFinite(value.z) && Double.isFinite(value.w);
    }
}
