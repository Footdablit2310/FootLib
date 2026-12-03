package com.footdablit2310.footlib.api.animation;

public record AnimationKeyframe(
        AnimationTransform transform,
        AnimationEasing easing,
        AnimationInterpolation interpolation
) {
    public AnimationKeyframe {
        if (transform == null || easing == null || interpolation == null) {
            throw new IllegalArgumentException("Keyframe transform, easing, and interpolation are required");
        }
    }
}
