package com.ancientbuilders.entity;

import com.ancientbuilders.simulation.BuilderActivity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;

/** Lets a Builder look toward nearby Builders during its social part of the day. */
public final class BuilderSocializeGoal extends LookAtPlayerGoal {
    private final BuilderEntity builder;

    public BuilderSocializeGoal(BuilderEntity builder) {
        super(builder, BuilderEntity.class, 8.0F);
        this.builder = builder;
    }

    @Override
    public boolean canUse() {
        return builder.getCurrentActivity() == BuilderActivity.SOCIALIZE && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return builder.getCurrentActivity() == BuilderActivity.SOCIALIZE && super.canContinueToUse();
    }
}
