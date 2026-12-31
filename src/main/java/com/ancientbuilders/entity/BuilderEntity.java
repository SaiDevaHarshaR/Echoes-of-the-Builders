package com.ancientbuilders.entity;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.simulation.BuilderActivity;
import com.ancientbuilders.simulation.BuilderIdentity;
import com.ancientbuilders.simulation.BuilderNeeds;
import com.ancientbuilders.simulation.BuilderOccupation;
import com.ancientbuilders.simulation.BuilderPersonality;
import com.ancientbuilders.simulation.BuilderRoutine;
import com.ancientbuilders.simulation.BuilderAlignment;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;

/** Persistent Builder resident with personality, needs, household ties and a daily activity loop. */
public class BuilderEntity extends PathfinderMob {
    private static final String PROFILE_LABEL_KEY = "AncientBuildersProfileLabel";
    private static final String PERSONALITY_KEY = "AncientBuildersPersonality";
    private static final String NEEDS_KEY = "AncientBuildersNeeds";
    private static final String SOCIABILITY_KEY = "Sociability";
    private static final String CURIOSITY_KEY = "Curiosity";
    private static final String DILIGENCE_KEY = "Diligence";
    private static final String CAUTION_KEY = "Caution";
    private static final String PATIENCE_KEY = "Patience";
    private static final String HOUSEHOLD_KEY = "HouseholdId";
    private static final String HOME_KEY = "HomePosition";
    private static final String OCCUPATION_KEY = "Occupation";
    private static final String AGE_DAYS_KEY = "AgeDays";
    private static final String LAST_AGE_DAY_KEY = "LastAgeDay";
    private static final String LIFESPAN_KEY = "LifespanDays";
    private static final String FAMILY_ROLE_KEY = "FamilyRole";
    private static final String FAMILY_GENERATION_KEY = "FamilyGeneration";
    private static final String SPECIAL_CHARACTER_KEY = "SpecialBuilderCharacter";
    private static final String SPECIAL_ALIGNMENT_KEY = "SpecialBuilderAlignment";
    private static final String STORY_MODE_LEADER_KEY = "StoryModeLeader";

    private String profileLabel = "Ancient Builder";
    private BuilderPersonality personality;
    private BuilderActivity currentActivity = BuilderActivity.REST;
    private BuilderNeeds needs = BuilderNeeds.rested();
    private UUID householdId;
    private BlockPos homePosition;
    private BuilderOccupation occupation;
    private int ageDays;
    private long lastAgeDay = -1L;
    private int lifespanDays = 240;
    private String familyRole = "resident";
    private int familyGeneration;
    private SpecialBuilderCharacter specialCharacter;
    private BuilderAlignment specialAlignment;
    private boolean warCombatant;
    private UUID warOpponentId;
    private UUID storyModeLeaderId;

    public BuilderEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.ARMOR, 3.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.15D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new StoryModeFollowJesseGoal(this));
        this.goalSelector.addGoal(1, new BuilderRestGoal(this));
        this.goalSelector.addGoal(3, new BuilderWorkGoal(this));
        this.goalSelector.addGoal(4, new BuilderTravelGoal(this));
        this.goalSelector.addGoal(6, new BuilderSocializeGoal(this));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true) {
            @Override public boolean canUse() {
                return (BuilderEntity.this.isHostileSpecial() || BuilderEntity.this.isWarCombatant()
                        || BuilderEntity.this.getTarget() instanceof Monster) && super.canUse();
            }
            @Override public boolean canContinueToUse() {
                return (BuilderEntity.this.isHostileSpecial() || BuilderEntity.this.isWarCombatant()
                        || BuilderEntity.this.getTarget() instanceof Monster) && super.canContinueToUse();
            }
        });
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override public boolean canUse() {
                return BuilderEntity.this.isHostileSpecial() && super.canUse();
            }
            @Override public boolean canContinueToUse() {
                return BuilderEntity.this.isHostileSpecial() && super.canContinueToUse();
            }
        });
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override public boolean canUse() {
                return !BuilderEntity.this.isHostileSpecial()
                        && (BuilderEntity.this.getCurrentActivity() == BuilderActivity.SOCIALIZE
                        || BuilderEntity.this.distanceToSqr(BuilderEntity.this.getHomePosition().getCenter()) < 24.0D * 24.0D)
                        && super.canUse();
            }
            @Override public boolean canContinueToUse() {
                return !BuilderEntity.this.isHostileSpecial() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public int getAppearanceVariant() { return getOccupation().visualIndex(); }

    public SpecialBuilderCharacter getSpecialCharacter() {
        if (specialCharacter != null) return specialCharacter;
        Component syncedName = getCustomName();
        return syncedName == null ? null
                : SpecialBuilderCharacter.fromDisplayName(syncedName.getString()).orElse(null);
    }

    public BuilderAlignment getSpecialAlignment() { return specialAlignment; }
    public boolean isSpecialBuilder() { return getSpecialCharacter() != null; }
    public boolean isHostileSpecial() {
        return isSpecialBuilder() && specialAlignment == BuilderAlignment.HOSTILE;
    }

    public boolean isWarCombatant() { return warCombatant; }

    public UUID getStoryModeLeaderId() { return storyModeLeaderId; }

    /** Binds a Season 1 companion to Jesse; the relationship is saved with the entity. */
    public void setStoryModeLeader(UUID leaderId) {
        if (specialCharacter == null || !specialCharacter.isStoryModeCharacter()
                || specialCharacter == SpecialBuilderCharacter.JESSE) return;
        this.storyModeLeaderId = leaderId;
        setPersistenceRequired();
    }

    /** Marks this named figure as a participant in the final faction battle. */
    public void setWarOpponent(UUID opponentId) {
        this.warCombatant = opponentId != null;
        this.warOpponentId = opponentId;
        if (opponentId == null) setTarget(null);
    }

    public void setSpecialCharacter(SpecialBuilderCharacter character, BuilderAlignment alignment) {
        this.specialCharacter = character;
        this.specialAlignment = alignment;
        if (character == null) return;
        setProfileLabel(character.displayName());
        setPersistenceRequired();
        applySpecialAttributes(true);
    }

    private void applySpecialAttributes(boolean refillHealth) {
        if (specialCharacter != null && specialCharacter.isInvulnerableDivine()) {
            var health = getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.setBaseValue(2048.0D);
            var armor = getAttribute(Attributes.ARMOR);
            if (armor != null) armor.setBaseValue(40.0D);
            setInvulnerable(true);
            if (refillHealth) setHealth(getMaxHealth());
        } else if (specialCharacter != null) {
            setInvulnerable(false);
            if (specialCharacter == SpecialBuilderCharacter.DREADLORD
                    || specialCharacter == SpecialBuilderCharacter.HEROBRINE) {
                var health = getAttribute(Attributes.MAX_HEALTH);
                if (health != null) health.setBaseValue(96.0D);
                var armor = getAttribute(Attributes.ARMOR);
                if (armor != null) armor.setBaseValue(16.0D);
                var damage = getAttribute(Attributes.ATTACK_DAMAGE);
                if (damage != null) damage.setBaseValue(10.0D);
                var speed = getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.setBaseValue(0.30D);
                if (refillHealth) setHealth(getMaxHealth());
            }
            if (specialAlignment == BuilderAlignment.HOSTILE) {
                var health = getAttribute(Attributes.MAX_HEALTH);
                if (health != null) health.setBaseValue(60.0D);
                var damage = getAttribute(Attributes.ATTACK_DAMAGE);
                if (damage != null) damage.setBaseValue(7.0D);
                var speed = getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.setBaseValue(0.31D);
                if (refillHealth) setHealth(getMaxHealth());
            }
        }
    }

    public String getProfileLabel() {
        if ("Ancient Builder".equals(profileLabel)) setProfileLabel(BuilderIdentity.generatedName(getUUID()));
        return profileLabel;
    }
    public BuilderPersonality getPersonality() { ensurePersonality(); return personality; }
    public BuilderActivity getCurrentActivity() { return currentActivity; }
    public BuilderNeeds getNeeds() { return needs; }
    public UUID getHouseholdId() { return householdId; }
    public BlockPos getHomePosition() { return homePosition == null ? blockPosition() : homePosition; }
    /** Updates the persistent household home after a server-authoritative migration. */
    public void setHomePosition(BlockPos home) { if (home != null) this.homePosition = home.immutable(); }
    public BuilderOccupation getOccupation() { ensureSocietyDefaults(); return occupation; }
    public int getAgeDays() { return ageDays; }
    public int getLifespanDays() { return lifespanDays; }
    public String getFamilyRole() { return familyRole; }
    public int getFamilyGeneration() { return familyGeneration; }

    /** Called once when the entity is first registered in the world's society index. */
    public void initializeSociety(UUID household, BlockPos home, BuilderOccupation role) {
        if (this.householdId == null) this.householdId = household;
        if (this.homePosition == null && home != null) this.homePosition = home.immutable();
        if (this.occupation == null) this.occupation = role == null
                ? BuilderOccupation.generatedFor(getUUID(), getPersonality()) : role;
        ensureAgeDefaults();
    }

    /** Sets persistent family metadata for a generated spouse, child, or descendant. */
    public void initializeFamilyMember(UUID household, BlockPos home, BuilderOccupation role,
                                       String relation, int generation, int age, int lifespan) {
        initializeSociety(household, home, role);
        this.familyRole = relation == null || relation.isBlank() ? "relative" : relation;
        this.familyGeneration = Math.max(0, Math.min(8, generation));
        this.ageDays = Math.max(0, age);
        this.lifespanDays = Math.max(this.ageDays + 30, Math.min(900, lifespan));
        this.lastAgeDay = Math.floorDiv(this.level().getDayTime(), 24_000L);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || !this.isAlive()) return;

        ensurePersonality();
        ensureSocietyDefaults();
        updateAge();
        if (warCombatant && warOpponentId != null && this.tickCount % 20 == 0
                && this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            net.minecraft.world.entity.Entity opponent = serverLevel.getEntity(warOpponentId);
            if (opponent instanceof net.minecraft.world.entity.LivingEntity living
                    && living.isAlive() && living != this && this.getTarget() != living) {
                setTarget(living);
            }
            if (serverLevel != null) {
                net.minecraft.server.level.ServerPlayer alliedPlayer = serverLevel.getEntitiesOfClass(
                                net.minecraft.server.level.ServerPlayer.class, getBoundingBox().inflate(24.0D),
                                candidate -> candidate.isAlive() && !candidate.isSpectator()
                                        && com.ancientbuilders.story.FinalWarService.shouldAttackPlayer(this, candidate))
                        .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                if (alliedPlayer != null) setTarget(alliedPlayer);
            }
        }

        // Named cast members are autonomous story actors, not procedurally aged village residents.
        if (specialCharacter != null) return;

        boolean lowMemory = com.ancientbuilders.config.AncientBuildersConfig.LOW_MEMORY_PROFILE.get();
        int routineInterval = com.ancientbuilders.simulation.BuilderSimulationBudget.routineInterval(lowMemory);
        int societyInterval = com.ancientbuilders.simulation.BuilderSimulationBudget.societyInterval(lowMemory);
        boolean routineStep = com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(
                this.getUUID(), this.tickCount, routineInterval);
        boolean societyStep = com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(
                this.getUUID(), this.tickCount, societyInterval);

        if (routineStep) {
            BuilderActivity scheduled = BuilderRoutine.determine(
                    this.getUUID(), personality, this.level().getDayTime(),
                    this.level().isRaining(), this.level().isThundering(),
                    this.getMaxHealth() <= 0.0F ? 1.0F : this.getHealth() / this.getMaxHealth()
            );
            if ((scheduled == BuilderActivity.EXPLORE || scheduled == BuilderActivity.TRAVEL)
                    && com.ancientbuilders.society.LivingSocietyService.hasDimensionTrauma(
                    this, this.level().dimension().location().toString())) {
                scheduled = BuilderActivity.REST;
            }
            currentActivity = needs.influence(scheduled);
        }

        if (societyStep) {
            needs = needs.after(currentActivity, isAtHome());
            if (needs.nourishment() == 0 && com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(
                    this.getUUID(), this.tickCount, 12_000)) {
                this.hurt(this.damageSources().starve(), 1.0F);
            }
            if (needs.energy() <= 5 && currentActivity != BuilderActivity.REST) {
                currentActivity = BuilderActivity.REST;
            }
            if (currentActivity == BuilderActivity.SOCIALIZE) {
                socializeWithNearbyBuilder();
            }
            com.ancientbuilders.society.LivingSocietyService.tickBuilder(this);
        }
    }

    private void updateAge() {
        long worldDay = Math.floorDiv(this.level().getDayTime(), 24_000L);
        if (lastAgeDay < 0L) {
            lastAgeDay = worldDay;
            return;
        }
        if (worldDay > lastAgeDay) {
            long daysPassed = worldDay - lastAgeDay;
            ageDays = (int) Math.min(Integer.MAX_VALUE, (long) ageDays + daysPassed);
            lastAgeDay = worldDay;
            if (ageDays >= lifespanDays) {
                this.hurt(this.damageSources().generic(), Math.max(1.0F, this.getHealth()));
            }
        }
    }

    private void socializeWithNearbyBuilder() {
        AABB area = this.getBoundingBox().inflate(12.0D);
        int scanLimit = com.ancientbuilders.config.AncientBuildersConfig.MAX_SOCIAL_SCAN_RESULTS.get();
        java.util.List<BuilderEntity> candidates = this.level().getEntitiesOfClass(BuilderEntity.class, area,
                        candidate -> candidate != this && candidate.isAlive())
                .stream()
                .sorted(Comparator.comparingDouble(this::distanceToSqr))
                .limit(scanLimit)
                .toList();
        if (candidates.isEmpty()) return;
        BuilderEntity other = candidates.get(this.getRandom().nextInt(candidates.size()));

        long tick = this.level().getServer().getTickCount();
        BuilderWorldData data = BuilderWorldData.get(this.level().getServer());
        boolean family = householdId != null && householdId.equals(other.householdId);
        int compatibility = 100 - (
                Math.abs(personality.sociability() - other.getPersonality().sociability())
                + Math.abs(personality.curiosity() - other.getPersonality().curiosity())
                + Math.abs(personality.caution() - other.getPersonality().caution())
        ) / 3;
        int affinityDelta = family ? 2 : compatibility >= 65 ? 2 : compatibility <= 25 ? -1 : 1;
        String relationshipType = family ? "family"
                : compatibility >= 65 ? "friend" : compatibility <= 25 ? "rival" : "acquaintance";
        data.adjustRelationship(getUUID(), other.getUUID(), affinityDelta, family ? 2 : 1,
                relationshipType, tick);

        String summary = family ? "Spent time with a member of my household."
                : "Spent time with another Builder.";
        if (!data.hasRecentMemory(getUUID(), "builder_social", summary, tick, 24_000L)) {
            data.addMemory(BuilderMemoryRecord.create(getUUID(), "builder_social", summary, tick, 15));
            data.addMemory(BuilderMemoryRecord.create(other.getUUID(), "builder_social",
                    summary, tick, 15));
        }
    }

    private boolean isAtHome() {
        return homePosition != null && this.blockPosition().distSqr(homePosition) <= 16.0D;
    }

    private void ensurePersonality() {
        if (personality == null) personality = BuilderPersonality.generatedFor(this.getUUID());
    }

    private void ensureSocietyDefaults() {
        if (occupation == null) occupation = BuilderOccupation.generatedFor(getUUID(), getPersonality());
        if (homePosition == null) homePosition = blockPosition().immutable();
        ensureAgeDefaults();
    }

    private void ensureAgeDefaults() {
        if (lifespanDays < 120) {
            long mixed = getUUID().getMostSignificantBits() ^ Long.rotateLeft(getUUID().getLeastSignificantBits(), 11);
            lifespanDays = 180 + (int) Math.floorMod(mixed, 181L);
        }
    }

    public void setProfileLabel(String profileLabel) {
        if (profileLabel == null || profileLabel.isBlank()) {
            this.profileLabel = "Ancient Builder";
        } else {
            String clean = profileLabel.strip();
            this.profileLabel = clean.substring(0, Math.min(64, clean.length()));
        }
        this.setCustomName(Component.literal(this.profileLabel));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(PROFILE_LABEL_KEY, getProfileLabel());
        if (specialCharacter != null) tag.putString(SPECIAL_CHARACTER_KEY, specialCharacter.name());
        if (specialAlignment != null) tag.putString(SPECIAL_ALIGNMENT_KEY, specialAlignment.name());
        tag.putBoolean("FinalWarCombatant", warCombatant);
        if (warOpponentId != null) tag.putUUID("FinalWarOpponent", warOpponentId);
        if (storyModeLeaderId != null) tag.putUUID(STORY_MODE_LEADER_KEY, storyModeLeaderId);
        ensurePersonality();
        ensureSocietyDefaults();
        CompoundTag traits = new CompoundTag();
        traits.putInt(SOCIABILITY_KEY, personality.sociability());
        traits.putInt(CURIOSITY_KEY, personality.curiosity());
        traits.putInt(DILIGENCE_KEY, personality.diligence());
        traits.putInt(CAUTION_KEY, personality.caution());
        traits.putInt(PATIENCE_KEY, personality.patience());
        tag.put(PERSONALITY_KEY, traits);

        CompoundTag storedNeeds = new CompoundTag();
        storedNeeds.putInt("Nourishment", needs.nourishment());
        storedNeeds.putInt("Energy", needs.energy());
        storedNeeds.putInt("Morale", needs.morale());
        tag.put(NEEDS_KEY, storedNeeds);
        if (householdId != null) tag.putUUID(HOUSEHOLD_KEY, householdId);
        tag.putLong(HOME_KEY, homePosition.asLong());
        tag.putString(OCCUPATION_KEY, occupation.name());
        tag.putInt(AGE_DAYS_KEY, ageDays);
        tag.putLong(LAST_AGE_DAY_KEY, lastAgeDay);
        tag.putInt(LIFESPAN_KEY, lifespanDays);
        tag.putString(FAMILY_ROLE_KEY, familyRole);
        tag.putInt(FAMILY_GENERATION_KEY, familyGeneration);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        float savedHealth = tag.getFloat("Health");
        try {
            if (tag.contains(SPECIAL_CHARACTER_KEY)) {
                specialCharacter = SpecialBuilderCharacter.valueOf(tag.getString(SPECIAL_CHARACTER_KEY));
            }
        } catch (IllegalArgumentException ignored) { specialCharacter = null; }
        try {
            if (tag.contains(SPECIAL_ALIGNMENT_KEY)) {
                specialAlignment = BuilderAlignment.valueOf(tag.getString(SPECIAL_ALIGNMENT_KEY));
            }
        } catch (IllegalArgumentException ignored) { specialAlignment = null; }
        warCombatant = tag.getBoolean("FinalWarCombatant");
        warOpponentId = tag.hasUUID("FinalWarOpponent") ? tag.getUUID("FinalWarOpponent") : null;
        storyModeLeaderId = tag.hasUUID(STORY_MODE_LEADER_KEY) ? tag.getUUID(STORY_MODE_LEADER_KEY) : null;
        // Establish special max-health attributes before vanilla restores the saved health value.
        applySpecialAttributes(false);
        super.readAdditionalSaveData(tag);
        if (specialCharacter != null && specialAlignment != null) {
            setProfileLabel(specialCharacter.displayName());
            applySpecialAttributes(false);
            if (tag.contains("Health", CompoundTag.TAG_FLOAT)) {
                setHealth(Math.min(savedHealth, getMaxHealth()));
            }
        } else if (tag.contains(PROFILE_LABEL_KEY)) {
            setProfileLabel(tag.getString(PROFILE_LABEL_KEY));
        }
        if (tag.contains(PERSONALITY_KEY, CompoundTag.TAG_COMPOUND)) {
            CompoundTag traits = tag.getCompound(PERSONALITY_KEY);
            personality = new BuilderPersonality(traits.getInt(SOCIABILITY_KEY), traits.getInt(CURIOSITY_KEY),
                    traits.getInt(DILIGENCE_KEY), traits.getInt(CAUTION_KEY), traits.getInt(PATIENCE_KEY));
        } else {
            personality = BuilderPersonality.generatedFor(this.getUUID());
        }
        if (tag.contains(NEEDS_KEY, CompoundTag.TAG_COMPOUND)) {
            CompoundTag storedNeeds = tag.getCompound(NEEDS_KEY);
            needs = new BuilderNeeds(storedNeeds.getInt("Nourishment"), storedNeeds.getInt("Energy"),
                    storedNeeds.getInt("Morale"));
        }
        householdId = tag.hasUUID(HOUSEHOLD_KEY) ? tag.getUUID(HOUSEHOLD_KEY) : null;
        homePosition = tag.contains(HOME_KEY) ? BlockPos.of(tag.getLong(HOME_KEY)) : null;
        if (tag.contains(OCCUPATION_KEY)) {
            try { occupation = BuilderOccupation.valueOf(tag.getString(OCCUPATION_KEY)); }
            catch (IllegalArgumentException ignored) { occupation = null; }
        }
        ageDays = Math.max(0, tag.getInt(AGE_DAYS_KEY));
        lastAgeDay = tag.getLong(LAST_AGE_DAY_KEY);
        lifespanDays = tag.getInt(LIFESPAN_KEY);
        familyRole = tag.contains(FAMILY_ROLE_KEY) ? tag.getString(FAMILY_ROLE_KEY) : "resident";
        familyGeneration = Math.max(0, Math.min(8, tag.getInt(FAMILY_GENERATION_KEY)));
        ensureSocietyDefaults();
    }


    /** Keeps Jesse's four Season 1 companions together without converting them into one entity. */
    private static final class StoryModeFollowJesseGoal extends Goal {
        private final BuilderEntity companion;
        private final PathNavigation navigation;
        private BuilderEntity jesse;

        private StoryModeFollowJesseGoal(BuilderEntity companion) {
            this.companion = companion;
            this.navigation = companion.getNavigation();
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (companion.storyModeLeaderId == null || companion.specialCharacter == null
                    || !companion.specialCharacter.isStoryModeCharacter()
                    || companion.specialCharacter == SpecialBuilderCharacter.JESSE
                    || !(companion.level() instanceof ServerLevel level)) return false;
            net.minecraft.world.entity.Entity leader = level.getEntity(companion.storyModeLeaderId);
            if (!(leader instanceof BuilderEntity candidate) || !candidate.isAlive()
                    || candidate.getSpecialCharacter() != SpecialBuilderCharacter.JESSE) return false;
            jesse = candidate;
            return companion.distanceToSqr(jesse) > 25.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return jesse != null && jesse.isAlive()
                    && companion.distanceToSqr(jesse) > 16.0D
                    && companion.distanceToSqr(jesse) < 96.0D * 96.0D
                    && !navigation.isDone();
        }

        @Override
        public void start() {
            if (jesse != null) navigation.moveTo(jesse, 1.08D);
        }

        @Override
        public void tick() {
            if (jesse == null) return;
            companion.getLookControl().setLookAt(jesse, 25.0F, 25.0F);
            if (companion.tickCount % 20 == 0) navigation.moveTo(jesse, 1.08D);
        }

        @Override
        public void stop() {
            navigation.stop();
            jesse = null;
        }
    }

}
