package com.footdablit2310.footlib.mixin.client;

import java.util.ArrayDeque;
import java.util.Deque;

final class ObjPartIndexStack {
    private static final ThreadLocal<Deque<Integer>> STACK =
            ThreadLocal.withInitial(ArrayDeque::new);

    private ObjPartIndexStack() {}

    static void push(int index) {
        STACK.get().push(index);
    }

    static void pop() {
        Deque<Integer> stack = STACK.get();
        if (!stack.isEmpty()) stack.pop();
        if (stack.isEmpty()) STACK.remove();
    }

    static int current() {
        Deque<Integer> stack = STACK.get();
        return stack.isEmpty() ? -1 : stack.peek();
    }
}
