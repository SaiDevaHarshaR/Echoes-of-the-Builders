package com.ancientbuilders.entity;

import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Indra's four-tusked white flying elephant. Only its exact owning Indra may ride it. */
public final class AiravataEntity extends PathfinderMob {
    private static final String OWNER_KEY = "IndraOwner";
    private UUID ownerId;

    public AiravataEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2048.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.FLYING_SPEED, 0.55D)
                .add(Attributes.FOLLOW_RANGE, 128.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public void setIndraOwner(UUID ownerId) {
        this.ownerId = ownerId;
        setPersistenceRequired();
    }

    public UUID getIndraOwner() { return ownerId; }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof BuilderEntity builder
                && builder.getSpecialCharacter() == SpecialBuilderCharacter.INDRA
                && ownerId != null && ownerId.equals(builder.getUUID());
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        if (level().isClientSide || !(level() instanceof ServerLevel serverLevel)
                || ownerId == null || !isAlive() || tickCount % 10 != 0) return;

        Entity owner = serverLevel.getEntity(ownerId);
        if (!(owner instanceof BuilderEntity indra) || !indra.isAlive()
                || indra.getSpecialCharacter() != SpecialBuilderCharacter.INDRA) return;

        // Hover close to Indra; this is intentionally a follower, not a combat mount AI.
        Vec3 target = indra.position().add(0.0D, 2.2D, 0.0D);
        Vec3 delta = target.subtract(position());
        double distance = delta.length();
        if (distance > 2.8D) {
            Vec3 acceleration = delta.normalize().scale(Math.min(0.12D, 0.018D + distance * 0.0015D));
            setDeltaMovement(getDeltaMovement().scale(0.72D).add(acceleration));
        } else {
            setDeltaMovement(getDeltaMovement().scale(0.55D));
            setDeltaMovement(getDeltaMovement().add(0.0D,
                    Math.sin((tickCount + getId()) * 0.08D) * 0.012D, 0.0D));
        }
        if (distance > 0.1D) {
            setYRot((float) (Math.atan2(delta.z, delta.x) * (180.0D / Math.PI)) - 90.0F);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID(OWNER_KEY, ownerId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ownerId = tag.hasUUID(OWNER_KEY) ? tag.getUUID(OWNER_KEY) : null;
        setPersistenceRequired();
        setNoGravity(true);
    }
}
