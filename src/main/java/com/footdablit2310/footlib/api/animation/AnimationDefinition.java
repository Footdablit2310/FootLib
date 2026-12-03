package com.footdablit2310.footlib.api.animation;

import java.util.Collections;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.HashMap;

/** Immutable animation definition, indexed by OBJ part index and timestamp in seconds. */
public final class AnimationDefinition {
    private final String name;
    private final AnimationEndState endState;
    private final Map<Integer, NavigableMap<Double, AnimationKeyframe>> keyframes;
    private final double durationSeconds;

    public AnimationDefinition(
            String name,
            AnimationEndState endState,
            Map<Integer, ? extends NavigableMap<Double, AnimationKeyframe>> keyframes
    ) {
        this.name = name;
        this.endState = endState;
        Map<Integer, NavigableMap<Double, AnimationKeyframe>> copy = new HashMap<>();
        double duration = 0.0;
        for (var entry : keyframes.entrySet()) {
            TreeMap<Double, AnimationKeyframe> frames = new TreeMap<>(entry.getValue());
            if (entry.getKey() < 0 || frames.isEmpty()) continue;
            for (double timestamp : frames.keySet()) {
                if (!Double.isFinite(timestamp) || timestamp < 0.0) {
                    throw new IllegalArgumentException("Keyframe timestamps must be finite and non-negative");
                }
                duration = Math.max(duration, timestamp);
            }
            copy.put(entry.getKey(), Collections.unmodifiableNavigableMap(frames));
        }
        this.keyframes = Collections.unmodifiableMap(copy);
        this.durationSeconds = duration;
    }

    public String name() { return name; }
    public AnimationEndState endState() { return endState; }
    public double durationSeconds() { return durationSeconds; }

    public Map<Integer, NavigableMap<Double, AnimationKeyframe>> keyframes() {
        return keyframes;
    }

    public Map<Integer, AnimationTransform> finalTransforms() {
        Map<Integer, AnimationTransform> result = new HashMap<>();
        keyframes.forEach((index, frames) ->
                result.put(index, frames.lastEntry().getValue().transform()));
        return Collections.unmodifiableMap(result);
    }

    public Map<Integer, AnimationTransform> evaluate(double seconds) {
        Map<Integer, AnimationTransform> result = new HashMap<>();
        keyframes.forEach((index, frames) -> result.put(index, evaluatePart(frames, seconds)));
        return Collections.unmodifiableMap(result);
    }

    private static AnimationTransform evaluatePart(
            NavigableMap<Double, AnimationKeyframe> frames,
            double seconds
    ) {
        var first = frames.firstEntry();
        var last = frames.lastEntry();
        if (seconds <= first.getKey()) return first.getValue().transform();
        if (seconds >= last.getKey()) return last.getValue().transform();

        var previous = frames.floorEntry(seconds);
        var next = frames.ceilingEntry(seconds);
        if (previous == null || next == null || previous.getKey().doubleValue() == next.getKey().doubleValue()) {
            return previous == null ? first.getValue().transform() : previous.getValue().transform();
        }

        double alpha = (seconds - previous.getKey()) / (next.getKey() - previous.getKey());
        alpha = previous.getValue().easing().apply(alpha);

        if (previous.getValue().interpolation() == AnimationInterpolation.CATMULL_ROM) {
            var before = frames.lowerEntry(previous.getKey());
            var after = frames.higherEntry(next.getKey());
            AnimationTransform p0 = before == null
                    ? previous.getValue().transform()
                    : before.getValue().transform();
            AnimationTransform p3 = after == null
                    ? next.getValue().transform()
                    : after.getValue().transform();

            return previous.getValue().transform().interpolateCatmullRom(
                    p0, next.getValue().transform(), p3, alpha
            );
        }

        return previous.getValue().transform().interpolate(next.getValue().transform(), alpha);
    }
}
