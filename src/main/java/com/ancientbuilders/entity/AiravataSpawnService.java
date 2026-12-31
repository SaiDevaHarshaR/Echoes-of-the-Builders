package com.ancientbuilders.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;

/** Creates exactly one persistent Airavata beside the Indra who was just encountered. */
public final class AiravataSpawnService {
    private AiravataSpawnService() {}

    public static boolean spawnForIndra(BuilderEntity indra) {
        if (!(indra.level() instanceof ServerLevel level)) return false;
        for (AiravataEntity existing : level.getEntitiesOfClass(AiravataEntity.class,
                indra.getBoundingBox().inflate(160.0D), e -> e.isAlive()
                        && indra.getUUID().equals(e.getIndraOwner()))) {
            return true;
        }
        AiravataEntity airavata = ModEntityTypes.AIRAVATA.get().create(level);
        if (airavata == null) return false;
        airavata.setIndraOwner(indra.getUUID());
        airavata.moveTo(indra.getX() + 3.0D, indra.getY() + 2.0D, indra.getZ() + 2.0D,
                indra.getYRot() + 90.0F, 0.0F);
        airavata.setPersistenceRequired();
        if (!level.addFreshEntity(airavata)) {
            airavata.discard();
            return false;
        }
        // The only permitted passenger is this exact Indra entity; players and all other mobs fail the check.
        indra.startRiding(airavata, true);
        return true;
    }
}
