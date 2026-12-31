package com.ancientbuilders.entity;

import com.ancientbuilders.simulation.BuilderAlignment;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** Materialises Jesse's four Season 1 companions as distinct persistent characters. */
public final class StoryModeGroupSpawnService {
    private static final SpecialBuilderCharacter[] COMPANIONS = {
            SpecialBuilderCharacter.PETRA,
            SpecialBuilderCharacter.OLIVIA,
            SpecialBuilderCharacter.AXEL,
            SpecialBuilderCharacter.LUKAS
    };

    private StoryModeGroupSpawnService() {}

    public static void spawnForJesse(BuilderEntity jesse) {
        if (jesse == null || !jesse.isAlive()
                || jesse.getSpecialCharacter() != SpecialBuilderCharacter.JESSE
                || !(jesse.level() instanceof ServerLevel level)) return;

        AABB search = new AABB(jesse.blockPosition()).inflate(128.0D, 48.0D, 128.0D);
        for (SpecialBuilderCharacter character : COMPANIONS) {
            boolean exists = !level.getEntitiesOfClass(BuilderEntity.class, search,
                    entity -> entity.isAlive() && entity.getSpecialCharacter() == character
                            && jesse.getUUID().equals(entity.getStoryModeLeaderId())).isEmpty();
            if (exists) continue;
            spawnCompanion(level, jesse, character);
        }
    }

    private static void spawnCompanion(ServerLevel level, BuilderEntity jesse,
                                       SpecialBuilderCharacter character) {
        BuilderEntity companion = ModEntityTypes.ANCIENT_BUILDER.get().create(level);
        if (companion == null) return;
        companion.setSpecialCharacter(character, BuilderAlignment.GOOD);
        companion.setStoryModeLeader(jesse.getUUID());
        companion.setPersistenceRequired();

        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = jesse.getRandom().nextDouble() * Math.PI * 2.0D;
            int distance = 4 + jesse.getRandom().nextInt(5);
            int x = jesse.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = jesse.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos safe = findSafePosition(level, x, jesse.blockPosition().getY(), z);
            if (safe == null) continue;
            companion.moveTo(x + 0.5D, safe.getY(), z + 0.5D, jesse.getYRot(), 0.0F);
            if (!level.getWorldBorder().isWithinBounds(safe) || !level.noCollision(companion)) continue;
            if (level.addFreshEntity(companion)) return;
        }
        companion.discard();
    }

    private static BlockPos findSafePosition(ServerLevel level, int x, int originY, int z) {
        for (int offset : new int[]{0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5}) {
            int y = originY + offset;
            if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight() - 2) continue;
            BlockPos feet = new BlockPos(x, y, z);
            if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) continue;
            if (!level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) continue;
            if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.above()).isEmpty()) continue;
            if (!level.getBlockState(feet.below()).blocksMotion()) continue;
            return feet;
        }
        return null;
    }
}
