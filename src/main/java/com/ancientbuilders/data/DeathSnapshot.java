package com.ancientbuilders.data;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public record DeathSnapshot(ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch) {
}
