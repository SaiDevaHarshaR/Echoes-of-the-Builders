package com.ancientbuilders.client.animation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Pure linear interpolation shared by the Blockbench runtime player and offline tests. */
public final class AnimationKeyframeSampler {
    private AnimationKeyframeSampler() {}

    public record Keyframe(float time, float x, float y, float z) {
        public Keyframe {
            if (!Float.isFinite(time) || !Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
                throw new IllegalArgumentException("Animation keyframes must contain finite numbers");
            }
            if (time < 0.0F) throw new IllegalArgumentException("Animation keyframe time cannot be negative");
        }
    }

    /** Convenience API for tests and tools. The render path should use sampleInto to reuse arrays. */
    public static float[] sample(List<Keyframe> source, float requestedTime, float duration, boolean loop) {
        float[] result = new float[3];
        sampleInto(source, requestedTime, duration, loop, result);
        return result;
    }

    /** Samples an xyz pose into a caller-owned vector, avoiding allocations during entity rendering. */
    public static void sampleInto(List<Keyframe> source, float requestedTime, float duration,
                                  boolean loop, float[] result) {
        if (result == null || result.length < 3) {
            throw new IllegalArgumentException("Animation sample target must contain at least three values");
        }
        if (source == null || source.isEmpty()) {
            result[0] = result[1] = result[2] = 0.0F;
            return;
        }

        List<Keyframe> frames = source;
        if (!isSorted(frames)) {
            frames = new ArrayList<>(source);
            frames.sort(Comparator.comparingDouble(Keyframe::time));
        }
        if (frames.size() == 1) {
            set(result, frames.get(0));
            return;
        }

        float end = Math.max(0.0F, duration);
        float time = Float.isFinite(requestedTime) ? Math.max(0.0F, requestedTime) : 0.0F;
        if (loop && end > 0.0F) time %= end;
        else time = Math.min(time, end > 0.0F ? end : frames.get(frames.size() - 1).time());

        Keyframe first = frames.get(0);
        if (time <= first.time()) {
            set(result, first);
            return;
        }
        Keyframe last = frames.get(frames.size() - 1);
        if (time >= last.time()) {
            set(result, last);
            return;
        }

        for (int index = 1; index < frames.size(); index++) {
            Keyframe right = frames.get(index);
            if (time > right.time()) continue;
            Keyframe left = frames.get(index - 1);
            float span = right.time() - left.time();
            if (span <= 0.000001F) {
                set(result, right);
                return;
            }
            float amount = Math.max(0.0F, Math.min(1.0F, (time - left.time()) / span));
            result[0] = lerp(left.x(), right.x(), amount);
            result[1] = lerp(left.y(), right.y(), amount);
            result[2] = lerp(left.z(), right.z(), amount);
            return;
        }
        set(result, last);
    }

    private static boolean isSorted(List<Keyframe> frames) {
        for (int index = 1; index < frames.size(); index++) {
            if (frames.get(index).time() < frames.get(index - 1).time()) return false;
        }
        return true;
    }

    private static void set(float[] result, Keyframe frame) {
        result[0] = frame.x();
        result[1] = frame.y();
        result[2] = frame.z();
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }
}
