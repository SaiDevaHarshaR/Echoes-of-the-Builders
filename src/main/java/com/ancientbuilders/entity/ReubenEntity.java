package com.ancientbuilders.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.UUID;

/** Jesse's persistent pig companion. Reuben remains a pig entity, not a humanoid Builder skin. */
public final class ReubenEntity extends Pig {
    private static final String JESSE_OWNER_KEY = "JesseOwner";
    private UUID jesseOwnerId;

    public ReubenEntity(EntityType<? extends Pig> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Pig.createAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new FollowJesseGoal(this));
    }

    public void setJesseOwner(UUID ownerId) {
        this.jesseOwnerId = ownerId;
        setPersistenceRequired();
    }

    public UUID getJesseOwner() { return jesseOwnerId; }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (jesseOwnerId != null) tag.putUUID(JESSE_OWNER_KEY, jesseOwnerId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        jesseOwnerId = tag.hasUUID(JESSE_OWNER_KEY) ? tag.getUUID(JESSE_OWNER_KEY) : null;
        setPersistenceRequired();
    }

    private static final class FollowJesseGoal extends Goal {
        private final ReubenEntity reuben;
        private final PathNavigation navigation;
        private BuilderEntity jesse;

        private FollowJesseGoal(ReubenEntity reuben) {
            this.reuben = reuben;
            this.navigation = reuben.getNavigation();
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!(reuben.level() instanceof ServerLevel level) || reuben.jesseOwnerId == null) return false;
            var owner = level.getEntity(reuben.jesseOwnerId);
            if (!(owner instanceof BuilderEntity builder) || !builder.isAlive()
                    || builder.getSpecialCharacter() != com.ancientbuilders.simulation.SpecialBuilderCharacter.JESSE) return false;
            jesse = builder;
            return reuben.distanceToSqr(jesse) > 4.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return jesse != null && jesse.isAlive() && !navigation.isDone()
                    && reuben.distanceToSqr(jesse) > 4.0D && reuben.distanceToSqr(jesse) < 48.0D * 48.0D;
        }

        @Override
        public void start() {
            navigation.moveTo(jesse, 1.12D);
        }

        @Override
        public void tick() {
            if (jesse == null) return;
            reuben.getLookControl().setLookAt(jesse, 20.0F, 20.0F);
            if (reuben.tickCount % 20 == 0) navigation.moveTo(jesse, 1.12D);
        }

        @Override
        public void stop() {
            navigation.stop();
            jesse = null;
        }
    }
}
