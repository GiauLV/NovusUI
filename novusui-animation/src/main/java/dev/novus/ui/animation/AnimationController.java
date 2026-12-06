package dev.novus.ui.animation;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Coordinates active {@link AnimationTimeline}s, ad-hoc property transitions, and reduced-motion accessibility.
 */
public final class AnimationController {

    private final Map<String, AnimationTimeline> timelines = new LinkedHashMap<>();
    private boolean reducedMotion;

    public AnimationController() {
        this(false);
    }

    public AnimationController(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
    }

    public void start(AnimationTimeline timeline) {
        Objects.requireNonNull(timeline, "timeline");
        timelines.put(timeline.id(), timeline);
    }

    public void stop(String timelineId) {
        timelines.remove(timelineId);
    }

    public AnimationTimeline animateProperty(
            String timelineId,
            String componentId,
            String property,
            float fromValue,
            float toValue,
            float durationSeconds,
            EasingFunction easing
    ) {
        AnimationTrack track = new AnimationTrack(
                componentId,
                property,
                List.of(
                        new Keyframe(0f, fromValue, easing),
                        new Keyframe(Math.max(0f, durationSeconds), toValue, Easings.LINEAR)
                ),
                LoopMode.ONCE
        );
        AnimationTimeline timeline = new AnimationTimeline(timelineId, List.of(track), LoopMode.ONCE);
        start(timeline);
        return timeline;
    }

    public List<DirtyProperty> tick(float deltaSeconds) {
        if (timelines.isEmpty()) {
            return List.of();
        }
        List<DirtyProperty> allDirty = new ArrayList<>();
        Iterator<Map.Entry<String, AnimationTimeline>> it = timelines.entrySet().iterator();
        while (it.hasNext()) {
            AnimationTimeline timeline = it.next().getValue();
            allDirty.addAll(timeline.advance(deltaSeconds, reducedMotion));
            if (timeline.isCompleted()) {
                it.remove();
            }
        }
        return allDirty;
    }

    public int activeTimelineCount() {
        return timelines.size();
    }
}
