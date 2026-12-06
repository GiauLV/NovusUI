package dev.novus.ui.input;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InputSourceTest {

    @Test
    void vanillaAndPacketEventsAndModSourcesEmitNormalizedEvents() {
        UUID playerId = UUID.randomUUID();
        List<InputEvent> events = new ArrayList<>();
        InputEventSink sink = (id, event) -> {
            assertEquals(playerId, id);
            events.add(event);
        };

        // 1. Vanilla polling source
        AtomicReference<AimSample> currentLook = new AtomicReference<>(new AimSample(0f, 0f, 10L));
        VanillaAimInputSource vanilla = new VanillaAimInputSource(
                AimConfig.defaults().withRawMode(true),
                id -> currentLook.get(),
                sink
        );
        vanilla.start(playerId);
        vanilla.poll(playerId); // baseline
        currentLook.set(new AimSample(9f, 0f, 20L));
        vanilla.poll(playerId); // MOVE
        vanilla.emitScroll(playerId, 1.0f, 30L); // SCROLL
        vanilla.stop(playerId);

        assertEquals(
                List.of(InputEventType.FOCUS, InputEventType.MOVE, InputEventType.SCROLL, InputEventType.FOCUS),
                events.stream().map(InputEvent::type).toList()
        );

        // 2. PacketEvents lock-free slot source
        events.clear();
        PacketEventsInputSource packetEvents = new PacketEventsInputSource(AimConfig.defaults().withRawMode(true), sink);
        packetEvents.start(playerId);
        packetEvents.offerRotation(playerId, 10f, 5f, 100L);
        packetEvents.poll(playerId); // baseline
        packetEvents.offerRotation(playerId, 19f, 5f, 200L);
        packetEvents.poll(playerId); // MOVE
        packetEvents.stop(playerId);

        assertEquals(
                List.of(InputEventType.FOCUS, InputEventType.MOVE, InputEventType.FOCUS),
                events.stream().map(InputEvent::type).toList()
        );

        // 3. Companion mod source
        events.clear();
        ModInputSource mod = new ModInputSource(CanvasSpace.HD_1080, sink);
        mod.start(playerId);
        mod.pushPointerMove(playerId, 0.25f, 0.75f, false, false, 500L);
        mod.poll(playerId);
        assertEquals(1, events.size());
        assertEquals(480f, events.get(0).pointer().virtualX(), 1e-4f);
        assertEquals(810f, events.get(0).pointer().virtualY(), 1e-4f);
        mod.stop(playerId);
    }
}
