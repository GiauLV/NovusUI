package dev.novus.ui.animation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stateful timeline of {@link AnimationTrack}s with dirty-property emission and reduced-motion support.
 */
public final class AnimationTimeline {

    private static final float EPSILON = 1e-5f;

    private final String id;
    private final List<AnimationTrack> tracks;
    private final LoopMode loopMode;
    private final float durationSeconds;
    private final Map<String, Float> lastEmitted = new HashMap<>();

    private float elapsedSeconds = 0f;
    private boolean playing = true;
    private boolean completed = false;

    public AnimationTimeline(String id, List<AnimationTrack> tracks, LoopMode loopMode) {
        this.id = Objects.requireNonNull(id, "id");
        this.tracks = List.copyOf(Objects.requireNonNull(tracks, "tracks"));
        this.loopMode = Objects.requireNonNullElse(loopMode, LoopMode.ONCE);
        float maxDuration = 0f;
        for (AnimationTrack track : this.tracks) {
            maxDuration = Math.max(maxDuration, track.durationSeconds());
        }
        this.durationSeconds = maxDuration;
    }

    public String id() {
        return id;
    }

    public List<AnimationTrack> tracks() {
        return tracks;
    }

    public LoopMode loopMode() {
        return loopMode;
    }

    public float durationSeconds() {
        return durationSeconds;
    }

    public float elapsedSeconds() {
        return elapsedSeconds;
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void pause() {
        this.playing = false;
    }

    public void play() {
        this.playing = true;
    }

    public void reset() {
        this.elapsedSeconds = 0f;
        this.completed = false;
        this.playing = true;
        this.lastEmitted.clear();
    }

    public List<DirtyProperty> advance(float deltaSeconds, boolean reducedMotion) {
        if (!playing || completed) {
            return List.of();
        }
        if (deltaSeconds < 0f || !Float.isFinite(deltaSeconds)) {
            throw new IllegalArgumentException("deltaSeconds must be finite and >= 0");
        }

        if (reducedMotion) {
            elapsedSeconds = durationSeconds;
            completed = true;
            playing = false;
            return sampleDirty(true);
        }

        elapsedSeconds += deltaSeconds;
        if (loopMode == LoopMode.ONCE && elapsedSeconds >= durationSeconds) {
            elapsedSeconds = durationSeconds;
            completed = true;
            playing = false;
        }
        return sampleDirty(false);
    }

    private List<DirtyProperty> sampleDirty(boolean reducedMotion) {
        List<DirtyProperty> dirty = new ArrayList<>();
        for (AnimationTrack track : tracks) {
            float value = track.evaluate(elapsedSeconds, reducedMotion);
            String key = track.componentId() + "::" + track.property();
            Float previous = lastEmitted.get(key);
            if (previous == null || Math.abs(previous - value) > EPSILON) {
                lastEmitted.put(key, value);
                dirty.add(new DirtyProperty(track.componentId(), track.property(), value));
            }
        }
        return dirty;
    }
}
