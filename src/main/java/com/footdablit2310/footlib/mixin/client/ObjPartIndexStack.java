package com.footdablit2310.footlib.mixin.client;

import com.footdablit2310.footlib.api.animation.obj.AnimatableObjPart;
import net.neoforged.neoforge.client.model.obj.ObjModel;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicInteger;

/** Assigns stable indices from OBJ hierarchy order and tracks the part currently being baked. */
public final class ObjPartIndexStack {
    private static final ThreadLocal<Deque<State>> STATES =
            ThreadLocal.withInitial(ArrayDeque::new);

    private ObjPartIndexStack() {}

    public static void beginModel(ObjModel model) {
        Deque<State> stack = STATES.get();
        State state = new State();
        stack.push(state);

        AtomicInteger nextIndex = new AtomicInteger();
        ObjModelAccessor accessor = (ObjModelAccessor) (Object) model;
        for (ObjModel.ModelGroup group : accessor.footlib$getParts().values()) {
            assignRecursively(group, nextIndex);
        }
    }

    private static void assignRecursively(ObjModel.ModelObject part, AtomicInteger nextIndex) {
        ((AnimatableObjPart) (Object) part).footlib$setAnimPartIndex(nextIndex.getAndIncrement());
        if (part instanceof ObjModel.ModelGroup group) {
            ObjModelModelGroupAccessor accessor = (ObjModelModelGroupAccessor) (Object) group;
            for (ObjModel.ModelObject child : accessor.footlib$getParts().values()) {
                assignRecursively(child, nextIndex);
            }
        }
    }

    public static void endModel() {
        Deque<State> stack = STATES.get();
        if (!stack.isEmpty()) stack.pop();
        if (stack.isEmpty()) STATES.remove();
    }

    public static void enterPart(int index) {
        Deque<State> stack = STATES.get();
        if (stack.isEmpty()) return;
        State state = stack.peek();
        state.previousIndices.push(state.currentIndex);
        state.currentIndex = index;
    }

    public static void leavePart() {
        Deque<State> stack = STATES.get();
        if (stack.isEmpty()) return;
        State state = stack.peek();
        if (!state.previousIndices.isEmpty()) state.currentIndex = state.previousIndices.pop();
    }

    public static int currentPartIndex() {
        Deque<State> stack = STATES.get();
        return stack.isEmpty() ? -1 : stack.peek().currentIndex;
    }

    private static final class State {
        private int currentIndex = -1;
        private final Deque<Integer> previousIndices = new ArrayDeque<>();
    }
}
