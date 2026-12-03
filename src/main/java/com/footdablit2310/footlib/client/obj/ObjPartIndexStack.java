package com.footdablit2310.footlib.client.obj;

import java.util.ArrayDeque;
import java.util.Deque;

public final class ObjPartIndexStack {
    private static final ThreadLocal<Deque<Integer>> STACK =
            ThreadLocal.withInitial(ArrayDeque::new);

    private ObjPartIndexStack() {}

    public static void push(int index) {
        STACK.get().push(index);
    }

    public static void pop() {
        Deque<Integer> stack = STACK.get();

        if (!stack.isEmpty()) {
            stack.pop();
        }

        if (stack.isEmpty()) {
            STACK.remove();
        }
    }

    public static int current() {
        Deque<Integer> stack = STACK.get();
        return stack.isEmpty() ? -1 : stack.peek();
    }
}
