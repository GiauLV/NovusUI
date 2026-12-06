package dev.novus.ui.input;

import java.util.UUID;

/**
 * Pluggable input source (vanilla aim, PacketEvents, or companion mod).
 */
public interface InputSource {

    String id();

    void start(UUID playerId);

    void stop(UUID playerId);

    void poll(UUID playerId);
}
