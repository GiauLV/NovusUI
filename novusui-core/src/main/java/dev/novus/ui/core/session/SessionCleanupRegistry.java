package dev.novus.ui.core.session;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Idempotent LIFO cleanup action stack for a single {@link ManagedUiSession}.
 */
public final class SessionCleanupRegistry {

    private final Deque<Runnable> actions = new ArrayDeque<>();
    private boolean executed;

    public synchronized void register(Runnable action) {
        Objects.requireNonNull(action, "action");
        if (executed) {
            runSafely(action);
            return;
        }
        actions.push(action);
    }

    public synchronized void runAll() {
        if (executed) {
            return;
        }
        executed = true;
        while (!actions.isEmpty()) {
            runSafely(actions.pop());
        }
    }

    private static void runSafely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ignored) {
            // Cleanup must never abort remaining teardown steps.
        }
    }
}
