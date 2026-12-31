package com.ancientbuilders.society;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.data.model.RelationshipRecord;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.simulation.BuilderActivity;
import com.ancientbuilders.simulation.BuilderOccupation;
import com.ancientbuilders.worldgen.ModBlocks;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Event-driven civilization systems. All world changes are server-authoritative and bounded. */
public final class LivingSocietyService {
    private static final Map<UUID, ObservationSession> OBSERVERS = new ConcurrentHashMap<>();

    private LivingSocietyService() {}

    public static void tickBuilder(BuilderEntity builder) {
        if (!(builder.level() instanceof ServerLevel level) || !builder.isAlive()) return;
        long tick = level.getServer().getTickCount();
        LivingSocietyData society = LivingSocietyData.get(level.getServer());
        BuilderWorldData memories = BuilderWorldData.get(level.getServer());

        updateCampLifecycle(level, society, tick);
        updateTemporaryCamp(builder, level, society, tick);
        updateSignatureProject(builder, level, society, tick);
        updateTemporaryMarks(builder, level, society, tick);
        updateSocialNetwork(builder, level, memories, tick);
        updateBuilderObservation(builder, level, memories, tick);
        updateMeetings(builder, level, society, tick);
        updateMissingStatus(builder, level, society, tick);
        updateAmbientEvent(builder, level, tick);
        maybeWriteJournal(builder, level, society, memories, tick);
        updatePrivateLanguage(builder, level, society, tick);
        updateTrails(builder, level, society, memories, tick);
    }

    private static void updateTemporaryCamp(BuilderEntity builder, ServerLevel level,
                                            LivingSocietyData society, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 1_200)) return;
        List<BuilderEntity> group = level.getEntitiesOfClass(BuilderEntity.class,
                builder.getBoundingBox().inflate(SocietyTuning.CAMP_RADIUS), other -> other.isAlive()
                        && !other.isSpecialBuilder());
        if (!SocietyRules.shouldFormCamp(group.size())) return;

        BlockPos anchor = group.stream().map(BuilderEntity::getHomePosition)
                .min(Comparator.comparingLong(pos -> pos.distSqr(builder.blockPosition())))
                .orElse(builder.blockPosition());
        String campKey = level.dimension().location() + "|" + anchor.getX() + "|" + anchor.getZ();
        CompoundTag camp = society.get(SocietyKeys.CAMP, campKey).orElseGet(CompoundTag::new);
        boolean fresh = !camp.contains("created");
        camp.putString("dimension", level.dimension().location().toString());
        camp.putInt("x", anchor.getX()); camp.putInt("y", anchor.getY()); camp.putInt("z", anchor.getZ());
        camp.putInt("population", group.size());
        camp.putInt("growth", Math.min(100, camp.getInt("growth") + 1));
        camp.putLong("created", fresh ? tick : camp.getLong("created"));
        camp.putLong("lastActive", tick);
        camp.putString("status", camp.getInt("growth") >= 12 ? "established" : "growing");
        society.put(SocietyKeys.CAMP, campKey, camp);
        // Every tenth growth step may leave a small carved record beside the camp.
        int carvingStage = camp.getInt("carvingStage");
        int nextCarvingStage = camp.getInt("growth") / 10;
        if (nextCarvingStage > carvingStage) {
            BlockPos carving = anchor.offset(0, 0, -3);
            if (level.hasChunkAt(carving) && level.getBlockState(carving).isAir()
                    && level.getBlockState(carving.below()).isSolid()) {
                level.setBlockAndUpdate(carving, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                camp.putInt("carvingStage", nextCarvingStage);
                society.put(SocietyKeys.CAMP, campKey, camp);
                memories.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "camp_carving",
                        "Our camp added a carved mark to remember something important.", tick, 24));
            }
        }

        // A camp is represented by a small, non-destructive campsite: only replace air blocks.
        BlockPos firePos = anchor.offset(2, 0, 2);
        if (level.hasChunkAt(firePos) && level.getBlockState(firePos).isAir()
                && level.getBlockState(firePos.below()).isSolid()) {
            level.setBlockAndUpdate(firePos, Blocks.CAMPFIRE.defaultBlockState());
        }
        BlockPos marker = anchor.offset(-2, 0, 2);
        if (level.hasChunkAt(marker) && level.getBlockState(marker).isAir()
                && level.getBlockState(marker.below()).isSolid()) {
            level.setBlockAndUpdate(marker, Blocks.OAK_FENCE.defaultBlockState());
        }
        if (fresh) {
            for (BuilderEntity resident : group) {
                memories.addMemory(BuilderMemoryRecord.create(resident.getUUID(), "camp_formed",
                        "Our group established a temporary camp near our home area.", tick, 25));
            }
            memories.appendJournalEntry(AdventureJournalEntry.create("society", "camp_formed",
                    "A temporary Builder camp has appeared.", level.dimension().location().toString(), tick));
            for (ServerPlayer observer : level.players()) {
                if (observer.distanceToSqr(anchor.getCenter()) <= 48.0D * 48.0D) {
                    QuestService.recordEvent(observer, QuestEventType.CAMP_FORMED, "*");
                }
            }
        }
    }

    private static void updateSignatureProject(BuilderEntity builder, ServerLevel level,
                                               LivingSocietyData society, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 24_000)) return;
        String key = builder.getUUID().toString();
        CompoundTag project = society.get(SocietyKeys.PROJECT, key).orElseGet(CompoundTag::new);
        if (!project.contains("goal")) {
            String goal = switch (builder.getOccupation()) {
                case CRAFTSPERSON -> "artisan_workshop";
                case GROWER -> "garden_sanctuary";
                case SCHOLAR -> "record_house";
                case STONEWORKER -> "stone_observatory";
                case SCOUT -> "trail_shelter";
                case CARETAKER -> "hearth_house";
                case ARCHIVIST -> "archive_annex";
                case CARTOGRAPHER -> "map_gallery";
                case HERBALIST -> "herbarium";
                case SENTINEL -> "watch_post";
                case ENVOY -> "meeting_pavilion";
                case SCRIBE -> "scriptorium";
                case RELIC_KEEPER -> "reliquary";
                case WEAVER -> "loom_hall";
                case ASTRONOMER -> "star_observatory";
                case TRADER -> "market_stall";
            };
            project.putString("goal", goal);
            project.putInt("progress", 0);
            project.putInt("required", 8 + Math.floorMod(builder.getUUID().hashCode(), 5));
            project.putBoolean("complete", false);
        }
        if (project.getBoolean("complete")) return;
        if (builder.getCurrentActivity() == BuilderActivity.WORK || builder.getCurrentActivity() == BuilderActivity.REST) {
            project.putInt("progress", Math.min(project.getInt("required"), project.getInt("progress") + 1));
        }
        project.putLong("lastProgress", tick);
        if (project.getInt("progress") >= project.getInt("required")) {
            BlockPos site = builder.getHomePosition().offset(3, 0, 0);
            if (level.hasChunkAt(site) && level.getBlockState(site).isAir()
                    && level.getBlockState(site.below()).isSolid()) {
                BlockState structure = switch (builder.getOccupation()) {
                    case CRAFTSPERSON -> Blocks.CRAFTING_TABLE.defaultBlockState();
                    case GROWER, HERBALIST -> Blocks.COMPOSTER.defaultBlockState();
                    case SCHOLAR, ARCHIVIST, SCRIBE -> Blocks.LECTERN.defaultBlockState();
                    case STONEWORKER -> Blocks.STONECUTTER.defaultBlockState();
                    case SCOUT -> Blocks.LODESTONE.defaultBlockState();
                    case CARETAKER -> Blocks.BARREL.defaultBlockState();
                    case CARTOGRAPHER -> Blocks.CARTOGRAPHY_TABLE.defaultBlockState();
                    case SENTINEL -> Blocks.ANVIL.defaultBlockState();
                    case ENVOY -> Blocks.BELL.defaultBlockState();
                    case RELIC_KEEPER -> Blocks.ENCHANTING_TABLE.defaultBlockState();
                    case WEAVER -> Blocks.LOOM.defaultBlockState();
                    case ASTRONOMER -> Blocks.AMETHYST_BLOCK.defaultBlockState();
                    case TRADER -> Blocks.BARREL.defaultBlockState();
                };
                level.setBlockAndUpdate(site, structure);
                BlockPos sideA = site.east();
                BlockPos sideB = site.west();
                if (level.hasChunkAt(sideA) && level.getBlockState(sideA).isAir()
                        && level.getBlockState(sideA.below()).isSolid()) {
                    level.setBlockAndUpdate(sideA,
                            (builder.getOccupation() == BuilderOccupation.GROWER
                                    || builder.getOccupation() == BuilderOccupation.HERBALIST)
                                    ? Blocks.FLOWER_POT.defaultBlockState() : Blocks.BARREL.defaultBlockState());
                }
                if (level.hasChunkAt(sideB) && level.getBlockState(sideB).isAir()
                        && level.getBlockState(sideB.below()).isSolid()) {
                    level.setBlockAndUpdate(sideB,
                            (builder.getOccupation() == BuilderOccupation.SCHOLAR
                                    || builder.getOccupation() == BuilderOccupation.ARCHIVIST
                                    || builder.getOccupation() == BuilderOccupation.SCRIBE)
                                    ? Blocks.BOOKSHELF.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                }
                project.putBoolean("complete", true);
                project.putInt("x", site.getX()); project.putInt("y", site.getY()); project.putInt("z", site.getZ());
                BuilderWorldData.get(level.getServer()).addMemory(BuilderMemoryRecord.create(
                        builder.getUUID(), "signature_structure", "I completed my signature place: "
                                + project.getString("goal") + ".", tick, 55));
            }
        }
        society.put(SocietyKeys.PROJECT, key, project);
    }

    private static void updateSocialNetwork(BuilderEntity builder, ServerLevel level,
                                            BuilderWorldData data, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 1_200)) return;
        List<BuilderEntity> peers = level.getEntitiesOfClass(BuilderEntity.class,
                builder.getBoundingBox().inflate(12.0D), other -> other != builder && other.isAlive());
        if (peers.isEmpty()) return;
        BuilderEntity other = peers.get(Math.floorMod(builder.getUUID().hashCode() + (int) (tick / 1_200), peers.size()));
        boolean family = builder.getHouseholdId() != null && builder.getHouseholdId().equals(other.getHouseholdId());
        boolean mentorPair = Math.abs(builder.getAgeDays() - other.getAgeDays()) >= 45
                && Math.min(builder.getAgeDays(), other.getAgeDays()) < 25;
        LivingSocietyData society = LivingSocietyData.get(level.getServer());
        if (mentorPair) {
            String mentorKey = builder.getUUID().compareTo(other.getUUID()) < 0
                    ? builder.getUUID() + "|" + other.getUUID() : other.getUUID() + "|" + builder.getUUID();
            CompoundTag mentorship = society.get("mentorship", mentorKey).orElse(null);
            if (mentorship == null) {
                mentorship = new CompoundTag();
                mentorship.putLong("started", tick);
                mentorship.putLong("expires", tick + 14L * 24_000L);
                mentorship.putString("mentor", builder.getAgeDays() >= other.getAgeDays()
                        ? builder.getUUID().toString() : other.getUUID().toString());
                society.put("mentorship", mentorKey, mentorship);
            } else if (tick >= mentorship.getLong("expires")) {
                society.remove("mentorship", mentorKey);
                data.adjustRelationship(builder.getUUID(), other.getUUID(), 0, 0, "acquaintance", tick);
                mentorPair = false;
            }
        }
        int similarity = 100 - (Math.abs(builder.getPersonality().sociability() - other.getPersonality().sociability())
                + Math.abs(builder.getPersonality().curiosity() - other.getPersonality().curiosity())
                + Math.abs(builder.getPersonality().caution() - other.getPersonality().caution())) / 3;
        int delta = family ? 2 : similarity > 70 ? 2 : similarity < 25 ? -1 : 1;
        String type = family ? familyRole(builder, other)
                : mentorPair ? "mentor_apprentice" : similarity > 70 ? "ally" : similarity < 25 ? "rival" : "acquaintance";
        data.adjustRelationship(builder.getUUID(), other.getUUID(), delta, family || mentorPair ? 2 : 1, type, tick);

        if (builder.level().getBlockState(builder.blockPosition().offset(0, 0, 2)).is(ModBlocks.BUILDER_TRAIL_MARKER.get())
                || builder.level().getBlockState(other.blockPosition().offset(0, 0, 2)).is(ModBlocks.BUILDER_TRAIL_MARKER.get())) {
            data.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "world_mark_seen",
                    "I noticed a temporary symbol left by another Builder.", tick, 12));
        }

        if (similarity < 25 && builder.getRandom().nextFloat() < 0.08F) {
            data.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "argument",
                    "I argued with another Builder about a disagreement.", tick, 18));
            data.addMemory(BuilderMemoryRecord.create(other.getUUID(), "argument",
                    "I argued with another Builder about a disagreement.", tick, 18));
            ServerPlayer witness = level.getNearestPlayer(builder, 12.0D);
            if (witness != null) {
                witness.sendSystemMessage(Component.literal(
                        builder.getProfileLabel() + " and " + other.getProfileLabel() + " are arguing nearby."));
                QuestService.recordEvent(witness, QuestEventType.RIVALRY_WITNESSED, "*");
            }
        }

        // Slow reputation propagation: opinions travel through conversations, never instantaneously.
        for (ServerPlayer player : level.players()) {
            RelationshipRecord known = data.relationship(builder.getUUID(), player.getUUID()).orElse(null);
            if (known == null || Math.floorMod(tick / 1_200L + builder.getUUID().hashCode(), 4L) != 0L) continue;
            int rumor = Integer.compare(known.affinity(), 0);
            int trust = Integer.compare(known.trust(), 0);
            if (rumor != 0 || trust != 0) {
                data.adjustRelationship(other.getUUID(), player.getUUID(), rumor, trust,
                        "rumour_heard", tick);
                data.addMemory(BuilderMemoryRecord.create(other.getUUID(), "reputation_rumour",
                        "I heard another Builder's opinion about the player.", tick, 12));
            }
        }

        // Rare inter-Builder gifts can be intercepted in the world or facilitated by the player.
        if (similarity > 70 && builder.getRandom().nextFloat() < 0.025F) {
            Item gift = builder.getRandom().nextBoolean() ? Items.BREAD : Items.POPPY;
            ItemEntity drop = new ItemEntity(level, other.getX(), other.getY() + 0.7D, other.getZ(), gift.getDefaultInstance());
            drop.setPickUpDelay(20);
            level.addFreshEntity(drop);
            data.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "gifted_peer",
                    "I left a small gift for another Builder.", tick, 18));
            ServerPlayer witness = level.getNearestPlayer(drop, 10.0D);
            if (witness != null) {
                witness.sendSystemMessage(Component.literal("You notice " + builder.getProfileLabel()
                        + " leaving a small gift for " + other.getProfileLabel() + "."));
                QuestService.recordEvent(witness, QuestEventType.GIFT_EXCHANGED, "*");
            }
        }
    }

    private static void updateBuilderObservation(BuilderEntity builder, ServerLevel level,
                                                 BuilderWorldData data, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 1_200)) return;
        ServerPlayer watched = level.getEntitiesOfClass(ServerPlayer.class,
                        builder.getBoundingBox().inflate(10.0D), ServerPlayer::isAlive)
                .stream().filter(builder::hasLineOfSight)
                .min(Comparator.comparingDouble(builder::distanceToSqr)).orElse(null);
        if (watched == null) return;
        String key = builder.getUUID() + "|" + watched.getUUID();
        LivingSocietyData society = LivingSocietyData.get(level.getServer());
        if (society.hasRecent(SocietyKeys.OBSERVATION, key, tick, 24_000L)) return;
        CompoundTag observation = new CompoundTag();
        observation.putLong("tick", tick);
        observation.putString("builder", builder.getUUID().toString());
        observation.putString("player", watched.getUUID().toString());
        observation.putString("dimension", level.dimension().location().toString());
        observation.putString("note", "I watched the player go about an ordinary task nearby.");
        society.put(SocietyKeys.OBSERVATION, key, observation);
        data.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "observed_player",
                "I remember watching the player nearby. They were occupied with their own task.", tick, 14));
    }

    private static void updateMeetings(BuilderEntity builder, ServerLevel level,
                                       LivingSocietyData society, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 2_400)) return;
        List<BuilderEntity> group = level.getEntitiesOfClass(BuilderEntity.class,
                builder.getBoundingBox().inflate(9.0D), BuilderEntity::isAlive);
        if (group.size() < 4) return;
        String key = level.dimension().location() + "|" + group.stream().map(e -> e.getUUID().toString())
                .sorted().limit(4).reduce((a, b) -> a + "," + b).orElse("") + "|" + (tick / 2_400);
        if (!society.putIfAbsent(SocietyKeys.MEETING, key, meetingRecord(level, builder, group, tick))) return;
        for (BuilderEntity participant : group) {
            BuilderWorldData.get(level.getServer()).addMemory(BuilderMemoryRecord.create(
                    participant.getUUID(), "meeting", "I attended a private meeting with other Builders.", tick, 22));
        }
        ServerPlayer observer = level.getNearestPlayer(builder, 18.0D);
        if (observer != null) {
            observer.sendSystemMessage(Component.literal("You notice a small gathering of Ancient Builders. You can approach quietly or join them."));
            level.playSound(null, builder.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.AMBIENT, 0.12F, 0.7F + builder.getRandom().nextFloat() * 0.5F);
        }
    }

    private static CompoundTag meetingRecord(ServerLevel level, BuilderEntity builder,
                                             List<BuilderEntity> group, long tick) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("tick", tick);
        tag.putString("dimension", level.dimension().location().toString());
        tag.putLong("position", builder.blockPosition().asLong());
        tag.putInt("participants", group.size());
        tag.putString("host", builder.getUUID().toString());
        return tag;
    }

    private static void updateMissingStatus(BuilderEntity builder, ServerLevel level,
                                            LivingSocietyData society, long tick) {
        long day = Math.floorDiv(level.getDayTime(), 24_000L);
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 24_000)
                || Math.floorMod(builder.getUUID().hashCode() + day, 29) != 0) return;
        String key = builder.getUUID().toString();
        CompoundTag active = society.get(SocietyKeys.MISSING, key).orElse(null);
        if (active != null) {
            if (tick < active.getLong("until")) {
                builder.setInvisible(true);
                return;
            }
            builder.setInvisible(false);
            society.remove(SocietyKeys.MISSING, key);
            BuilderWorldData.get(level.getServer()).addMemory(BuilderMemoryRecord.create(
                    builder.getUUID(), "returned_from_absence", "I have returned after being away for a while.", tick, 30));
            return;
        }
        if (builder.getRandom().nextDouble() > SocietyTuning.MISSING_CHANCE_PER_DAY) return;
        CompoundTag missing = new CompoundTag();
        missing.putLong("tick", tick);
        missing.putLong("until", tick + 48_000L);
        missing.putString("dimension", level.dimension().location().toString());
        missing.putLong("lastKnownPosition", builder.blockPosition().asLong());
        missing.putString("clue", "A familiar Builder has not returned to their usual routine.");
        society.put(SocietyKeys.MISSING, key, missing);
        builder.setInvisible(true);
        BuilderWorldData.get(level.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "society", "builder_missing", "A Builder appears to be missing for a while.",
                level.dimension().location().toString(), tick));
    }

    private static void updateAmbientEvent(BuilderEntity builder, ServerLevel level, long tick) {
        if (!com.ancientbuilders.config.AncientBuildersConfig.AMBIENT_EFFECTS_ENABLED.get()) return;
        if (builder.getRandom().nextDouble() > SocietyTuning.AMBIENT_EVENT_CHANCE) return;
        ServerPlayer nearby = level.getNearestPlayer(builder, 20.0D);
        if (nearby == null) return;
        int style = Math.floorMod(builder.getUUID().hashCode(), 4);
        switch (style) {
            case 0 -> {
                level.sendParticles(ParticleTypes.END_ROD, builder.getX(), builder.getY() + 1.2D,
                        builder.getZ(), 5, 0.45D, 0.5D, 0.45D, 0.005D);
                level.playSound(null, builder.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.AMBIENT, 0.08F, 0.65F);
            }
            case 1 -> {
                level.sendParticles(ParticleTypes.SOUL, builder.getX(), builder.getY() + 1.0D,
                        builder.getZ(), 4, 0.3D, 0.5D, 0.3D, 0.002D);
                level.playSound(null, builder.blockPosition(), SoundEvents.SOUL_SAND_STEP,
                        SoundSource.AMBIENT, 0.10F, 0.8F);
            }
            case 2 -> level.sendParticles(ParticleTypes.GLOW, builder.getX(), builder.getY() + 1.0D,
                    builder.getZ(), 6, 0.7D, 0.5D, 0.7D, 0.01D);
            default -> level.sendParticles(ParticleTypes.ASH, builder.getX(), builder.getY() + 1.0D,
                    builder.getZ(), 6, 0.7D, 0.5D, 0.7D, 0.005D);
        }
    }

    private static void maybeWriteJournal(BuilderEntity builder, ServerLevel level,
                                          LivingSocietyData society, BuilderWorldData memories, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(
                builder.getUUID(), builder.tickCount, SocietyTuning.JOURNAL_INTERVAL_TICKS)) return;
        String key = builder.getUUID() + "|" + Math.floorDiv(level.getDayTime(), 24_000L);
        CompoundTag journal = new CompoundTag();
        journal.putString("builder", builder.getUUID().toString());
        journal.putLong("tick", tick);
        journal.putString("dimension", level.dimension().location().toString());
        journal.putString("mood", builder.getNeeds().mood());
        journal.putString("activity", builder.getCurrentActivity().name());
        journal.putString("text", journalLine(builder));
        society.putIfAbsent(SocietyKeys.JOURNAL, key, journal);
        memories.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "personal_journal",
                journal.getString("text"), tick, 18));
        if (builder.getOccupation() == BuilderOccupation.SCHOLAR && builder.getRandom().nextFloat() < 0.22F) {
            BuilderEntity reader = level.getEntitiesOfClass(BuilderEntity.class,
                    builder.getBoundingBox().inflate(28.0D), other -> other != builder && other.isAlive())
                    .stream().min(Comparator.comparingDouble(builder::distanceToSqr)).orElse(null);
            if (reader != null) {
                CompoundTag coded = new CompoundTag();
                coded.putLong("tick", tick);
                coded.putString("builder", builder.getUUID().toString());
                coded.putString("reader", reader.getUUID().toString());
                coded.putString("cipher", rot13("Remember the old marks; listen before speaking."));
                society.putIfAbsent("coded_note", builder.getUUID() + "|" + Math.floorDiv(level.getDayTime(), 24_000L), coded);
            }
        }
        writeStoryNote(builder, level, society, tick);
    }

    private static String journalLine(BuilderEntity builder) {
        String activity = builder.getCurrentActivity().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return switch (builder.getNeeds().mood()) {
            case "content" -> "Today I felt content. I spent time " + activity + " and thought about the people around me.";
            case "tired" -> "I am tired after another day of " + activity + ". I hope tomorrow is quieter.";
            case "hungry" -> "Hunger made it difficult to focus on " + activity + ".";
            case "low" -> "My spirits are low. I kept to " + activity + " and avoided unnecessary company.";
            default -> "Another day passed. I spent it " + activity + " and watched the world change.";
        };
    }

    private static void updatePrivateLanguage(BuilderEntity builder, ServerLevel level,
                                              LivingSocietyData society, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 2_400)
                || builder.getRandom().nextDouble() > SocietyTuning.PRIVATE_LANGUAGE_CHANCE) return;
        ServerPlayer player = level.getNearestPlayer(builder, 10.0D);
        if (player == null) return;
        String key = player.getUUID() + "|" + builder.getUUID();
        CompoundTag skill = society.get(SocietyKeys.LANGUAGE, key).orElseGet(CompoundTag::new);
        int previousProgress = skill.getInt("progress");
        int progress = Math.min(100, previousProgress + 1);
        skill.putInt("progress", progress);
        skill.putLong("tick", tick);
        society.put(SocietyKeys.LANGUAGE, key, skill);
        if (previousProgress < SocietyTuning.LANGUAGE_THRESHOLD
                && progress >= SocietyTuning.LANGUAGE_THRESHOLD) {
            QuestService.recordEvent(player, QuestEventType.LANGUAGE_LEARNED, "*");
        }
    }

    private static void updateTrails(BuilderEntity builder, ServerLevel level,
                                     LivingSocietyData society, BuilderWorldData data, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 2_400)) return;
        for (ServerPlayer player : level.players()) {
            RelationshipRecord relation = data.relationship(builder.getUUID(), player.getUUID()).orElse(null);
            if (relation == null) continue;
            boolean eligible = SocietyRules.trailUnlocked(relation.affinity());
            if (!eligible) continue;
            String key = player.getUUID() + "|" + builder.getUUID();
            if (society.get("trail", key).isPresent()) continue;
            BlockPos marker = builder.blockPosition().offset(1, 0, 1);
            if (!level.hasChunkAt(marker) || !level.getBlockState(marker).isAir()
                    || !level.getBlockState(marker.below()).isSolid()) continue;
            level.setBlockAndUpdate(marker, ModBlocks.BUILDER_TRAIL_MARKER.get().defaultBlockState());
            CompoundTag trail = new CompoundTag();
            trail.putLong("tick", tick);
            trail.putLong("position", marker.asLong());
            trail.putString("dimension", level.dimension().location().toString());
            trail.putBoolean("kind", relation.affinity() > 0);
            society.put("trail", key, trail);
        }
    }

    private static void updateCampLifecycle(ServerLevel level, LivingSocietyData society, long tick) {
        // The service is invoked by many staggered Builder updates; this runtime-only
        // marker ensures shared camp maintenance runs once per server interval.
        if (!society.tryBeginCampLifecycle(tick, 2_400L)) return;
        for (CompoundTag camp : society.list(SocietyKeys.CAMP)) {
            if (!camp.getString("dimension").equals(level.dimension().location().toString())) continue;
            if (!camp.getString("status").equals("abandoned")
                    && SocietyRules.campAbandoned(tick, camp.getLong("lastActive"))) {
                camp.putString("status", "abandoned");
                society.put(SocietyKeys.CAMP, camp.getString("dimension") + "|" + camp.getInt("x") + "|" + camp.getInt("z"), camp);
                BlockPos fire = new BlockPos(camp.getInt("x") + 2, camp.getInt("y"), camp.getInt("z") + 2);
                BlockPos marker = new BlockPos(camp.getInt("x") - 2, camp.getInt("y"), camp.getInt("z") + 2);
                if (level.hasChunkAt(fire) && level.getBlockState(fire).is(Blocks.CAMPFIRE)) level.setBlockAndUpdate(fire, Blocks.AIR.defaultBlockState());
                if (level.hasChunkAt(marker) && level.getBlockState(marker).is(Blocks.OAK_FENCE)) level.setBlockAndUpdate(marker, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void updateTemporaryMarks(BuilderEntity builder, ServerLevel level,
                                             LivingSocietyData society, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 24_000)) return;
        for (CompoundTag old : society.list(SocietyKeys.MARK)) {
            if (!old.getString("dimension").equals(level.dimension().location().toString())) continue;
            if (old.getLong("expires") <= tick) {
                BlockPos oldPos = BlockPos.of(old.getLong("position"));
                if (level.hasChunkAt(oldPos) && level.getBlockState(oldPos).is(ModBlocks.BUILDER_TRAIL_MARKER.get())) {
                    level.setBlockAndUpdate(oldPos, Blocks.AIR.defaultBlockState());
                }
                String oldKey = old.getString("builder") + "|" + old.getLong("day");
                society.remove(SocietyKeys.MARK, oldKey);
            }
            if (old.getString("builder").equals(builder.getUUID().toString())) return;
        }
        String key = builder.getUUID() + "|" + Math.floorDiv(level.getDayTime(), 24_000L);
        BlockPos mark = builder.blockPosition().offset(0, 0, 2);
        if (!level.hasChunkAt(mark) || !level.getBlockState(mark).isAir()
                || !level.getBlockState(mark.below()).isSolid()) return;
        level.setBlockAndUpdate(mark, ModBlocks.BUILDER_TRAIL_MARKER.get().defaultBlockState());
        CompoundTag record = new CompoundTag();
        record.putLong("tick", tick); record.putLong("expires", tick + 24_000L);
        record.putLong("position", mark.asLong());
        record.putString("dimension", level.dimension().location().toString());
        record.putString("builder", builder.getUUID().toString());
        record.putLong("day", Math.floorDiv(level.getDayTime(), 24_000L));
        society.put(SocietyKeys.MARK, key, record);
    }

    private static String familyRole(BuilderEntity a, BuilderEntity b) {
        int ageGap = a.getAgeDays() - b.getAgeDays();
        if (Math.abs(ageGap) < 12) return Math.floorMod(a.getUUID().hashCode() ^ b.getUUID().hashCode(), 3) == 0
                ? "spouse_or_partner" : "sibling_or_friend";
        if (Math.abs(ageGap) < 50) return ageGap > 0 ? "parent_child" : "parent_child";
        return "grandparent_grandchild";
    }

    public static void recordBuilderVisit(ServerPlayer player, BuilderEntity builder) {
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag visits = society.get("builder_visits", key).orElseGet(CompoundTag::new);
        boolean firstVisit = !visits.contains(builder.getUUID().toString());
        visits.putLong(builder.getUUID().toString(), player.getServer().getTickCount());
        society.put("builder_visits", key, visits);
        if (firstVisit && builder.getHouseholdId() != null) {
            QuestService.recordEvent(player, QuestEventType.FAMILY_MET, builder.getFamilyRole());
        }
        // Long-distance rivalries advance only after both participants have been visited.
        List<String> visited = visits.getAllKeys().stream().filter(field -> field.length() == 36).toList();
        if (visited.size() < 2) return;
        for (int i = 0; i < visited.size(); i++) {
            for (int j = i + 1; j < visited.size(); j++) {
                String first = visited.get(i), second = visited.get(j);
                UUID firstId, secondId;
                try { firstId = UUID.fromString(first); secondId = UUID.fromString(second); }
                catch (IllegalArgumentException ignored) { continue; }
                RelationshipRecord rivalryEdge = BuilderWorldData.get(player.getServer())
                        .relationship(firstId, secondId).orElse(null);
                if (rivalryEdge == null || (!rivalryEdge.relationshipType().contains("rival")
                        && rivalryEdge.affinity() > -25)) continue;
                String pair = first.compareTo(second) < 0 ? first + "|" + second : second + "|" + first;
                CompoundTag rivalry = society.get("long_rivalry", player.getUUID() + "|" + pair).orElseGet(CompoundTag::new);
                rivalry.putInt("stage", Math.min(20, rivalry.getInt("stage") + 1));
                rivalry.putLong("tick", player.getServer().getTickCount());
                society.put("long_rivalry", player.getUUID() + "|" + pair, rivalry);
                if (rivalry.getInt("stage") == 1) {
                    QuestService.recordEvent(player, QuestEventType.RIVALRY_WITNESSED, "long_distance");
                }
            }
        }
    }

    public static boolean hasDimensionTrauma(BuilderEntity builder, String dimension) {
        return LivingSocietyData.get(builder.level().getServer()).get(SocietyKeys.TRAUMA, builder.getUUID().toString())
                .map(tag -> dimension.equals(tag.getString("dimension"))).orElse(false);
    }

    public static void recordDimensionTrauma(BuilderEntity builder, ServerPlayer player) {
        if (builder.getRandom().nextFloat() > 0.08F) return;
        CompoundTag trauma = new CompoundTag();
        trauma.putString("dimension", builder.level().dimension().location().toString());
        trauma.putLong("tick", player.getServer().getTickCount());
        trauma.putString("reason", "A frightening event occurred here.");
        LivingSocietyData.get(player.getServer()).put(SocietyKeys.TRAUMA, builder.getUUID().toString(), trauma);
        BuilderWorldData.get(player.getServer()).addMemory(BuilderMemoryRecord.create(builder.getUUID(),
                "dimension_trauma", "I have a difficult memory connected to this dimension.", player.getServer().getTickCount(), 32));
    }

    /** Store a neutral Entity 303 suggestion only when the reply actually contains a questionable proposal. */
    public static void recordNeutralIdeaOffer(ServerPlayer player, BuilderEntity builder, String reply) {
        if (builder.getSpecialCharacter() != com.ancientbuilders.simulation.SpecialBuilderCharacter.ENTITY_303
                || builder.getSpecialAlignment() != com.ancientbuilders.simulation.BuilderAlignment.NEUTRAL) return;
        if (!SocietyRules.isQuestionableIdea(reply)) return;
        CompoundTag offer = new CompoundTag();
        offer.putString("builder", builder.getUUID().toString());
        offer.putString("summary", reply.substring(0, Math.min(180, reply.length())));
        offer.putLong("tick", player.getServer().getTickCount());
        LivingSocietyData.get(player.getServer()).put("303_idea_offer", player.getUUID().toString(), offer);
        player.sendSystemMessage(Component.literal("Entity 303 has planted a questionable idea. You may accept or ignore the suggestion with /ancientbuilders idea accept or /ancientbuilders idea ignore. Nothing happens unless you choose your own actions."));
    }

    /** Record the player's declared response to Entity 303's advice; this never performs destructive actions. */
    public static int chooseNeutralIdea(ServerPlayer player, boolean accept) {
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag offer = society.get("303_idea_offer", key).orElse(null);
        if (offer == null || player.getServer().getTickCount() - offer.getLong("tick") > 24_000L) {
            player.sendSystemMessage(Component.literal("There is no recent Entity 303 suggestion awaiting your choice."));
            return 0;
        }
        offer.putString("choice", accept ? "accepted_as_an_idea" : "ignored");
        offer.putLong("choiceTick", player.getServer().getTickCount());
        society.put("303_idea_history", key + "|" + offer.getLong("tick"), offer);
        society.remove("303_idea_offer", key);
        try {
            UUID builderId = UUID.fromString(offer.getString("builder"));
            BuilderWorldData data = BuilderWorldData.get(player.getServer());
            data.addMemory(BuilderMemoryRecord.create(builderId, accept ? "303_idea_considered" : "303_idea_rejected",
                    accept ? "The player considered my questionable suggestion." : "The player ignored my questionable suggestion.",
                    player.getServer().getTickCount(), accept ? 24 : 32));
            data.adjustRelationship(builderId, player.getUUID(), accept ? -1 : 1,
                    accept ? -2 : 2, accept ? "curious_about_mischief" : "cautious", player.getServer().getTickCount());
        } catch (IllegalArgumentException ignored) { }
        com.ancientbuilders.data.SpecialBuilderWorldData.get(player.getServer()).adjustConduct(
                player.getUUID(), accept ? -2 : 2);
        player.sendSystemMessage(Component.literal(accept
                ? "You decide to entertain the suggestion. The world will only change through actions you take yourself."
                : "You ignore the suggestion. Your choice has been remembered."));
        return 1;
    }

    public static void recordBossCombatVictory(ServerPlayer player, int variant) {
        CompoundTag outcome = new CompoundTag();
        outcome.putInt("variant", variant);
        outcome.putString("approach", "combat");
        outcome.putLong("tick", player.getServer().getTickCount());
        outcome.putString("dimension", player.level().dimension().location().toString());
        LivingSocietyData.get(player.getServer()).put(SocietyKeys.BOSS_OUTCOME,
                player.getUUID() + "|" + variant + "|" + player.getServer().getTickCount(), outcome);
        BuilderWorldData.get(player.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "boss_resolution", "combat", "A boss encounter ended through combat.",
                player.level().dimension().location().toString(), player.getServer().getTickCount()));
        QuestService.recordEvent(player, QuestEventType.BOSS_RESOLVED, "combat");
        QuestService.recordEvent(player, QuestEventType.BOSS_VARIANT, Integer.toString(variant));
        com.ancientbuilders.civilization.CivilizationExpansionService.recordBossResolution(player, false);
    }

    public static void recordBossNegotiation(ServerPlayer player, int variant, String approach) {
        CompoundTag outcome = new CompoundTag();
        outcome.putInt("variant", variant);
        outcome.putString("approach", approach);
        outcome.putLong("tick", player.getServer().getTickCount());
        outcome.putString("dimension", player.level().dimension().location().toString());
        LivingSocietyData.get(player.getServer()).put(SocietyKeys.BOSS_OUTCOME,
                player.getUUID() + "|" + variant + "|" + player.getServer().getTickCount(), outcome);
        BuilderWorldData.get(player.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "boss_resolution", "noncombat_approach", "A boss encounter ended through a non-combat approach.",
                player.level().dimension().location().toString(), player.getServer().getTickCount()));
        QuestService.recordEvent(player, QuestEventType.BOSS_RESOLVED, "noncombat");
        QuestService.recordEvent(player, QuestEventType.BOSS_VARIANT, Integer.toString(variant));
        com.ancientbuilders.civilization.CivilizationExpansionService.recordBossResolution(player, true);
    }

    public static void recordMeetingChoice(ServerPlayer player, boolean joined) {
        BuilderEntity nearby = nearestBuilder(player, 18.0D);
        if (nearby == null) {
            player.sendSystemMessage(Component.literal("There is no Builder gathering close enough to observe."));
            return;
        }
        BuilderWorldData data = BuilderWorldData.get(player.getServer());
        for (BuilderEntity participant : player.serverLevel().getEntitiesOfClass(BuilderEntity.class,
                player.getBoundingBox().inflate(12.0D), BuilderEntity::isAlive)) {
            data.addMemory(BuilderMemoryRecord.create(participant.getUUID(), joined ? "meeting_joined" : "meeting_spied",
                    joined ? "The player joined a gathering." : "The player quietly observed a gathering.",
                    player.getServer().getTickCount(), 24));
            data.adjustRelationship(participant.getUUID(), player.getUUID(), joined ? 2 : 1,
                    joined ? 3 : 1, joined ? "welcomed_guest" : "curious_observer", player.getServer().getTickCount());
        }
        player.sendSystemMessage(Component.literal(joined ? "You join the gathering." : "You observe from a discreet distance."));
        QuestService.recordEvent(player, QuestEventType.MEETING_OBSERVED, joined ? "joined" : "spied");
        com.ancientbuilders.civilization.CivilizationExpansionService.recordDiplomacy(player, joined ? 2 : 1);
    }

    public static void decodeNearbyMessage(ServerPlayer player) {
        BuilderEntity reader = nearestBuilder(player, 24.0D);
        if (reader == null) {
            player.sendSystemMessage(Component.literal("No Builder is close enough to share a coded message."));
            return;
        }
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        int progress = society.get(SocietyKeys.LANGUAGE, player.getUUID() + "|" + reader.getUUID())
                .map(tag -> tag.getInt("progress")).orElse(0);
        if (!SocietyRules.canDecodePrivateLanguage(progress)) {
            player.sendSystemMessage(Component.literal("You recognise repeated signs, but cannot yet read this Builder's private language."));
            return;
        }
        CompoundTag note = society.list("coded_note").stream()
                .filter(tag -> reader.getUUID().toString().equals(tag.getString("reader")))
                .max(Comparator.comparingLong(tag -> tag.getLong("tick"))).orElse(null);
        if (note == null) {
            player.sendSystemMessage(Component.literal("You can recognise this Builder's private gestures, but there is no coded note intended for them nearby."));
            return;
        }
        player.sendSystemMessage(Component.literal("Decoded note: " + rot13(note.getString("cipher"))));
        BuilderWorldData.get(player.getServer()).addMemory(BuilderMemoryRecord.create(reader.getUUID(),
                "coded_message_decoded", "The player decoded a private message intended for me.", player.getServer().getTickCount(), 28));
        QuestService.recordEvent(player, QuestEventType.CODED_NOTE, "*");
    }

    private static String rot13(String input) {
        StringBuilder result = new StringBuilder(input.length());
        for (char c : input.toCharArray()) {
            if (c >= 'a' && c <= 'z') result.append((char) ('a' + (c - 'a' + 13) % 26));
            else if (c >= 'A' && c <= 'Z') result.append((char) ('A' + (c - 'A' + 13) % 26));
            else result.append(c);
        }
        return result.toString();
    }

    private static void writeStoryNote(BuilderEntity builder, ServerLevel level,
                                       LivingSocietyData society, long tick) {
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(builder.getUUID(), builder.tickCount, 48_000)) return;
        boolean hasPlayerMemory = BuilderWorldData.get(level.getServer()).memoriesFor(builder.getUUID()).stream()
                .anyMatch(memory -> memory.category().equals("observed_player") || memory.category().equals("player_observed_builder"));
        if (!hasPlayerMemory) return;
        BlockPos chestPos = builder.getHomePosition().offset(2, 0, -2);
        if (!level.hasChunkAt(chestPos) || !level.getBlockState(chestPos).isAir()
                || !level.getBlockState(chestPos.below()).isSolid()) return;
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.Container container) {
            net.minecraft.world.item.ItemStack note = Items.PAPER.getDefaultInstance();
            String fullStory = "A Builder's note: I saw a traveler pause, observe, and choose their own way.";
            String story = fullStory.substring(0, Math.min(68, fullStory.length()));
            note.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    Component.literal(story));
            container.setItem(0, note);
            container.setChanged();
            BuilderWorldData.get(level.getServer()).addMemory(BuilderMemoryRecord.create(builder.getUUID(),
                    "story_left_in_chest", "I left a short story about the player in a chest near my home.", tick, 26));
        }
    }

    public static void startObservation(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BuilderEntity builder = nearestBuilder(player, 16.0D);
        if (builder == null) {
            player.sendSystemMessage(Component.literal("There is no Builder close enough to observe."));
            return;
        }
        OBSERVERS.put(player.getUUID(), new ObservationSession(builder.getUUID(), 0,
                level.dimension().location().toString(), builder.blockPosition().asLong()));
        player.sendSystemMessage(Component.literal("You quietly observe " + builder.getProfileLabel()
                + ". Stay nearby and keep them in view for a little while."));
    }

    public static void tickPlayerObservation(ServerPlayer player) {
        ObservationSession session = OBSERVERS.get(player.getUUID());
        if (session == null) return;
        BuilderEntity builder = player.serverLevel().getEntity(session.builderId()) instanceof BuilderEntity found ? found : null;
        if (builder == null || !builder.isAlive() || player.distanceToSqr(builder) > 18.0D * 18.0D
                || !player.hasLineOfSight(builder)) {
            OBSERVERS.remove(player.getUUID());
            player.sendSystemMessage(Component.literal("Your observation was interrupted."));
            return;
        }
        int ticks = session.ticks() + 1;
        if (ticks >= SocietyTuning.OBSERVATION_TICKS) {
            OBSERVERS.remove(player.getUUID());
            long now = player.getServer().getTickCount();
            BuilderWorldData.get(player.getServer()).addMemory(BuilderMemoryRecord.create(
                    builder.getUUID(), "player_observed_builder", "The player quietly watched my daily routine.", now, 20));
            LivingSocietyData.get(player.getServer()).put(SocietyKeys.OBSERVATION,
                    player.getUUID() + "|" + builder.getUUID(), observationRecord(player, builder, now));
            String key = player.getUUID() + "|" + builder.getUUID();
            CompoundTag language = LivingSocietyData.get(player.getServer()).get(SocietyKeys.LANGUAGE, key)
                    .orElseGet(CompoundTag::new);
            language.putInt("progress", Math.min(100, language.getInt("progress") + 2));
            LivingSocietyData.get(player.getServer()).put(SocietyKeys.LANGUAGE, key, language);
            player.sendSystemMessage(Component.literal("You learned something about " + builder.getProfileLabel()
                    + " by observing them. You can refer to what you saw in a future conversation."));
            QuestService.recordEvent(player, QuestEventType.OBSERVATION, "*");
        } else {
            OBSERVERS.put(player.getUUID(), new ObservationSession(session.builderId(), ticks,
                    session.dimension(), session.position()));
        }
    }

    private static CompoundTag observationRecord(ServerPlayer player, BuilderEntity builder, long tick) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("tick", tick);
        tag.putString("builder", builder.getUUID().toString());
        tag.putString("player", player.getUUID().toString());
        tag.putString("dimension", player.level().dimension().location().toString());
        tag.putString("note", "The player took time to observe my daily life.");
        return tag;
    }

    public static boolean offerRandomErrand(ServerPlayer player, BuilderEntity source) {
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String playerKey = player.getUUID().toString();
        if (society.get(SocietyKeys.ERRAND, playerKey).isPresent()) return false;
        if (player.getRandom().nextDouble() > SocietyTuning.ERRAND_CHANCE) return false;
        List<com.ancientbuilders.data.model.BuilderProfileRecord> targets = BuilderWorldData.get(player.getServer())
                .builderSnapshot().stream().filter(profile -> profile.alive()
                        && !profile.builderId().equals(source.getUUID())).toList();
        if (targets.isEmpty()) return false;
        var target = targets.get(player.getRandom().nextInt(targets.size()));
        CompoundTag errand = new CompoundTag();
        errand.putString("from", source.getUUID().toString());
        errand.putString("fromName", source.getProfileLabel());
        errand.putString("to", target.builderId().toString());
        errand.putString("toName", target.profileLabel());
        errand.putString("dimension", target.dimension());
        boolean asksForItem = player.getRandom().nextFloat() < 0.22F;
        errand.putString("kind", asksForItem ? "item" : player.getRandom().nextBoolean() ? "warning" : "message");
        errand.putString("requestedItem", asksForItem ? "minecraft:bread" : "");
        errand.putString("message", asksForItem ? "Please bring a little food as well." : "A private warning and a personal message.");
        errand.putLong("tick", player.getServer().getTickCount());
        errand.putBoolean("complete", false);
        society.put(SocietyKeys.ERRAND, playerKey, errand);
        player.sendSystemMessage(Component.literal(source.getProfileLabel()
                + " quietly asks you to carry a message to " + target.getProfileLabel() + "."));
        QuestService.recordEvent(player, QuestEventType.ERRAND_ACCEPTED, "*");
        return true;
    }

    public static boolean deliverErrand(ServerPlayer player, BuilderEntity target) {
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag errand = society.get(SocietyKeys.ERRAND, key).orElse(null);
        if (errand == null || errand.getBoolean("complete")
                || !target.getUUID().toString().equals(errand.getString("to"))) return false;
        if ("minecraft:bread".equals(errand.getString("requestedItem"))) {
            net.minecraft.world.item.ItemStack required = new net.minecraft.world.item.ItemStack(Items.BREAD);
            net.minecraft.world.item.ItemStack removed = player.getInventory().removeItem(required);
            if (removed.isEmpty()) {
                player.sendSystemMessage(Component.literal("This message also requires bread. Bring it to "
                        + target.getProfileLabel() + " before completing the errand."));
                return false;
            }
        }
        errand.putBoolean("complete", true);
        errand.putLong("delivered", player.getServer().getTickCount());
        society.put("errand_history", key + "|" + errand.getLong("tick"), errand);
        society.remove(SocietyKeys.ERRAND, key);
        BuilderWorldData data = BuilderWorldData.get(player.getServer());
        data.addMemory(BuilderMemoryRecord.create(target.getUUID(), "delivered_message",
                "The player delivered a message from " + errand.getString("fromName") + ".", player.getServer().getTickCount(), 35));
        data.adjustRelationship(target.getUUID(), player.getUUID(), 4, 6, "trusted_courier", player.getServer().getTickCount());
        player.sendSystemMessage(Component.literal("Message delivered. " + target.getProfileLabel()
                + " will remember that you carried it."));
        QuestService.recordEvent(player, QuestEventType.ERRAND_DELIVERED, "*");
        return true;
    }

    public static void readJournal(ServerPlayer player, BuilderEntity builder) {
        List<CompoundTag> entries = LivingSocietyData.get(player.getServer()).journalFor(builder.getUUID().toString(), 8);
        player.sendSystemMessage(Component.literal("--- " + builder.getProfileLabel() + "'s journal ---"));
        if (entries.isEmpty()) {
            player.sendSystemMessage(Component.literal("There are no readable entries yet."));
            return;
        }
        entries.stream().skip(Math.max(0, entries.size() - 5)).forEach(entry ->
                player.sendSystemMessage(Component.literal("[" + entry.getString("mood") + "] " + entry.getString("text"))));
        BuilderWorldData.get(player.getServer()).addMemory(BuilderMemoryRecord.create(builder.getUUID(),
                "journal_read", "The player read one of my personal journal entries.",
                player.getServer().getTickCount(), 20));
    }

    public static void inspectMemoryAnchor(ServerPlayer player, BlockPos pos) {
        List<BuilderEntity> nearby = player.serverLevel().getEntitiesOfClass(BuilderEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(24.0D), BuilderEntity::isAlive);
        player.sendSystemMessage(Component.literal("--- Memory Anchor ---"));
        if (nearby.isEmpty()) {
            player.sendSystemMessage(Component.literal("The anchor is quiet. It may need a Builder's presence or a stronger connection."));
            return;
        }
        BuilderEntity builder = nearby.get(0);
        List<BuilderMemoryRecord> records = BuilderWorldData.get(player.getServer()).memoriesFor(builder.getUUID());
        BuilderMemoryRecord memory = records.stream().max(Comparator.comparingLong(BuilderMemoryRecord::createdAtTick)).orElse(null);
        if (memory == null) {
            player.sendSystemMessage(Component.literal("No memory fragment answers the anchor."));
            return;
        }
        player.sendSystemMessage(Component.literal("A memory surfaces: " + memory.summary()));
        String key = player.getUUID() + "|" + builder.getUUID();
        CompoundTag anchor = new CompoundTag();
        anchor.putString("builder", builder.getUUID().toString());
        anchor.putLong("tick", player.getServer().getTickCount());
        anchor.putInt("fragment", memory.significance());
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        long now = player.getServer().getTickCount();
        boolean newStudy = !society.hasRecent(SocietyKeys.ANCHOR, key, now, 24_000L);
        society.put(SocietyKeys.ANCHOR, key, anchor);
        if (newStudy) {
            com.ancientbuilders.civilization.CivilizationExpansionService.recordAnchorStudy(player);
            CompoundTag language = society.get(SocietyKeys.LANGUAGE, key).orElseGet(CompoundTag::new);
            int previousProgress = language.getInt("progress");
            int progress = Math.min(100, previousProgress + 1);
            language.putInt("progress", progress);
            society.put(SocietyKeys.LANGUAGE, key, language);
            QuestService.recordEvent(player, QuestEventType.MEMORY_ANCHOR, "*");
            if (previousProgress < SocietyTuning.LANGUAGE_THRESHOLD
                    && progress >= SocietyTuning.LANGUAGE_THRESHOLD) {
                QuestService.recordEvent(player, QuestEventType.LANGUAGE_LEARNED, "*");
            }
        } else {
            player.sendSystemMessage(Component.literal("You have studied this memory recently. Give it time before another fragment becomes clear."));
        }
        // Significant fragments can briefly illuminate the anchor, but never replace existing blocks.
        BlockPos lightPos = pos.above();
        if (memory.significance() >= 40 && player.serverLevel().hasChunkAt(lightPos)
                && player.serverLevel().getBlockState(lightPos).isAir()) {
            player.serverLevel().setBlockAndUpdate(lightPos, Blocks.SOUL_LANTERN.defaultBlockState());
            player.serverLevel().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS, 0.22F, 0.85F);
            player.sendSystemMessage(Component.literal("The memory anchor gives off a faint blue light."));
        }
        BuilderWorldData.get(player.getServer()).addMemory(BuilderMemoryRecord.create(builder.getUUID(),
                "anchor_shared", "The player listened to a memory anchor near me.", player.getServer().getTickCount(), 24));
    }

    public static int languageProgress(ServerPlayer player) {
        BuilderEntity builder = nearestBuilder(player, 24.0D);
        if (builder == null) return 0;
        return LivingSocietyData.get(player.getServer()).get(SocietyKeys.LANGUAGE,
                player.getUUID() + "|" + builder.getUUID()).map(tag -> tag.getInt("progress")).orElse(0);
    }

    public static void influenceByPlayerSupport(ServerPlayer player, BuilderEntity supported) {
        com.ancientbuilders.civilization.CivilizationExpansionService.recordDiplomacy(player, 2);
        ServerLevel level = player.serverLevel();
        BuilderWorldData data = BuilderWorldData.get(player.getServer());
        long tick = player.getServer().getTickCount();
        for (BuilderEntity other : level.getEntitiesOfClass(BuilderEntity.class,
                supported.getBoundingBox().inflate(24.0D), candidate -> candidate != supported && candidate.isAlive())) {
            RelationshipRecord edge = data.relationship(supported.getUUID(), other.getUUID()).orElse(null);
            if (edge == null || (!edge.relationshipType().contains("rival") && edge.affinity() > -20)) continue;
            data.adjustRelationship(supported.getUUID(), other.getUUID(), -1, 0, "rival", tick);
            data.addMemory(BuilderMemoryRecord.create(other.getUUID(), "jealousy_or_rivalry",
                    "I noticed the player helping someone I do not get along with.", tick, 16));
        }
    }

    public static void contributeProjectIdea(ServerPlayer player, BuilderEntity builder) {
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String projectKey = builder.getUUID().toString();
        CompoundTag project = society.get(SocietyKeys.PROJECT, projectKey).orElseGet(CompoundTag::new);
        if (project.getBoolean("complete")) {
            player.sendSystemMessage(Component.literal("That Builder's signature project is already complete."));
            return;
        }
        if (!project.contains("goal")) {
            String goal = switch (builder.getOccupation()) {
                case CRAFTSPERSON -> "artisan_workshop";
                case GROWER -> "garden_sanctuary";
                case SCHOLAR -> "record_house";
                case STONEWORKER -> "stone_observatory";
                case SCOUT -> "trail_shelter";
                case CARETAKER -> "hearth_house";
                case ARCHIVIST -> "archive_annex";
                case CARTOGRAPHER -> "map_gallery";
                case HERBALIST -> "herbarium";
                case SENTINEL -> "watch_post";
                case ENVOY -> "meeting_pavilion";
                case SCRIBE -> "scriptorium";
                case RELIC_KEEPER -> "reliquary";
                case WEAVER -> "loom_hall";
                case ASTRONOMER -> "star_observatory";
                case TRADER -> "market_stall";
            };
            project.putString("goal", goal);
            project.putInt("progress", 0);
            project.putInt("required", 8 + Math.floorMod(builder.getUUID().hashCode(), 5));
        }
        project.putInt("ideas", Math.min(100, project.getInt("ideas") + 1));
        project.putInt("progress", Math.min(project.getInt("required"), project.getInt("progress") + 1));
        project.putLong("lastIdea", player.getServer().getTickCount());
        society.put(SocietyKeys.PROJECT, projectKey, project);
        BuilderWorldData data = BuilderWorldData.get(player.getServer());
        data.adjustRelationship(builder.getUUID(), player.getUUID(), 2, 2, "creative_partner", player.getServer().getTickCount());
        data.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "player_project_idea",
                "The player shared a design idea for my signature project.", player.getServer().getTickCount(), 26));
        QuestService.recordEvent(player, QuestEventType.BUILDER_HELP, "project_idea");
        QuestService.recordEvent(player, QuestEventType.STRUCTURE_CONTRIBUTION, "idea");
    }

    public static void contributeToCamp(ServerPlayer player, BuilderEntity builder, Item item) {
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String nearestKey = null;
        double best = Double.MAX_VALUE;
        for (Map.Entry<String, CompoundTag> entry : recordsByCamp(society).entrySet()) {
            CompoundTag camp = entry.getValue();
            if (!camp.getString("dimension").equals(player.level().dimension().location().toString())) continue;
            BlockPos pos = new BlockPos(camp.getInt("x"), camp.getInt("y"), camp.getInt("z"));
            double distance = pos.distToCenterSqr(builder.getX(), builder.getY(), builder.getZ());
            if (distance < best && distance <= 32.0D * 32.0D) { best = distance; nearestKey = entry.getKey(); }
        }
        if (nearestKey != null) {
            CompoundTag camp = society.get(SocietyKeys.CAMP, nearestKey).orElse(new CompoundTag());
            int value = item == Items.IRON_INGOT ? 5 : item == Items.BREAD ? 3 : 2;
            camp.putInt("growth", Math.min(100, camp.getInt("growth") + value));
            camp.putLong("lastActive", player.getServer().getTickCount());
            society.put(SocietyKeys.CAMP, nearestKey, camp);
            player.sendSystemMessage(Component.literal("Your supplies help the Builder camp grow."));
            QuestService.recordEvent(player, QuestEventType.CAMP_SUPPLIED, "*");
            QuestService.recordEvent(player, QuestEventType.BUILDER_HELP, "camp_supplies");
            QuestService.recordEvent(player, QuestEventType.STRUCTURE_CONTRIBUTION, "camp");
        }
        String projectKey = builder.getUUID().toString();
        CompoundTag project = society.get(SocietyKeys.PROJECT, projectKey).orElse(null);
        if (project != null && !project.getBoolean("complete")) {
            int progress = item == Items.IRON_INGOT ? 2 : item == Items.OAK_PLANKS ? 2 : 1;
            project.putInt("progress", Math.min(project.getInt("required"), project.getInt("progress") + progress));
            project.putLong("contributed", player.getServer().getTickCount());
            society.put(SocietyKeys.PROJECT, projectKey, project);
            player.sendSystemMessage(Component.literal("You contribute materials to " + builder.getProfileLabel()
                    + "'s signature project."));
            QuestService.recordEvent(player, QuestEventType.STRUCTURE_CONTRIBUTION, "signature_project");
        }
    }

    public static void listCamps(ServerPlayer player) {
        List<CompoundTag> camps = LivingSocietyData.get(player.getServer()).list(SocietyKeys.CAMP);
        player.sendSystemMessage(Component.literal("--- Builder Camps ---"));
        if (camps.isEmpty()) {
            player.sendSystemMessage(Component.literal("No camps have formed yet. Groups of Builders may establish them over time."));
            return;
        }
        camps.stream().limit(12).forEach(camp -> player.sendSystemMessage(Component.literal(
                camp.getString("status") + " camp · " + camp.getInt("population") + " Builders · "
                        + camp.getString("dimension") + " · " + camp.getInt("x") + ", " + camp.getInt("y") + ", " + camp.getInt("z"))));
    }

    public static void listMissing(ServerPlayer player) {
        List<CompoundTag> missing = LivingSocietyData.get(player.getServer()).list(SocietyKeys.MISSING);
        player.sendSystemMessage(Component.literal("--- Missing Builder leads ---"));
        long now = player.getServer().getTickCount();
        int shown = 0;
        for (CompoundTag record : missing) {
            if (record.getLong("until") < now) continue;
            player.sendSystemMessage(Component.literal(record.getString("clue") + " Last seen in "
                    + record.getString("dimension") + " near " + BlockPos.of(record.getLong("lastKnownPosition"))));
            shown++;
        }
        if (shown == 0) player.sendSystemMessage(Component.literal("No active missing-person leads."));
    }

    public static void showLanguageProgress(ServerPlayer player) {
        BuilderEntity builder = nearestBuilder(player, 24.0D);
        if (builder == null) {
            player.sendSystemMessage(Component.literal("Stand near a Builder to check private-language progress."));
            return;
        }
        int progress = languageProgress(player);
        player.sendSystemMessage(Component.literal("Private gestures and language with " + builder.getProfileLabel()
                + ": " + progress + "/" + SocietyTuning.LANGUAGE_THRESHOLD + ". Observing, anchors and repeated meetings can help."));
    }

    public static void identifyNearest(ServerPlayer player) {
        BuilderEntity builder = nearestBuilder(player, 24.0D);
        if (builder == null) {
            player.sendSystemMessage(Component.literal("No Ancient Builder is close enough to identify."));
            return;
        }
        builder.setCustomNameVisible(true);
        player.sendSystemMessage(Component.literal("Identified: " + builder.getProfileLabel()
                + " — an Ancient Builder. Occupation: " + builder.getOccupation().displayName()
                + ". Current activity: " + builder.getCurrentActivity().name().toLowerCase(java.util.Locale.ROOT) + "."));
        BuilderWorldData.get(player.getServer()).addMemory(BuilderMemoryRecord.create(builder.getUUID(),
                "identified", "The player recognised me as an Ancient Builder.",
                player.getServer().getTickCount(), 12));
    }

    public static String errandStatus(ServerPlayer player) {
        CompoundTag errand = LivingSocietyData.get(player.getServer()).get(SocietyKeys.ERRAND,
                player.getUUID().toString()).orElse(null);
        if (errand == null) return "You have no pending Builder messages.";
        return errand.getBoolean("complete") ? "Your latest Builder message was delivered to " + errand.getString("toName") + "."
                : "Carry a message from " + errand.getString("fromName") + " to " + errand.getString("toName")
                + " in " + errand.getString("dimension") + ".";
    }

    public static void recordDimensionVisit(ServerPlayer player, String dimension) {
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String key = player.getUUID() + "|" + dimension;
        CompoundTag visit = society.get("dimension_visit", key).orElseGet(CompoundTag::new);
        visit.putLong("tick", player.getServer().getTickCount());
        visit.putInt("count", Math.min(10_000, visit.getInt("count") + 1));
        society.put("dimension_visit", key, visit);
    }

    public static BuilderEntity nearestBuilder(ServerPlayer player, double range) {
        return player.serverLevel().getEntitiesOfClass(BuilderEntity.class,
                        player.getBoundingBox().inflate(range), BuilderEntity::isAlive)
                .stream().min(Comparator.comparingDouble(player::distanceToSqr))
                .filter(builder -> player.distanceToSqr(builder) <= range * range).orElse(null);
    }

    private static Map<String, CompoundTag> recordsByCamp(LivingSocietyData society) {
        Map<String, CompoundTag> result = new java.util.LinkedHashMap<>();
        int i = 0;
        for (CompoundTag tag : society.list(SocietyKeys.CAMP)) result.put("camp-index-" + i++, tag);
        // key is resolved below through stored dimension/coordinates, so re-key from record contents.
        Map<String, CompoundTag> keyed = new java.util.LinkedHashMap<>();
        for (CompoundTag tag : result.values()) {
            String key = tag.getString("dimension") + "|" + tag.getInt("x") + "|" + tag.getInt("z");
            keyed.put(key, tag);
        }
        return keyed;
    }

    private record ObservationSession(UUID builderId, int ticks, String dimension, long position) {}
}
