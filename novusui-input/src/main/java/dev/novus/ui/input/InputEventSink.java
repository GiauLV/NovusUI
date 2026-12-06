package dev.novus.ui.input;

import java.util.UUID;

/**
 * Callback interface receiving normalized {@link InputEvent}s emitted by an {@link InputSource}.
 */
@FunctionalInterface
public interface InputEventSink {

    void onInputEvent(UUID playerId, InputEvent event);
}
