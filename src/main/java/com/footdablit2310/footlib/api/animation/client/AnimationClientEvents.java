package com.footdablit2310.footlib.api.animation.client;

import com.footdablit2310.footlib.api.animation.AnimationManager;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Registers animation definitions with the client resource reload lifecycle. */
public final class AnimationClientEvents {
    private AnimationClientEvents() {}

    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(AnimationManager.INSTANCE);
    }
}
