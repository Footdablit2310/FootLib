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
        double t = clamp(alpha);
        Vector3d interpolatedPivot = new Vector3d(pivot).lerp(other.pivot, t);
        Vector3d interpolatedTranslation = new Vector3d(translation).lerp(other.translation, t);
        Quaterniond interpolatedRotation = new Quaterniond(rotation)
                .slerp(other.rotation, t).normalize();
        return new AnimationTransform(interpolatedPivot, interpolatedRotation, interpolatedTranslation);
    }

    /**
     * Interpolates this transform (p1) toward next (p2), using the surrounding
     * transforms as Catmull-Rom control points. Quaternion components are
     * hemisphere-aligned and normalized after interpolation.
     */
    public AnimationTransform interpolateCatmullRom(
            AnimationTransform previous,
            AnimationTransform next,
            AnimationTransform nextNext,
            double alpha
    ) {
        double t = clamp(alpha);

        Vector3d interpolatedPivot = catmullRom(
                previous.pivot, pivot, next.pivot, nextNext.pivot, t
        );
        Vector3d interpolatedTranslation = catmullRom(
                previous.translation, translation, next.translation, nextNext.translation, t
        );

        Quaterniond q0 = aligned(previous.rotation, rotation);
        Quaterniond q1 = new Quaterniond(rotation);
        Quaterniond q2 = aligned(next.rotation, rotation);
        Quaterniond q3 = aligned(nextNext.rotation, rotation);

        Quaterniond interpolatedRotation = new Quaterniond(
                catmullRom(q0.x, q1.x, q2.x, q3.x, t),
                catmullRom(q0.y, q1.y, q2.y, q3.y, t),
                catmullRom(q0.z, q1.z, q2.z, q3.z, t),
                catmullRom(q0.w, q1.w, q2.w, q3.w, t)
        );

        if (interpolatedRotation.lengthSquared() < 1.0E-24) {
            interpolatedRotation.set(q1);
        } else {
            interpolatedRotation.normalize();
        }

        return new AnimationTransform(interpolatedPivot, interpolatedRotation, interpolatedTranslation);
    }

    private static Quaterniond aligned(Quaterniond value, Quaterniond reference) {
        Quaterniond result = new Quaterniond(value);
        double dot = result.x * reference.x + result.y * reference.y
                + result.z * reference.z + result.w * reference.w;
        if (dot < 0.0) {
            result.set(
                -result.x,
                -result.y,
                -result.z,
                -result.w
            );
        }
        return result;
    }

    private static Vector3d catmullRom(
            Vector3d p0,
            Vector3d p1,
            Vector3d p2,
            Vector3d p3,
            double t
    ) {
        return new Vector3d(
                catmullRom(p0.x, p1.x, p2.x, p3.x, t),
                catmullRom(p0.y, p1.y, p2.y, p3.y, t),
                catmullRom(p0.z, p1.z, p2.z, p3.z, t)
        );
    }

    private static double catmullRom(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * (
                2.0 * p1
                        + (-p0 + p2) * t
                        + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2
                        + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
        );
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static boolean finite(Vector3d value) {
        return Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
    }

    private static boolean finite(Quaterniond value) {
        return Double.isFinite(value.x) && Double.isFinite(value.y)
                && Double.isFinite(value.z) && Double.isFinite(value.w);
    }
}
