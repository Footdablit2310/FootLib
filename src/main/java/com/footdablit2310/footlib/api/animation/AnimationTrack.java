package com.footdablit2310.footlib.api.animation;

import java.util.Collections;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/** Immutable, time-ordered local transform track for one named anchor. */
public final class AnimationTrack {
    private final NavigableMap<Double, AnimationKeyframe> keyframes;

    public AnimationTrack(Map<Double, AnimationKeyframe> keyframes) {
        if (keyframes == null || keyframes.isEmpty()) {
            throw new IllegalArgumentException("Animation tracks must contain keyframes");
        }
        TreeMap<Double, AnimationKeyframe> copy = new TreeMap<>();
        keyframes.forEach((time, frame) -> {
            if (time == null || !Double.isFinite(time) || time < 0.0 || frame == null) {
                throw new IllegalArgumentException("Track keyframes require finite non-negative times and values");
            }
            if (copy.put(time, frame) != null) {
                throw new IllegalArgumentException("Duplicate keyframe time: " + time);
            }
        });
        if (copy.firstKey() != 0.0) {
            throw new IllegalArgumentException("Every animation track must start at time 0");
        }
        this.keyframes = Collections.unmodifiableNavigableMap(copy);
    }

    public NavigableMap<Double, AnimationKeyframe> keyframes() {
        return keyframes;
    }

    public AnimationTransform evaluate(double seconds) {
        var first = keyframes.firstEntry();
        var last = keyframes.lastEntry();
        if (seconds <= first.getKey()) return first.getValue().transform();
        if (seconds >= last.getKey()) return last.getValue().transform();

        var start = keyframes.floorEntry(seconds);
        var end = keyframes.higherEntry(start.getKey());
        double progress = (seconds - start.getKey()) / (end.getKey() - start.getKey());
        progress = start.getValue().easing().apply(progress);

        if (start.getValue().interpolation() == AnimationInterpolation.CATMULL_ROM) {
            var before = keyframes.lowerEntry(start.getKey());
            var after = keyframes.higherEntry(end.getKey());
            AnimationTransform p0 = before == null
                    ? start.getValue().transform()
                    : before.getValue().transform();
            AnimationTransform p3 = after == null
                    ? end.getValue().transform()
                    : after.getValue().transform();
            return start.getValue().transform().interpolateCatmullRom(
                    p0, end.getValue().transform(), p3, progress
            );
        }

        return start.getValue().transform().interpolate(end.getValue().transform(), progress);
    }
}
