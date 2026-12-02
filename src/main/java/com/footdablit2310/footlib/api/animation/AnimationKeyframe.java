package com.footdablit2310.footlib.api.animation;

public record AnimationKeyframe(AnimationTransform transform, AnimationEasing easing) {
    public AnimationKeyframe {
        if (transform == null || easing == null) {
            throw new IllegalArgumentException("Keyframe transform and easing are required");
        }
    }
}
