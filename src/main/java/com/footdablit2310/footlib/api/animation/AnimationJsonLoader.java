package com.footdablit2310.footlib.api.animation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Strict parser for the named-anchor animation resource format. */
public final class AnimationJsonLoader {
    private AnimationJsonLoader() {}

    public static Map<String, AnimationDefinition> parse(JsonObject root) {
        requireKeys(root, "animation resource", "anchors", "animations");
        Map<String, AnimationAnchor> anchors = parseAnchors(requireObject(root, "anchors", "animation resource"));
        JsonObject animationsObject = requireObject(root, "animations", "animation resource");
        if (animationsObject.size() == 0) {
            throw new IllegalArgumentException("'animations' must contain at least one animation");
        }

        Map<String, AnimationDefinition> definitions = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : animationsObject.entrySet()) {
            String name = entry.getKey();
            JsonObject animation = requireObject(entry.getValue(), "animation '" + name + "'");
            requireKeys(animation, "animation '" + name + "'", "duration", "end_state", "tracks");

            double duration = finiteNumber(animation, "duration", "animation '" + name + "'");
            if (duration <= 0.0) {
                throw new IllegalArgumentException("Animation '" + name + "' duration must be greater than zero");
            }
            AnimationEndState endState = AnimationEndState.parse(
                    requireString(animation, "end_state", "animation '" + name + "'")
            );
            JsonObject tracksObject = requireObject(animation, "tracks", "animation '" + name + "'");
            if (tracksObject.size() == 0) {
                throw new IllegalArgumentException("Animation '" + name + "' must contain at least one track");
            }

            Map<String, AnimationTrack> tracks = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> trackEntry : tracksObject.entrySet()) {
                String anchorName = trackEntry.getKey();
                if (!anchors.containsKey(anchorName)) {
                    throw new IllegalArgumentException("Animation '" + name
                            + "' has a track for unknown anchor '" + anchorName + "'");
                }
                JsonArray frames = requireArray(trackEntry.getValue(),
                        "track '" + anchorName + "' in animation '" + name + "'");
                if (frames.size() == 0) {
                    throw new IllegalArgumentException("Track '" + anchorName + "' cannot be empty");
                }

                Map<Double, AnimationKeyframe> keyframes = new LinkedHashMap<>();
                double previousTime = -1.0;
                for (int i = 0; i < frames.size(); i++) {
                    JsonObject frame = requireObject(frames.get(i),
                            "keyframe " + i + " of track '" + anchorName + "'");
                    String context = "keyframe " + i + " of track '" + anchorName + "'";
                    requireKeys(frame, context, "time", "rotation", "translation", "easing", "interpolation");

                    double time = finiteNumber(frame, "time", context);
                    if (time < 0.0 || time <= previousTime) {
                        throw new IllegalArgumentException(context
                                + " times must be non-negative and strictly increasing");
                    }
                    if (i == 0 && time != 0.0) {
                        throw new IllegalArgumentException("Track '" + anchorName + "' must start at time 0");
                    }
                    if (time > duration) {
                        throw new IllegalArgumentException(context + " occurs after animation duration " + duration);
                    }
                    previousTime = time;

                    Vector3d rotationDegrees = vector(frame, "rotation", context);
                    Vector3d translation = vector(frame, "translation", context);
                    Quaterniond rotation = new Quaterniond().rotationXYZ(
                            Math.toRadians(rotationDegrees.x),
                            Math.toRadians(rotationDegrees.y),
                            Math.toRadians(rotationDegrees.z)
                    );
                    AnimationTransform transform = new AnimationTransform(rotation, translation);
                    AnimationEasing easing = AnimationEasing.parse(
                            requireString(frame, "easing", context)
                    );
                    AnimationInterpolation interpolation = AnimationInterpolation.parse(
                            requireString(frame, "interpolation", context)
                    );
                    keyframes.put(time, new AnimationKeyframe(transform, easing, interpolation));
                }
                tracks.put(anchorName, new AnimationTrack(keyframes));
            }

            definitions.put(name, new AnimationDefinition(name, duration, endState, anchors, tracks));
        }
        return Map.copyOf(definitions);
    }

    private static Map<String, AnimationAnchor> parseAnchors(JsonObject object) {
        if (object.size() == 0) throw new IllegalArgumentException("'anchors' must contain at least one anchor");
        Map<String, AnimationAnchor> anchors = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String name = entry.getKey();
            JsonObject anchor = requireObject(entry.getValue(), "anchor '" + name + "'");
            requireKeys(anchor, "anchor '" + name + "'", "parent", "pivot", "parts");

            JsonElement parentElement = anchor.get("parent");
            if (parentElement == null) throw new IllegalArgumentException("Anchor '" + name + "' requires parent");
            String parent = parentElement.isJsonNull() ? null : requireString(parentElement, "anchor '" + name + "' parent");
            Vector3d pivot = vector(anchor, "pivot", "anchor '" + name + "'");
            JsonArray partsArray = requireArray(anchor.get("parts"), "parts of anchor '" + name + "'");
            int[] parts = new int[partsArray.size()];
            for (int i = 0; i < parts.length; i++) {
                JsonElement part = partsArray.get(i);
                if (!part.isJsonPrimitive() || !part.getAsJsonPrimitive().isNumber()) {
                    throw new IllegalArgumentException("Anchor '" + name + "' parts must be integer indices");
                }
                double value = part.getAsDouble();
                if (!Double.isFinite(value) || value < 0 || value != Math.rint(value)
                        || value > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("Anchor '" + name + "' contains invalid material index " + value);
                }
                parts[i] = (int) value;
            }
            anchors.put(name, new AnimationAnchor(name, parent, pivot, parts));
        }

        for (AnimationAnchor anchor : anchors.values()) {
            if (anchor.parent() != null && !anchors.containsKey(anchor.parent())) {
                throw new IllegalArgumentException("Anchor '" + anchor.name()
                        + "' references unknown parent '" + anchor.parent() + "'");
            }
        }
        return anchors;
    }

    private static Vector3d vector(JsonObject object, String key, String context) {
        JsonArray array = requireArray(object.get(key), context + " field '" + key + "'");
        if (array.size() != 3) {
            throw new IllegalArgumentException(context + " field '" + key + "' must contain exactly 3 numbers");
        }
        double x = number(array.get(0), context + " " + key + "[0]");
        double y = number(array.get(1), context + " " + key + "[1]");
        double z = number(array.get(2), context + " " + key + "[2]");
        return new Vector3d(x, y, z);
    }

    private static double finiteNumber(JsonObject object, String key, String context) {
        return number(object.get(key), context + " field '" + key + "'");
    }

    private static double number(JsonElement element, String context) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(context + " must be a number");
        }
        double value = element.getAsDouble();
        if (!Double.isFinite(value)) throw new IllegalArgumentException(context + " must be finite");
        return value;
    }

    private static String requireString(JsonObject object, String key, String context) {
        return requireString(object.get(key), context + " field '" + key + "'");
    }

    private static String requireString(JsonElement element, String context) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()
                || element.getAsString().isBlank()) {
            throw new IllegalArgumentException(context + " must be a non-blank string");
        }
        return element.getAsString();
    }

    private static JsonObject requireObject(JsonObject object, String key, String context) {
        return requireObject(object.get(key), context + " field '" + key + "'");
    }

    private static JsonObject requireObject(JsonElement element, String context) {
        if (element == null || !element.isJsonObject()) {
            throw new IllegalArgumentException(context + " must be an object");
        }
        return element.getAsJsonObject();
    }

    private static JsonArray requireArray(JsonElement element, String context) {
        if (element == null || !element.isJsonArray()) {
            throw new IllegalArgumentException(context + " must be an array");
        }
        return element.getAsJsonArray();
    }

    private static void requireKeys(JsonObject object, String context, String... allowed) {
        java.util.Set<String> accepted = java.util.Set.of(allowed);
        for (String key : object.keySet()) {
            if (!accepted.contains(key)) {
                throw new IllegalArgumentException(context + " contains unknown property '" + key + "'");
            }
        }
        for (String key : allowed) {
            if (!object.has(key)) {
                throw new IllegalArgumentException(context + " is missing required property '" + key + "'");
            }
        }
    }
}
