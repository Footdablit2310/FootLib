package com.footdablit2310.footlib.api.animation;

import org.joml.Matrix4d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Immutable anchor hierarchy and named local tracks for one animation. */
public final class AnimationDefinition {
    private final String name;
    private final double durationSeconds;
    private final AnimationEndState endState;
    private final Map<String, AnimationAnchor> anchors;
    private final Map<String, AnimationTrack> tracks;
    private final List<String> evaluationOrder;

    public AnimationDefinition(
            String name,
            double durationSeconds,
            AnimationEndState endState,
            Map<String, AnimationAnchor> anchors,
            Map<String, AnimationTrack> tracks
    ) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Animation name cannot be blank");
        if (!Double.isFinite(durationSeconds) || durationSeconds <= 0.0) {
            throw new IllegalArgumentException("Animation duration must be finite and greater than zero");
        }
        if (endState == null || anchors == null || anchors.isEmpty() || tracks == null || tracks.isEmpty()) {
            throw new IllegalArgumentException("Animation requires an end state, anchors, and tracks");
        }

        this.name = name;
        this.durationSeconds = durationSeconds;
        this.endState = endState;
        this.anchors = Collections.unmodifiableMap(new LinkedHashMap<>(anchors));
        this.tracks = Collections.unmodifiableMap(new LinkedHashMap<>(tracks));

        Set<Integer> assignedParts = new HashSet<>();
        for (AnimationAnchor anchor : this.anchors.values()) {
            if (anchor.parent() != null && !this.anchors.containsKey(anchor.parent())) {
                throw new IllegalArgumentException("Anchor '" + anchor.name()
                        + "' references unknown parent '" + anchor.parent() + "'");
            }
            for (int index : anchor.materialIndices()) {
                if (!assignedParts.add(index)) {
                    throw new IllegalArgumentException("Material index " + index
                            + " is assigned to more than one anchor");
                }
            }
        }
        for (Map.Entry<String, AnimationTrack> entry : this.tracks.entrySet()) {
            if (!this.anchors.containsKey(entry.getKey())) {
                throw new IllegalArgumentException("Track references unknown anchor '" + entry.getKey() + "'");
            }
            if (entry.getValue().keyframes().lastKey() > durationSeconds) {
                throw new IllegalArgumentException("Track '" + entry.getKey()
                        + "' has a keyframe after animation duration");
            }
        }

        this.evaluationOrder = Collections.unmodifiableList(buildEvaluationOrder());
    }

    public String name() { return name; }
    public double durationSeconds() { return durationSeconds; }
    public AnimationEndState endState() { return endState; }
    public Map<String, AnimationAnchor> anchors() { return anchors; }
    public Map<String, AnimationTrack> tracks() { return tracks; }

    /** Evaluates every anchor in parent-before-child order and returns world matrices by MTL index. */
    public Map<Integer, Matrix4d> evaluate(double seconds) {
        double time = Math.max(0.0, Math.min(durationSeconds, seconds));
        Map<String, Matrix4d> worldByAnchor = new HashMap<>();
        Map<Integer, Matrix4d> worldByPart = new HashMap<>();

        for (String anchorName : evaluationOrder) {
            AnimationAnchor anchor = anchors.get(anchorName);
            AnimationTrack track = tracks.get(anchorName);
            AnimationTransform localTransform = track == null
                    ? AnimationTransform.identity()
                    : track.evaluate(time);
            Matrix4d local = localTransform.toMatrix(anchor.pivot());

            Matrix4d world = anchor.parent() == null
                    ? local
                    : new Matrix4d(worldByAnchor.get(anchor.parent())).mul(local);
            worldByAnchor.put(anchorName, world);

            for (int index : anchor.materialIndices()) {
                worldByPart.put(index, new Matrix4d(world));
            }
        }

        return Collections.unmodifiableMap(worldByPart);
    }

    public Map<Integer, Matrix4d> finalTransforms() {
        return evaluate(durationSeconds);
    }

    private List<String> buildEvaluationOrder() {
        List<String> order = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (String name : anchors.keySet()) {
            visit(name, visited, visiting, order);
        }
        return order;
    }

    private void visit(String name, Set<String> visited, Set<String> visiting, List<String> order) {
        if (visited.contains(name)) return;
        if (!visiting.add(name)) {
            throw new IllegalArgumentException("Anchor hierarchy contains a cycle at '" + name + "'");
        }
        AnimationAnchor anchor = anchors.get(name);
        if (anchor.parent() != null) visit(anchor.parent(), visited, visiting, order);
        visiting.remove(name);
        visited.add(name);
        order.add(name);
    }
}
