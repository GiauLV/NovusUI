package dev.novus.ui.api;

import java.util.Objects;

/**
 * Static service locator for the active {@link NovusUI} runtime instance.
 */
public final class NovusUIProvider {

    private static volatile NovusUI instance;

    private NovusUIProvider() {
    }

    public static NovusUI get() {
        NovusUI current = instance;
        if (current == null) {
            throw new IllegalStateException("NovusUI service is not registered yet.");
        }
        return current;
    }

    public static boolean isRegistered() {
        return instance != null;
    }

    public static void register(NovusUI novusUI) {
        instance = Objects.requireNonNull(novusUI, "novusUI");
    }

    public static void unregister() {
        instance = null;
    }
}
