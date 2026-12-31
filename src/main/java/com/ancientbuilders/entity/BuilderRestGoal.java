package com.ancientbuilders.entity;

import com.ancientbuilders.simulation.BuilderActivity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Returns a Builder to its saved home anchor before resting or sheltering. */
public final class BuilderRestGoal extends Goal {
    private final BuilderEntity builder;
    private int recalcCooldown;

    public BuilderRestGoal(BuilderEntity builder) {
        this.builder = builder;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return isRestingOrSheltering() && awayFromHome();
    }

    @Override
    public boolean canContinueToUse() {
        return isRestingOrSheltering() && awayFromHome() && !builder.getNavigation().isDone();
    }

    private boolean awayFromHome() {
        return builder.distanceToSqr(builder.getHomePosition().getCenter()) > 9.0D;
    }

    private boolean isRestingOrSheltering() {
        return builder.getCurrentActivity() == BuilderActivity.REST
                || builder.getCurrentActivity() == BuilderActivity.SEEK_SHELTER;
    }

    @Override
    public void start() {
        recalcCooldown = 0;
        moveHome();
    }

    @Override
    public void tick() {
        if (--recalcCooldown <= 0) {
            recalcCooldown = 40;
            if (builder.distanceToSqr(builder.getHomePosition().getCenter()) > 9.0D) moveHome();
            else builder.getNavigation().stop();
        }
    }

    private void moveHome() {
        BlockPos home = builder.getHomePosition();
        if (builder.distanceToSqr(home.getCenter()) > 9.0D) {
            builder.getNavigation().moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, 0.9D);
        } else {
            builder.getNavigation().stop();
        }
    }
}
