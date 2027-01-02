package com.foxenstudio.perfectparry.dummy;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.parry.ParryState;
import com.foxenstudio.perfectparry.util.ShieldUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Combat-capable Perfect Parry testing dummy.
 *
 * <p>The dummy can fight players with its own equipment, scaled by {@link DummyDifficulty} from
 * leather to enchanted netherite. It supports several combat modes (see {@link DummyMode}) and can
 * attack in training mode with full animations without dealing damage. It never dies, never loses
 * its shield durability and always uses the shared {@link com.foxenstudio.perfectparry.parry.ParryService}
 * for parries, exactly like a player.</p>
 */
public class ParryDummyEntity extends PathAwareEntity {
    /** Ticks the dummy keeps its guard up after the threat disappeared. */
    public static final int SHIELD_LOWER_DELAY_TICKS = 8;
    /** Ticks after the last damage before the dummy resets to full health. */
    public static final int HEALTH_RESET_DELAY_TICKS = 20;
    /** Pure melee reach used by the dummy (about the vanilla player reach). */
    public static final double ATTACK_REACH = 3.0;

    private static final TrackedData<Byte> DIFFICULTY =
            DataTracker.registerData(ParryDummyEntity.class, TrackedDataHandlerRegistry.BYTE);

    private final ParryState parryState = new ParryState();
    private int shieldIdleTicks;
    private int lastNamedDifficulty = -1;
    private String lastNamedMode = "";
    private long lastDamageTime = -1000L;

    private DummyMode mode = DummyMode.BALANCED;
    private boolean trainingAggressive = true;
    @Nullable
    private UUID preferredTarget;
    private long shieldDisabledUntil;
    private int attackCooldown;
    private boolean loadoutApplied;

    public ParryDummyEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.setEquipmentDropChance(slot, 0.0F);
        }
    }

    public static DefaultAttributeContainer.Builder createDummyAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 100.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.23)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 0.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(DIFFICULTY, (byte) DummyDifficulty.NORMAL.ordinal());
    }

    public ParryState getParryState() {
        return this.parryState;
    }

    // ------------------------------------------------------------------
    // Difficulty, mode and target
    // ------------------------------------------------------------------

    public DummyDifficulty getDifficulty() {
        int ordinal = this.dataTracker.get(DIFFICULTY) & 0xFF;
        DummyDifficulty[] values = DummyDifficulty.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : DummyDifficulty.NORMAL;
    }

    public void setDifficulty(DummyDifficulty difficulty) {
        DummyDifficulty value = difficulty == null ? DummyDifficulty.NORMAL : difficulty;
        this.dataTracker.set(DIFFICULTY, (byte) value.ordinal());
        this.loadoutApplied = false;
        if (this.getWorld() instanceof ServerWorld) {
            DummyEquipment.apply(this);
            this.loadoutApplied = true;
        }
        this.refreshName();
    }

    public DummyMode getMode() {
        return this.mode;
    }

    public boolean isTrainingAggressive() {
        return this.trainingAggressive;
    }

    public void setMode(DummyMode mode) {
        this.mode = mode == null ? DummyMode.BALANCED : mode;
        this.refreshName();
    }

    public void setTrainingAggressive(boolean aggressive) {
        this.trainingAggressive = aggressive;
        this.refreshName();
    }

    /** Id used for the mode part of the name and for language keys. */
    public String getModeDisplayId() {
        if (this.mode == DummyMode.TRAINING) {
            return this.trainingAggressive ? "training_aggressive" : "training_defensive";
        }
        return this.mode.getId();
    }

    @Nullable
    public UUID getPreferredTarget() {
        return this.preferredTarget;
    }

    public void setPreferredTarget(@Nullable UUID target) {
        this.preferredTarget = target;
    }

    /**
     * Returns the player the dummy currently fights: the explicit target when one is set, otherwise
     * the nearest alive, non-spectator, non-creative player within {@code range} blocks.
     */
    @Nullable
    public PlayerEntity resolveTarget(ServerWorld world, double range) {
        if (this.preferredTarget != null) {
            ServerPlayerEntity target = world.getServer().getPlayerManager().getPlayer(this.preferredTarget);
            if (target != null && target.isAlive() && !target.isSpectator() && target.getWorld() == world) {
                return target;
            }
            return null;
        }
        double best = Math.max(0.0, range) * Math.max(0.0, range);
        PlayerEntity nearest = null;
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class,
                this.getBoundingBox().expand(Math.max(0.0, range)),
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            double distance = player.squaredDistanceTo(this);
            if (distance <= best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    private void refreshName() {
        this.setCustomName(Text.literal("Parry Dummy [")
                .append(Text.translatable("perfect_parry.difficulty." + this.getDifficulty().getId()))
                .append(", ")
                .append(Text.translatable("perfect_parry.mode." + this.getModeDisplayId()))
                .append("]"));
        this.setCustomNameVisible(true);
    }

    // ------------------------------------------------------------------
    // Shield guard controls (used by the dummy brain)
    // ------------------------------------------------------------------

    public boolean isGuardRaised() {
        return ShieldUtils.isUsingShield(this);
    }

    public boolean isShieldDisabled() {
        return this.getWorld() != null && this.getWorld().getTime() < this.shieldDisabledUntil;
    }

    /** Disables the dummy's shield for {@code ticks}; the guard cannot be raised until then. */
    public void disableShield(int ticks) {
        if (ticks <= 0) {
            return;
        }
        long until = this.getWorld().getTime() + ticks;
        if (until > this.shieldDisabledUntil) {
            this.shieldDisabledUntil = until;
        }
    }

    public void startShieldGuard() {
        if (this.isShieldDisabled()) {
            return;
        }
        if (!this.getEquippedStack(EquipmentSlot.OFFHAND).isOf(Items.SHIELD)) {
            this.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        }
        if (!ShieldUtils.isUsingShield(this)) {
            this.setCurrentHand(Hand.OFF_HAND);
        }
        this.shieldIdleTicks = 0;
    }

    public void stopShieldGuard() {
        if (this.isUsingItem()) {
            this.clearActiveItem();
        }
        this.shieldIdleTicks = 0;
    }

    public int getShieldIdleTicks() {
        return this.shieldIdleTicks;
    }

    public void setShieldIdleTicks(int ticks) {
        this.shieldIdleTicks = Math.max(0, ticks);
    }

    // ------------------------------------------------------------------
    // Attacks
    // ------------------------------------------------------------------

    public int getAttackCooldown() {
        return this.attackCooldown;
    }

    public void setAttackCooldown(int ticks) {
        this.attackCooldown = Math.max(0, ticks);
    }

    /** {@return true when the target is inside the dummy's melee reach} */
    public boolean canReach(PlayerEntity target) {
        return target != null
                && this.squaredDistanceTo(target) <= ATTACK_REACH * ATTACK_REACH
                && Math.abs(target.getY() - this.getY()) <= 2.0;
    }

    /**
     * Performs one attack against a player. In training mode the attack is fully animated (arm
     * swing and sound) but deals no damage and has no other effect on the player.
     */
    public void performAttack(PlayerEntity target, ParryConfig config, boolean training) {
        this.swingHand(Hand.MAIN_HAND);
        this.setAttackCooldown(Math.max(ParryConfig.DUMMY_ATTACK_COOLDOWN_MIN, config.dummyAttackCooldownTicks));

        if (training) {
            this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 0.6F, 1.0F);
            return;
        }

        double configured = Double.isFinite(config.dummyAttackDamage) ? Math.max(0.0, config.dummyAttackDamage) : 0.0;
        float damage = (float) (configured * this.getDifficulty().getDamageMultiplier());
        if (damage > 0.0F && Float.isFinite(damage)) {
            target.damage(this.getDamageSources().mobAttack(this), damage);
            this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.8F, 1.0F);
        }
    }

    // ------------------------------------------------------------------
    // Tick
    // ------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld() instanceof ServerWorld world) {
            if (!this.loadoutApplied) {
                DummyEquipment.apply(this);
                this.loadoutApplied = true;
            }
            if (this.attackCooldown > 0) {
                this.attackCooldown--;
            }
            // The dummy can never die. It shows damage briefly, then resets to full health.
            if (this.getHealth() < this.getMaxHealth()
                    && world.getTime() - this.lastDamageTime >= HEALTH_RESET_DELAY_TICKS) {
                this.setHealth(this.getMaxHealth());
            }
            if (this.lastNamedDifficulty != this.getDifficulty().ordinal()
                    || !this.lastNamedMode.equals(this.getModeDisplayId())
                    || !this.hasCustomName()) {
                this.lastNamedDifficulty = this.getDifficulty().ordinal();
                this.lastNamedMode = this.getModeDisplayId();
                this.refreshName();
            }
            DummyParryBrain.tick(this, world);
        }
    }

    // ------------------------------------------------------------------
    // Commands support
    // ------------------------------------------------------------------

    /** Restores full health immediately. */
    public void healToFull() {
        this.lastDamageTime = this.getWorld().getTime();
        this.setHealth(this.getMaxHealth());
        this.stopShieldGuard();
        this.parryState.reset();
    }

    /** Resets combat state, target, mode and difficulty to the configured defaults. */
    public void resetDummy(ParryConfig config) {
        this.stopShieldGuard();
        this.clearActiveItem();
        this.parryState.reset();
        this.shieldDisabledUntil = 0;
        this.attackCooldown = 0;
        this.preferredTarget = null;
        this.trainingAggressive = true;
        this.mode = config.dummyDefaultMode == null ? DummyMode.BALANCED : config.dummyDefaultMode;
        this.lastDamageTime = this.getWorld().getTime();
        this.setHealth(this.getMaxHealth());
        this.setDifficulty(config.dummyDefaultDifficulty);
        this.refreshName();
    }

    // ------------------------------------------------------------------
    // Test dummy guarantees
    // ------------------------------------------------------------------

    /** Never lets health drop below 1, so the dummy cannot be killed during testing. */
    @Override
    protected void applyDamage(DamageSource source, float amount) {
        float allowed = Math.min(amount, Math.max(0.0F, this.getHealth() - 1.0F));
        if (allowed > 0.0F && Float.isFinite(allowed)) {
            super.applyDamage(source, allowed);
            this.lastDamageTime = this.getWorld().getTime();
        }
    }

    /** The dummy never loses or breaks its shield durability. */
    @Override
    public void damageShield(float amount) {
    }

    @Override
    protected void dropEquipment(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        // Never drop equipment.
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    protected boolean isDisallowedInPeaceful() {
        return false;
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void pushAwayFrom(Entity entity) {
    }

    @Override
    public void takeKnockback(double strength, double x, double z) {
        // Remains stationary.
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("PerfectParryDifficulty", this.getDifficulty().getId());
        nbt.putString("PerfectParryMode", this.mode.getId());
        nbt.putBoolean("PerfectParryTrainingAggressive", this.trainingAggressive);
        if (this.preferredTarget != null) {
            nbt.putString("PerfectParryTarget", this.preferredTarget.toString());
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        DummyDifficulty difficulty = nbt.contains("PerfectParryDifficulty", NbtElement.STRING_TYPE)
                ? DummyDifficulty.fromId(nbt.getString("PerfectParryDifficulty"))
                : DummyDifficulty.NORMAL;
        this.mode = nbt.contains("PerfectParryMode", NbtElement.STRING_TYPE)
                ? DummyMode.fromId(nbt.getString("PerfectParryMode"))
                : DummyMode.BALANCED;
        this.trainingAggressive = !nbt.contains("PerfectParryTrainingAggressive", NbtElement.BYTE_TYPE)
                || nbt.getBoolean("PerfectParryTrainingAggressive");
        this.preferredTarget = null;
        if (nbt.contains("PerfectParryTarget", NbtElement.STRING_TYPE)) {
            try {
                this.preferredTarget = UUID.fromString(nbt.getString("PerfectParryTarget"));
            } catch (IllegalArgumentException ignored) {
                this.preferredTarget = null;
            }
        }
        this.loadoutApplied = false;
        this.setDifficulty(difficulty);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.stopShieldGuard();
        this.parryState.reset();
        super.remove(reason);
    }
}
