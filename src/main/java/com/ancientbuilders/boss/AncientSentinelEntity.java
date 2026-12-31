package com.ancientbuilders.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Encounter-system prototype with six configurable combat patterns and a native boss bar. */
public final class AncientSentinelEntity extends Monster {
    private static final String VARIANT_KEY = "AncientSentinelVariant";
    private static final EntityDataAccessor<Integer> SPECIAL_ATTACK_TICKS = SynchedEntityData.defineId(
            AncientSentinelEntity.class, EntityDataSerializers.INT);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("Ancient Sentinel"), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private int variant;
    private BossCombatProfile combatProfile;
    private boolean negotiated;
    private boolean awakenedPhase;
    private boolean finalPhase;

    public AncientSentinelEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.variant = this.random.nextInt(BossCombatProfile.count());
        applyCombatProfile(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPECIAL_ATTACK_TICKS, 0);
    }

    public int getSpecialAttackTicks() {
        return getEntityData().get(SPECIAL_ATTACK_TICKS);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 235.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.37D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.ARMOR, 19.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return false; }

    public int getVariant() { return variant; }
    public BossCombatProfile getCombatProfile() { return combatProfile; }
    public boolean isNegotiated() { return negotiated; }

    public void resolveNegotiated() {
        negotiated = true;
        setNoAi(true);
        setTarget(null);
        setInvulnerable(true);
        bossEvent.setName(Component.literal("Resolved: " + combatProfile.displayName()));
        bossEvent.setProgress(0.0F);
    }

    public void setVariant(int variant) {
        this.variant = Math.floorMod(variant, BossCombatProfile.count());
        applyCombatProfile(false);
    }

    private void applyCombatProfile(boolean refillHealth) {
        combatProfile = BossCombatProfile.forVariant(variant);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(combatProfile.maxHealth());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(combatProfile.movementSpeed());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(combatProfile.attackDamage());
        getAttribute(Attributes.ARMOR).setBaseValue(combatProfile.armor());
        bossEvent.setName(Component.literal(combatProfile.displayName()));
        if (refillHealth) setHealth(getMaxHealth());
        else if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        int remainingAnimation = getEntityData().get(SPECIAL_ATTACK_TICKS);
        if (remainingAnimation > 0) getEntityData().set(SPECIAL_ATTACK_TICKS, remainingAnimation - 1);
        if (!isAlive() || negotiated) return;
        updateEncounterPhases();
        if (combatProfile == null || !(getTarget() instanceof Player target)
                || distanceToSqr(target) > combatProfile.specialRadius() * combatProfile.specialRadius() * 4.0D) return;

        // The 18-tick visual timeline starts 11 ticks before the server-authoritative hit.
        // SynchedEntityData carries the countdown to clients, so renderers never guess the target.
        int attackCycle = Math.floorMod(tickCount, combatProfile.specialCooldownTicks());
        if (attackCycle == combatProfile.specialCooldownTicks() - 11) {
            getEntityData().set(SPECIAL_ATTACK_TICKS, 18);
        }
        if (attackCycle == 0) performSpecialAttack();
    }

    private void updateEncounterPhases() {
        float healthRatio = getHealth() / Math.max(1.0F, getMaxHealth());
        if (!awakenedPhase && healthRatio <= 0.65F) {
            awakenedPhase = true;
            switch (variant) {
                case 0 -> addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 220, 0));
                case 1 -> addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 220, 0));
                case 2 -> addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 0));
                case 3 -> {
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 220, 0));
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0));
                }
                case 4 -> addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180, 0));
                default -> addEffect(new MobEffectInstance(MobEffects.JUMP, 220, 1));
            }
            bossEvent.setName(Component.literal(combatProfile.displayName() + " — Awakened"));
            announcePhase("The ancient trial changes its rhythm.");
        }
        if (!finalPhase && healthRatio <= 0.30F) {
            finalPhase = true;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 0));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 0));
            bossEvent.setName(Component.literal(combatProfile.displayName() + " — Final Phase"));
            announcePhase("The trial enters its final phase.");
        }
    }

    private void announcePhase(String message) {
        for (Player player : level().getEntitiesOfClass(Player.class,
                getBoundingBox().inflate(48.0D), Player::isAlive)) {
            player.sendSystemMessage(Component.literal(message));
        }
    }

    private void performSpecialAttack() {
        for (Player player : level().getEntitiesOfClass(Player.class,
                getBoundingBox().inflate(combatProfile.specialRadius()), Player::isAlive)) {
            float damage = combatProfile.specialDamage();
            switch (variant) {
                case 0 -> { // Force pulse
                    player.hurt(damageSources().mobAttack(this), damage);
                    player.knockback(1.4D, player.getX() - getX(), player.getZ() - getZ());
                }
                case 1 -> { // Heat pulse
                    player.hurt(damageSources().mobAttack(this), damage);
                    player.setSecondsOnFire(5);
                }
                case 2 -> { // Binding pulse
                    player.hurt(damageSources().mobAttack(this), damage * 0.75F);
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 1));
                }
                case 3 -> { // Disruption pulse
                    player.hurt(damageSources().mobAttack(this), damage);
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                }
                case 4 -> { // Recovery pulse
                    player.hurt(damageSources().mobAttack(this), damage * 0.65F);
                    heal((float) Math.min(14.0D, getMaxHealth() * 0.06D));
                }
                default -> { // Stagger pulse
                    player.hurt(damageSources().mobAttack(this), damage);
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
                    player.knockback(0.8D, player.getX() - getX(), player.getZ() - getZ());
                }
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossEvent.setProgress(Math.max(0.0F, Math.min(1.0F, getHealth() / getMaxHealth())));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(VARIANT_KEY, variant);
        tag.putBoolean("Negotiated", negotiated);
        tag.putBoolean("AwakenedPhase", awakenedPhase);
        tag.putBoolean("FinalPhase", finalPhase);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(VARIANT_KEY)) setVariant(tag.getInt(VARIANT_KEY));
        awakenedPhase = tag.getBoolean("AwakenedPhase");
        finalPhase = tag.getBoolean("FinalPhase");
        if (tag.getBoolean("Negotiated")) resolveNegotiated();
    }
}
