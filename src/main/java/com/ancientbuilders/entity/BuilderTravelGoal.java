package com.ancientbuilders.entity;

import com.ancientbuilders.simulation.BuilderActivity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Deterministic local exploration and travel excursions, bounded around a Builder's home. */
public final class BuilderTravelGoal extends Goal {
    private final BuilderEntity builder;
    private BlockPos destination;
    private int repathTicks;

    public BuilderTravelGoal(BuilderEntity builder) {
        this.builder = builder;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        BuilderActivity activity = builder.getCurrentActivity();
        return activity == BuilderActivity.EXPLORE || activity == BuilderActivity.TRAVEL;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() && destination != null && !builder.getNavigation().isDone();
    }

    @Override
    public void start() {
        chooseDestination();
        repathTicks = 0;
        navigate();
    }

    @Override
    public void tick() {
        if (--repathTicks <= 0) {
            repathTicks = 80;
            if (destination == null || builder.distanceToSqr(destination.getCenter()) < 9.0D) {
                chooseDestination();
            }
            navigate();
        }
    }

    @Override
    public void stop() {
        builder.getNavigation().stop();
        destination = null;
    }

    private void chooseDestination() {
        BlockPos home = builder.getHomePosition();
        long day = Math.floorDiv(builder.level().getDayTime(), 24_000L);
        long mixed = builder.getUUID().getMostSignificantBits()
                ^ Long.rotateLeft(builder.getUUID().getLeastSignificantBits(), 11)
                ^ (day * 0x9E3779B97F4A7C15L) ^ builder.tickCount;
        int radius = builder.getCurrentActivity() == BuilderActivity.EXPLORE ? 22 : 36;
        int dx = (int) Math.floorMod(mixed, radius * 2L + 1L) - radius;
        int dz = (int) Math.floorMod(Long.rotateLeft(mixed, 23), radius * 2L + 1L) - radius;
        BlockPos candidate = home.offset(dx, 0, dz);
        if (builder.level().hasChunkAt(candidate)) {
            destination = builder.level().getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    candidate);
        } else {
            destination = home;
        }
    }

    private void navigate() {
        if (destination != null) {
            builder.getNavigation().moveTo(destination.getX() + 0.5D,
                    destination.getY(), destination.getZ() + 0.5D, 0.85D);
        }
    }
}
