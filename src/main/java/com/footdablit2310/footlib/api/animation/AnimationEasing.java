package com.footdablit2310.footlib.api.animation;

public enum AnimationEasing {
    LINEAR,
    EASE_IN,
    EASE_OUT,
    EASE_IN_OUT,
    EASE_IN_BOUNCE,
    EASE_OUT_BOUNCE;

    public double apply(double value) {
        double t = Math.max(0.0, Math.min(1.0, value));
        return switch (this) {
            case LINEAR -> t;
            case EASE_IN -> t * t;
            case EASE_OUT -> 1.0 - (1.0 - t) * (1.0 - t);
            case EASE_IN_OUT -> t < 0.5
                    ? 2.0 * t * t
                    : 1.0 - Math.pow(-2.0 * t + 2.0, 2.0) / 2.0;
            case EASE_OUT_BOUNCE -> bounceOut(t);
            case EASE_IN_BOUNCE -> 1.0 - bounceOut(1.0 - t);
        };
    }

    /** Returns the easing curve required when its interval is played backwards. */
    public AnimationEasing reversed() {
        return switch (this) {
            case LINEAR, EASE_IN_OUT -> this;
            case EASE_IN -> EASE_OUT;
            case EASE_OUT -> EASE_IN;
            case EASE_IN_BOUNCE -> EASE_OUT_BOUNCE;
            case EASE_OUT_BOUNCE -> EASE_IN_BOUNCE;
        };
    }

    private static double bounceOut(double t) {
        double n1 = 7.5625;
        double d1 = 2.75;
        if (t < 1.0 / d1) return n1 * t * t;
        if (t < 2.0 / d1) {
            t -= 1.5 / d1;
            return n1 * t * t + 0.75;
        }
        if (t < 2.5 / d1) {
            t -= 2.25 / d1;
            return n1 * t * t + 0.9375;
        }
        t -= 2.625 / d1;
        return n1 * t * t + 0.984375;
    }

    public static AnimationEasing parse(String value) {
        return valueOf(value.trim().replace('-', '_').toUpperCase(java.util.Locale.ROOT));
    }
}
