package com.footdablit2310.footlib.api.animation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

/** Parses one block's animation JSON, resolving inheritance before publishing definitions. */
public final class AnimationJsonLoader {
    private AnimationJsonLoader() {}

    public static Map<String, AnimationDefinition> parse(JsonObject root) {
        Map<String, AnimationDefinition> resolved = new HashMap<>();
        for (String name : root.keySet()) {
            resolve(name, root, resolved, new HashSet<>());
        }
        return Map.copyOf(resolved);
    }

    private static AnimationDefinition resolve(
            String name,
            JsonObject root,
            Map<String, AnimationDefinition> resolved,
            Set<String> resolving
    ) {
        AnimationDefinition cached = resolved.get(name);
        if (cached != null) return cached;
        if (!resolving.add(name)) {
            throw new IllegalArgumentException("Animation inheritance cycle involving: " + name);
        }

        JsonElement element = root.get(name);
        if (element == null || !element.isJsonObject()) {
            throw new IllegalArgumentException("Animation must be a JSON object: " + name);
        }

        JsonObject animation = element.getAsJsonObject();
        Map<Integer, NavigableMap<Double, AnimationKeyframe>> frames = new HashMap<>();
        AnimationEndState endState = null;

        if (animation.has("inheritAnim")) {
            JsonObject inheritance = animation.getAsJsonObject("inheritAnim");
            String parentName = inheritance.get("name").getAsString();
            AnimationDefinition parent = resolve(parentName, root, resolved, resolving);
            frames = copyFrames(parent.keyframes());
            endState = parent.endState();

            if (inheritance.has("reverse") && inheritance.get("reverse").getAsBoolean()) {
                frames = reverse(frames, parent.durationSeconds());
            }
        }

        if (animation.has("endstate")) {
            endState = AnimationEndState.parse(animation.get("endstate").getAsString());
        } else if (endState == null) {
            throw new IllegalArgumentException(
                    "Animation '" + name + "' must define endstate or inherit one with inheritAnim"
            );
        }

        for (Map.Entry<String, JsonElement> entry : animation.entrySet()) {
            if (entry.getKey().equals("inheritAnim") || entry.getKey().equals("endstate")) continue;

            double timestamp;
            try {
                timestamp = Double.parseDouble(entry.getKey());
            } catch (NumberFormatException ignored) {
                continue;
            }
            if (!Double.isFinite(timestamp) || timestamp < 0.0) {
                throw new IllegalArgumentException("Invalid timestamp in animation " + name + ": " + entry.getKey());
            }
            if (!entry.getValue().isJsonArray()) {
                throw new IllegalArgumentException("Keyframe must contain an operation array: " + entry.getKey());
            }

            JsonArray operations = entry.getValue().getAsJsonArray();
            for (JsonElement operationElement : operations) {
                if (!operationElement.isJsonObject()) {
                    throw new IllegalArgumentException("Animation operations must be objects");
                }
                JsonObject operation = operationElement.getAsJsonObject();
                for (Map.Entry<String, JsonElement> operationEntry : operation.entrySet()) {
                    JsonObject value = operationEntry.getValue().getAsJsonObject();
                    AnimationTransform transform = parseTransform(value);
                    AnimationEasing easing = value.has("easing")
                            ? AnimationEasing.parse(value.get("easing").getAsString())
                            : AnimationEasing.LINEAR;
                    AnimationInterpolation interpolation = value.has("interpolation")
                            ? AnimationInterpolation.parse(value.get("interpolation").getAsString())
                            : AnimationInterpolation.LINEAR;
                    AnimationKeyframe keyframe = new AnimationKeyframe(transform, easing, interpolation);

                    if (operationEntry.getKey().equals("singleIndexOp")) {
                        put(frames, value.get("index").getAsInt(), timestamp, keyframe);
                    } else if (operationEntry.getKey().equals("multiIndexOp")) {
                        JsonArray indices = value.getAsJsonArray("indices");
                        for (JsonElement index : indices) {
                            put(frames, index.getAsInt(), timestamp, keyframe);
                        }
                    } else {
                        throw new IllegalArgumentException("Unknown animation operation: " + operationEntry.getKey());
                    }
                }
            }
        }

        AnimationDefinition definition = new AnimationDefinition(name, endState, frames);
        resolving.remove(name);
        resolved.put(name, definition);
        return definition;
    }

    private static AnimationTransform parseTransform(JsonObject value) {
        Vector3d pivot = value.has("pivot")
                ? vector(value.getAsJsonArray("pivot"))
                : new Vector3d(AnimationTransform.DEFAULT_PIVOT);
        Vector3d rotation = value.has("rotate")
                ? vector(value.getAsJsonArray("rotate"))
                : new Vector3d();
        Vector3d translation = value.has("translate")
                ? vector(value.getAsJsonArray("translate"))
                : new Vector3d();

        Quaterniond quaternion = new Quaterniond().rotationXYZ(
                Math.toRadians(rotation.x),
                Math.toRadians(rotation.y),
                Math.toRadians(rotation.z)
        );
        return new AnimationTransform(pivot, quaternion, translation);
    }

    private static Vector3d vector(JsonArray values) {
        if (values.size() != 3) throw new IllegalArgumentException("Animation vectors must contain exactly 3 numbers");
        Vector3d result = new Vector3d(
                values.get(0).getAsDouble(),
                values.get(1).getAsDouble(),
                values.get(2).getAsDouble()
        );
        if (!Double.isFinite(result.x) || !Double.isFinite(result.y) || !Double.isFinite(result.z)) {
            throw new IllegalArgumentException("Animation vector values must be finite");
        }
        return result;
    }

    private static void put(
            Map<Integer, NavigableMap<Double, AnimationKeyframe>> frames,
            int index,
            double timestamp,
            AnimationKeyframe keyframe
    ) {
        if (index < 0) throw new IllegalArgumentException("JSON animation material indices cannot be negative");
        frames.computeIfAbsent(index, ignored -> new TreeMap<>()).put(timestamp, keyframe);
    }

    private static Map<Integer, NavigableMap<Double, AnimationKeyframe>> copyFrames(
            Map<Integer, NavigableMap<Double, AnimationKeyframe>> source
    ) {
        Map<Integer, NavigableMap<Double, AnimationKeyframe>> result = new HashMap<>();
        source.forEach((index, frames) -> result.put(index, new TreeMap<>(frames)));
        return result;
    }

    private static Map<Integer, NavigableMap<Double, AnimationKeyframe>> reverse(
            Map<Integer, NavigableMap<Double, AnimationKeyframe>> source,
            double duration
    ) {
        Map<Integer, NavigableMap<Double, AnimationKeyframe>> result = new HashMap<>();
        source.forEach((index, frames) -> {
            TreeMap<Double, AnimationKeyframe> reversed = new TreeMap<>();
            var entries = new java.util.ArrayList<>(frames.entrySet());
            if (entries.isEmpty()) {
                result.put(index, reversed);
                return;
            }

            for (int i = 0; i < entries.size() - 1; i++) {
                var earlier = entries.get(i);
                var later = entries.get(i + 1);
                reversed.put(
                        duration - later.getKey(),
                        new AnimationKeyframe(
                                later.getValue().transform(),
                                earlier.getValue().easing().reversed(),
                                earlier.getValue().interpolation()
                        )
                );
            }

            var first = entries.get(0);
            reversed.put(
                    duration - first.getKey(),
                    new AnimationKeyframe(
                            first.getValue().transform(),
                            AnimationEasing.LINEAR,
                            AnimationInterpolation.LINEAR
                    )
            );
            result.put(index, reversed);
        });
        return result;
    }
}
