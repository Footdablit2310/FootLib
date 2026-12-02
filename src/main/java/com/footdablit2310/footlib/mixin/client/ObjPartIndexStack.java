package com.footdablit2310.footlib.mixin.client;

import java.util.ArrayDeque;
import java.util.Deque;

/** Tracks deterministic OBJ part indices while NeoForge bakes an OBJ model. */
public final class ObjPartIndexStack {
    private static final ThreadLocal<Deque<State>> STATES =
            ThreadLocal.withInitial(ArrayDeque::new);

    private ObjPartIndexStack() {}

    public static void beginModel() {
        STATES.get().push(new State());
    }

    public static void endModel() {
        Deque<State> stack = STATES.get();
        if (!stack.isEmpty()) stack.pop();
        if (stack.isEmpty()) STATES.remove();
    }

    public static void enterPart() {
        Deque<State> stack = STATES.get();
        if (stack.isEmpty()) return;
        State state = stack.peek();
        state.previousIndices.push(state.currentIndex);
        state.currentIndex = state.nextIndex++;
    }

    public static void leavePart() {
        Deque<State> stack = STATES.get();
        if (stack.isEmpty()) return;
        State state = stack.peek();
        if (!state.previousIndices.isEmpty()) {
            state.currentIndex = state.previousIndices.pop();
        }
    }

    public static int currentPartIndex() {
        Deque<State> stack = STATES.get();
        return stack.isEmpty() ? -1 : stack.peek().currentIndex;
    }

    private static final class State {
        private int nextIndex;
        private int currentIndex = -1;
        private final Deque<Integer> previousIndices = new ArrayDeque<>();
    }
}
