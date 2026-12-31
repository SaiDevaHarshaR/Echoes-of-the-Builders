package com.ancientbuilders.entity;

import com.ancientbuilders.simulation.BuilderOccupation;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.tags.BlockTags;

import java.util.EnumSet;
import java.util.Locale;

/** Moves each Builder to a believable occupation-specific work area near its home anchor. */
public final class BuilderWorkGoal extends Goal {
    private final BuilderEntity builder;
    private BlockPos workTarget;
    private int recalcCooldown;
    private int workActionCooldown;
    private long lastReservationRenewal;
    private static final long RESERVATION_RENEWAL_TICKS = 40L;

    public BuilderWorkGoal(BuilderEntity builder) {
        this.builder = builder;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return builder.getCurrentActivity() == com.ancientbuilders.simulation.BuilderActivity.WORK;
    }

    @Override
    public boolean canContinueToUse() {
        return builder.getCurrentActivity() == com.ancientbuilders.simulation.BuilderActivity.WORK
                && builder.isAlive();
    }

    @Override
    public void start() {
        WorksiteReservationRegistry.beginSession(builder.level().getServer());
        recalcCooldown = 0;
        workActionCooldown = 20;
        findWorkTarget();
        moveToTarget();
    }

    @Override
    public void tick() {
        WorksiteReservationRegistry.beginSession(builder.level().getServer());
        long now = builder.level().getGameTime();
        if (workTarget != null && now - lastReservationRenewal >= RESERVATION_RENEWAL_TICKS) {
            if (!claimTarget(workTarget, now)) {
                workTarget = null;
                findWorkTarget();
            }
        }
        if (--recalcCooldown <= 0) {
            recalcCooldown = 80;
            if (workTarget == null || !builder.level().hasChunkAt(workTarget)
                    || (builder.getOccupation() != BuilderOccupation.SCOUT
                    && !isWorkSite(builder.getOccupation(), workTarget))
                    || (builder.getOccupation() == BuilderOccupation.GROWER && !hasMatureCropAt(workTarget)
                    && !builder.level().getBlockState(workTarget).is(Blocks.COMPOSTER))
                    || (builder.getOccupation() == BuilderOccupation.HERBALIST && !hasMatureHerbAt(workTarget)
                    && !builder.level().getBlockState(workTarget).is(Blocks.COMPOSTER))) {
                releaseTarget();
                findWorkTarget();
            }
            moveToTarget();
        }
        if (workTarget != null && builder.distanceToSqr(workTarget.getCenter()) <= 16.0D) {
            builder.getNavigation().stop();
            builder.getLookControl().setLookAt(workTarget.getX() + 0.5D,
                    workTarget.getY() + 0.5D, workTarget.getZ() + 0.5D);
            performOccupationWork();
        }
    }

    @Override
    public void stop() {
        builder.getNavigation().stop();
        releaseTarget();
        workTarget = null;
    }

    private void findWorkTarget() {
        BlockPos home = builder.getHomePosition();
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        BuilderOccupation occupation = builder.getOccupation();
        for (BlockPos candidate : BlockPos.betweenClosed(
                home.offset(-8, -1, -8), home.offset(8, 2, 8))) {
            // Never probe a neighbouring chunk just to look for a workplace. Builders only
            // interact with the naturally loaded area around them.
            if (!builder.level().hasChunkAt(candidate) || !isWorkSite(occupation, candidate)) continue;
            String dimension = builder.level().dimension().location().toString();
            if (!WorksiteReservationRegistry.isAvailable(dimension, candidate.asLong(),
                    builder.getUUID(), builder.level().getGameTime())) continue;
            double score = candidate.distSqr(builder.blockPosition());
            // Ready producer sites outrank idle workstations, while reservations prevent crowding.
            if (occupation == BuilderOccupation.GROWER && hasMatureCropAt(candidate)) score -= 1_024.0D;
            if (occupation == BuilderOccupation.HERBALIST && hasMatureHerbAt(candidate)) score -= 1_024.0D;
            if (score < bestScore) {
                bestScore = score;
                best = candidate.immutable();
            }
        }
        if (best != null && claimTarget(best, builder.level().getGameTime())) {
            workTarget = best;
        } else {
            // A stable fallback work area; no blocks are placed, broken or modified.
            int angle = Math.floorMod(builder.getUUID().hashCode(), 8);
            int[][] directions = {{8, 0}, {6, 6}, {0, 8}, {-6, 6},
                    {-8, 0}, {-6, -6}, {0, -8}, {6, -6}};
            BlockPos fallback = home.offset(directions[angle][0], 0, directions[angle][1]);
            if (builder.level().hasChunkAt(fallback) && claimTarget(fallback, builder.level().getGameTime())) {
                workTarget = fallback;
            } else {
                workTarget = builder.blockPosition().immutable();
            }
        }
    }

    private boolean claimTarget(BlockPos pos, long now) {
        if (pos == null) return false;
        boolean claimed = WorksiteReservationRegistry.claim(
                builder.level().dimension().location().toString(), pos.asLong(), builder.getUUID(), now);
        if (claimed) lastReservationRenewal = now;
        return claimed;
    }

    private void releaseTarget() {
        if (workTarget != null) {
            WorksiteReservationRegistry.release(builder.level().dimension().location().toString(),
                    workTarget.asLong(), builder.getUUID());
        }
    }

    /** Producer roles perform real vanilla harvests; other roles visibly work at their stations. */
    private void performOccupationWork() {
        if (--workActionCooldown > 0) return;
        workActionCooldown = 80;
        if (!(builder.level() instanceof ServerLevel level) || !level.hasChunkAt(workTarget)) return;

        BuilderOccupation occupation = builder.getOccupation();
        boolean mayModifyWorld = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        if (occupation == BuilderOccupation.GROWER) {
            if (!mayModifyWorld) return;
            BlockPos cropPos = workTarget.above();
            if (!level.hasChunkAt(cropPos)) return;
            var cropState = level.getBlockState(cropPos);
            if (!(cropState.getBlock() instanceof CropBlock cropBlock)
                    || !cropBlock.isMaxAge(cropState)) return;
            if (!level.setBlock(cropPos, cropBlock.getStateForAge(0), 3)) return;
            Block.dropResources(cropState, level, cropPos, null, builder, ItemStack.EMPTY);
            recordWorkEvent(level, cropPos, com.ancientbuilders.quest.QuestEventType.CROP_HARVESTED,
                    BuiltInRegistries.BLOCK.getKey(cropState.getBlock()).getPath());
            showWorkParticles(level, cropPos);
            return;
        }
        if (occupation == BuilderOccupation.HERBALIST) {
            if (!mayModifyWorld) return;
            var herbState = level.getBlockState(workTarget);
            if (!herbState.is(Blocks.SWEET_BERRY_BUSH)
                    || herbState.getValue(SweetBerryBushBlock.AGE) < 3) return;
            // Reset to age one before dropping the vanilla loot table to prevent duplicate harvests.
            if (!level.setBlock(workTarget, herbState.setValue(SweetBerryBushBlock.AGE, 1), 3)) return;
            Block.dropResources(herbState, level, workTarget, null, builder, ItemStack.EMPTY);
            recordWorkEvent(level, workTarget, com.ancientbuilders.quest.QuestEventType.HERB_GATHERED,
                    "sweet_berry_bush");
            showWorkParticles(level, workTarget);
            return;
        }
        performStationWork(level, workTarget, occupation);
    }

    /** A visible, non-destructive work cycle for occupations that do not harvest blocks. */
    private void performStationWork(ServerLevel level, BlockPos pos, BuilderOccupation occupation) {
        if (occupation != BuilderOccupation.SCOUT && !isWorkSite(occupation, pos)) return;
        var particle = switch (occupation) {
            case CRAFTSPERSON, STONEWORKER, SENTINEL -> ParticleTypes.CRIT;
            case SCHOLAR, ARCHIVIST, CARTOGRAPHER, SCRIBE, RELIC_KEEPER -> ParticleTypes.ENCHANT;
            case CARETAKER, ENVOY, TRADER -> ParticleTypes.HAPPY_VILLAGER;
            case WEAVER -> ParticleTypes.CLOUD;
            case ASTRONOMER, SCOUT -> ParticleTypes.END_ROD;
            case GROWER, HERBALIST -> ParticleTypes.HAPPY_VILLAGER;
        };
        builder.swing(InteractionHand.MAIN_HAND, true);
        level.sendParticles(particle, pos.getX() + 0.5D, pos.getY() + 0.85D, pos.getZ() + 0.5D,
                3, 0.16D, 0.10D, 0.16D, 0.01D);
        com.ancientbuilders.civilization.ResidentProductionService.tryProduce(
                builder, occupation.name().toLowerCase(Locale.ROOT), pos);
        recordOccupationOrder(level, pos, occupation.name().toLowerCase(Locale.ROOT));
    }

    /** One witnessed work-order milestone per Builder, occupation and in-game day. */
    private void recordOccupationOrder(ServerLevel level, BlockPos pos, String occupation) {
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        String key = builder.getUUID().toString();
        CompoundTag record = data.get("builder_work_orders", key).orElseGet(CompoundTag::new);
        long day = Math.max(0L, level.getDayTime() / 24_000L);
        String dayKey = "questDay_" + occupation;
        if (record.contains(dayKey) && record.getLong(dayKey) == day) return;

        record.putLong(dayKey, day);
        record.putLong("lastWorkPosition", pos.asLong());
        record.putString("lastWorkDimension", level.dimension().location().toString());
        record.putString("lastOccupation", occupation);
        record.putLong("lastWorkGameTime", level.getGameTime());
        record.putInt("totalWorkOrders", Math.min(1_000_000, record.getInt("totalWorkOrders") + 1));
        data.put("builder_work_orders", key, record);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (player.serverLevel() == level && player.blockPosition().distSqr(pos) <= 32.0D * 32.0D) {
                com.ancientbuilders.quest.QuestService.recordEvent(player,
                        com.ancientbuilders.quest.QuestEventType.WORK_ORDER_COMPLETED, occupation);
            }
        }
    }

    private void recordWorkEvent(ServerLevel level, BlockPos pos,
                                  com.ancientbuilders.quest.QuestEventType event, String target) {
        builder.swing(InteractionHand.MAIN_HAND, true);
        for (var player : level.getServer().getPlayerList().getPlayers()) {
            if (player.serverLevel() == level && player.blockPosition().distSqr(pos) <= 32.0D * 32.0D) {
                com.ancientbuilders.quest.QuestService.recordEvent(player, event, target);
            }
        }
    }

    private static void showWorkParticles(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5D, pos.getY() + 0.7D, pos.getZ() + 0.5D,
                2, 0.18D, 0.12D, 0.18D, 0.01D);
    }

    private boolean hasMatureCropAt(BlockPos soilPos) {
        if (soilPos == null || !builder.level().hasChunkAt(soilPos)) return false;
        BlockPos cropPos = soilPos.above();
        if (!builder.level().hasChunkAt(cropPos)) return false;
        var state = builder.level().getBlockState(cropPos);
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    private boolean hasMatureHerbAt(BlockPos plantPos) {
        if (plantPos == null || !builder.level().hasChunkAt(plantPos)) return false;
        var state = builder.level().getBlockState(plantPos);
        return state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) >= 3;
    }

    private boolean isWorkSite(BuilderOccupation occupation, BlockPos pos) {
        var state = builder.level().getBlockState(pos);
        return switch (occupation) {
            case CRAFTSPERSON -> state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.ANVIL)
                    || state.is(Blocks.SMITHING_TABLE) || state.is(Blocks.LOOM);
            case GROWER -> state.is(Blocks.FARMLAND) || state.is(Blocks.COMPOSTER)
                    || state.is(Blocks.CHEST) && builder.level().getBlockState(pos.below()).is(Blocks.FARMLAND);
            case SCHOLAR -> state.is(Blocks.BOOKSHELF) || state.is(Blocks.LECTERN)
                    || state.is(Blocks.ENCHANTING_TABLE) || state.is(Blocks.CRAFTING_TABLE);
            case ARCHIVIST -> state.is(Blocks.BOOKSHELF) || state.is(Blocks.LECTERN)
                    || state.is(Blocks.ENCHANTING_TABLE) || state.is(Blocks.CRAFTING_TABLE);
            case STONEWORKER -> state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.STONECUTTER)
                    || state.is(Blocks.FURNACE) || state.is(Blocks.BLAST_FURNACE);
            case SCOUT -> false;
            case CARETAKER -> state.is(BlockTags.BEDS) || state.is(Blocks.COMPOSTER)
                    || state.is(Blocks.CRAFTING_TABLE);
            case CARTOGRAPHER -> state.is(Blocks.CARTOGRAPHY_TABLE) || state.is(Blocks.LODESTONE)
                    || state.is(Blocks.CRAFTING_TABLE);
            case HERBALIST -> state.is(Blocks.COMPOSTER) || state.is(Blocks.FLOWER_POT)
                    || state.is(Blocks.FARMLAND) || state.is(Blocks.SWEET_BERRY_BUSH);
            case SENTINEL -> state.is(Blocks.ANVIL) || state.is(Blocks.IRON_BLOCK)
                    || state.is(Blocks.CRAFTING_TABLE);
            case ENVOY -> state.is(Blocks.BELL) || state.is(Blocks.LECTERN);
            case SCRIBE -> state.is(Blocks.LECTERN) || state.is(Blocks.BOOKSHELF)
                    || state.is(Blocks.CRAFTING_TABLE);
            case RELIC_KEEPER -> state.is(Blocks.ENCHANTING_TABLE) || state.is(Blocks.LODESTONE)
                    || state.is(Blocks.CRAFTING_TABLE);
            case WEAVER -> state.is(Blocks.LOOM) || state.is(Blocks.CRAFTING_TABLE);
            case ASTRONOMER -> state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.COPPER_BLOCK)
                    || state.is(Blocks.CRAFTING_TABLE);
            case TRADER -> state.is(Blocks.BARREL) || state.is(Blocks.SMOKER);
        };
    }

    private void moveToTarget() {
        if (workTarget != null && builder.distanceToSqr(workTarget.getCenter()) > 16.0D) {
            builder.getNavigation().moveTo(workTarget.getX() + 0.5D, workTarget.getY(),
                    workTarget.getZ() + 0.5D, 0.8D);
        }
    }
}
