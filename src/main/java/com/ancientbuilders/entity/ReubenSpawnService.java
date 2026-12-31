package com.ancientbuilders.entity;

import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.phys.AABB;

/** Spawns one Reuben companion for a Jesse actor in the same loaded region. */
public final class ReubenSpawnService {
    private ReubenSpawnService() {}

    public static void spawnForJesse(BuilderEntity jesse) {
        if (jesse == null || !jesse.isAlive() || jesse.getSpecialCharacter() != SpecialBuilderCharacter.JESSE
                || !(jesse.level() instanceof ServerLevel level)) return;
        boolean alreadyPresent = level.getEntitiesOfClass(ReubenEntity.class,
                        new AABB(jesse.blockPosition()).inflate(160.0D), pig -> jesse.getUUID().equals(pig.getJesseOwner()))
                .stream().findAny().isPresent();
        if (alreadyPresent) return;

        EntityType<ReubenEntity> type = com.ancientbuilders.entity.ModEntityTypes.REUBEN.get();
        ReubenEntity reuben = type.create(level);
        if (reuben == null) return;
        reuben.setJesseOwner(jesse.getUUID());
        reuben.setPersistenceRequired();
        reuben.setCustomName(net.minecraft.network.chat.Component.literal("Reuben"));
        reuben.setCustomNameVisible(true);
        reuben.moveTo(jesse.getX() + 1.5D, jesse.getY(), jesse.getZ() + 1.5D,
                jesse.getYRot(), 0.0F);
        if (!level.noCollision(reuben) || !level.addFreshEntity(reuben)) reuben.discard();
    }
}
