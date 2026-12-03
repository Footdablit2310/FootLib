package com.footdablit2310.footlib.api.animation;

/** Behavior after the explicit animation duration has elapsed. */
public enum AnimationEndState {
    HOLD,
    RESET,
    LOOP_REVERSE;

    public static AnimationEndState parse(String value) {
        return switch (value.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "hold" -> HOLD;
            case "reset" -> RESET;
            case "loop_reverse" -> LOOP_REVERSE;
            default -> throw new IllegalArgumentException("Unknown animation end_state: " + value);
        };
    }
}
