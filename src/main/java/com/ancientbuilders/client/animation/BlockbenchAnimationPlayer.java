package com.ancientbuilders.client.animation;

import com.ancientbuilders.AncientBuilders;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plays the project's Bedrock/Blockbench interchange clips on native Java ModelParts.
 * The player accepts only numeric static-vector keyframes produced by this project's asset
 * pipeline. Unknown bones/channels are ignored, keeping the runtime tolerant of future assets.
 */
public final class BlockbenchAnimationPlayer {
    private static final Map<ResourceLocation, JsonObject> RESOURCE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, AnimationClip> CLIP_CACHE = new ConcurrentHashMap<>();

    private BlockbenchAnimationPlayer() {}

    public static boolean apply(String animationFile, String animationName, float seconds,
                                Map<String, ModelPart> modelBones) {
        if (animationFile == null || animationName == null || modelBones == null || modelBones.isEmpty()) return false;
        AnimationClip clip = loadClip(animationFile, animationName);
        if (clip == null) return false;
        float time = Float.isFinite(seconds) ? Math.max(0.0F, seconds) : 0.0F;
        // Reuse two small vectors across all bones/channels in this entity render call.
        float[] first = new float[3];
        float[] value = new float[3];

        for (Map.Entry<String, BoneAnimation> entry : clip.bones().entrySet()) {
            ModelPart part = modelBones.get(entry.getKey());
            if (part == null) continue;
            BoneAnimation animation = entry.getValue();
            if (!animation.rotation().isEmpty()) {
                float[] base = {part.xRot, part.yRot, part.zRot};
                AnimationKeyframeSampler.sampleInto(animation.rotation(), 0.0F, clip.length(), false, first);
                AnimationKeyframeSampler.sampleInto(animation.rotation(), time, clip.length(), clip.loop(), value);
                part.xRot = base[0] + (float) Math.toRadians(value[0] - first[0]);
                part.yRot = base[1] + (float) Math.toRadians(value[1] - first[1]);
                part.zRot = base[2] + (float) Math.toRadians(value[2] - first[2]);
            }
            if (!animation.position().isEmpty()) {
                float[] base = {part.x, part.y, part.z};
                AnimationKeyframeSampler.sampleInto(animation.position(), 0.0F, clip.length(), false, first);
                AnimationKeyframeSampler.sampleInto(animation.position(), time, clip.length(), clip.loop(), value);
                part.x = base[0] + value[0] - first[0];
                part.y = base[1] + value[1] - first[1];
                part.z = base[2] + value[2] - first[2];
            }
            if (!animation.scale().isEmpty()) {
                AnimationKeyframeSampler.sampleInto(animation.scale(), 0.0F, clip.length(), false, first);
                AnimationKeyframeSampler.sampleInto(animation.scale(), time, clip.length(), clip.loop(), value);
                part.xScale *= ratio(value[0], first[0]);
                part.yScale *= ratio(value[1], first[1]);
                part.zScale *= ratio(value[2], first[2]);
            }
        }
        return true;
    }

    /** Clear parsed assets when a resource pack reloads or a development resource is replaced. */
    public static void clearCache() {
        RESOURCE_CACHE.clear();
        CLIP_CACHE.clear();
    }

    private static float ratio(float value, float base) {
        if (Math.abs(base) < 0.0001F) return 1.0F;
        return Math.max(0.01F, Math.min(20.0F, value / base));
    }

    private static AnimationClip loadClip(String fileName, String animationName) {
        String cacheKey = fileName + "|" + animationName;
        AnimationClip cached = CLIP_CACHE.get(cacheKey);
        if (cached != null) return cached;
        try {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                    AncientBuilders.MOD_ID, "animations/" + fileName + ".animation.json");
            JsonObject root = RESOURCE_CACHE.computeIfAbsent(location, BlockbenchAnimationPlayer::readResource);
            if (root == null || !root.has("animations") || !root.get("animations").isJsonObject()) return null;
            JsonObject animations = root.getAsJsonObject("animations");
            if (!animations.has(animationName) || !animations.get(animationName).isJsonObject()) return null;
            JsonObject raw = animations.getAsJsonObject(animationName);
            float length = Math.max(0.01F, number(raw, "animation_length", 1.0F));
            boolean loop = raw.has("loop") && raw.get("loop").getAsBoolean();
            Map<String, BoneAnimation> bones = new HashMap<>();
            if (raw.has("bones") && raw.get("bones").isJsonObject()) {
                for (Map.Entry<String, JsonElement> bone : raw.getAsJsonObject("bones").entrySet()) {
                    if (!bone.getValue().isJsonObject()) continue;
                    JsonObject channels = bone.getValue().getAsJsonObject();
                    bones.put(bone.getKey(), new BoneAnimation(
                            parseChannel(channels, "rotation"), parseChannel(channels, "position"),
                            parseChannel(channels, "scale")));
                }
            }
            AnimationClip clip = new AnimationClip(length, loop, bones);
            CLIP_CACHE.put(cacheKey, clip);
            return clip;
        } catch (RuntimeException exception) {
            // Broken/unsupported animation must never crash an entity renderer.
            return null;
        }
    }

    private static JsonObject readResource(ResourceLocation location) {
        try {
            Optional<Resource> optional = Minecraft.getInstance().getResourceManager().getResource(location);
            if (optional.isEmpty()) return null;
            try (InputStreamReader reader = new InputStreamReader(optional.get().open(), StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                return parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
            }
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    private static List<AnimationKeyframeSampler.Keyframe> parseChannel(JsonObject bone, String name) {
        List<AnimationKeyframeSampler.Keyframe> frames = new ArrayList<>();
        if (!bone.has(name) || !bone.get(name).isJsonObject()) return frames;
        JsonObject keys = bone.getAsJsonObject(name);
        for (Map.Entry<String, JsonElement> key : keys.entrySet()) {
            try {
                float time = Float.parseFloat(key.getKey());
                if (!key.getValue().isJsonArray()) continue;
                JsonArray vector = key.getValue().getAsJsonArray();
                if (vector.size() < 3) continue;
                frames.add(new AnimationKeyframeSampler.Keyframe(time,
                        vector.get(0).getAsFloat(), vector.get(1).getAsFloat(), vector.get(2).getAsFloat()));
            } catch (RuntimeException ignored) {
                // This player deliberately accepts only fixed numeric xyz keyframes.
            }
        }
        frames.sort(java.util.Comparator.comparingDouble(AnimationKeyframeSampler.Keyframe::time));
        return frames;
    }

    private static float number(JsonObject object, String key, float fallback) {
        try { return object.has(key) ? object.get(key).getAsFloat() : fallback; }
        catch (RuntimeException exception) { return fallback; }
    }

    private record AnimationClip(float length, boolean loop, Map<String, BoneAnimation> bones) {}
    private record BoneAnimation(List<AnimationKeyframeSampler.Keyframe> rotation,
                                 List<AnimationKeyframeSampler.Keyframe> position,
                                 List<AnimationKeyframeSampler.Keyframe> scale) {}
}
