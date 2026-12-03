package com.footdablit2310.footlib.api.animation;

/** Interpolation used from one keyframe to the next. */
public enum AnimationInterpolation {
    LINEAR,
    CATMULL_ROM;

    public static AnimationInterpolation parse(String value) {
        return switch (value.trim().toLowerCase(java.util.Locale.ROOT).replace('-', '_')) {
            case "linear" -> LINEAR;
            case "catmullrom", "catmull_rom" -> CATMULL_ROM;
            default -> throw new IllegalArgumentException("Unknown animation interpolation: " + value);
        };
    }
}
