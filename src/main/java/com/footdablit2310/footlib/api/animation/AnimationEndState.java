package com.footdablit2310.footlib.api.animation;

public enum AnimationEndState {
    HOLD_FRAME,
    RESET,
    LOOP_AND_REVERSE;

    public static AnimationEndState parse(String value) {
        return switch (value.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "holdframe" -> HOLD_FRAME;
            case "reset" -> RESET;
            case "loopandreverse" -> LOOP_AND_REVERSE;
            default -> throw new IllegalArgumentException("Unknown animation endstate: " + value);
        };
    }
}
