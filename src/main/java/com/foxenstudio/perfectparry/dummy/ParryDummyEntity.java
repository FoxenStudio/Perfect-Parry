package com.foxenstudio.perfectparry.dummy;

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
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Dedicated Perfect Parry testing dummy.
 *
 * <p>It is a testing tool, not regular gameplay content: it stands still, carries a vanilla shield,
 * never attacks, cannot die and never damages the player. It attempts Perfect Parries through the
 * exact same {@link ParryState} / {@link com.foxenstudio.perfectparry.parry.ParryService} code path
 * as players; only its timing window is scaled by its {@link DummyDifficulty}.</p>
 */
public class ParryDummyEntity extends PathAwareEntity {
    /** Ticks the dummy keeps its guard up after the threat disappeared. */
    public static final int SHIELD_LOWER_DELAY_TICKS = 8;
    /** Ticks after the last damage before the dummy resets to full health. */
    public static final int HEALTH_RESET_DELAY_TICKS = 20;

    private static final TrackedData<Byte> DIFFICULTY =
            DataTracker.registerData(ParryDummyEntity.class, TrackedDataHandlerRegistry.BYTE);

    private final ParryState parryState = new ParryState();
    private int shieldIdleTicks;
    private int lastNamedDifficulty = -1;
    private long lastDamageTime = -1000L;

    public ParryDummyEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.setCanPickUpLoot(false);
        this.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0F);
        this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static DefaultAttributeContainer.Builder createDummyAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 100.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 0.0)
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
    // Difficulty
    // ------------------------------------------------------------------

    public DummyDifficulty getDifficulty() {
        int ordinal = this.dataTracker.get(DIFFICULTY) & 0xFF;
        DummyDifficulty[] values = DummyDifficulty.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : DummyDifficulty.NORMAL;
    }

    public void setDifficulty(DummyDifficulty difficulty) {
        DummyDifficulty value = difficulty == null ? DummyDifficulty.NORMAL : difficulty;
        this.dataTracker.set(DIFFICULTY, (byte) value.ordinal());
        this.lastNamedDifficulty = value.ordinal();
        this.refreshName(value);
    }

    private void refreshName(DummyDifficulty difficulty) {
        this.setCustomName(Text.literal("Parry Dummy [")
                .append(Text.translatable("perfect_parry.difficulty." + difficulty.getId()))
                .append("]"));
        this.setCustomNameVisible(true);
    }

    // ------------------------------------------------------------------
    // Shield guard controls (used by the dummy brain)
    // ------------------------------------------------------------------

    public boolean isGuardRaised() {
        return ShieldUtils.isUsingShield(this);
    }

    public void startShieldGuard() {
        this.ensureEquipment();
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

    private void ensureEquipment() {
        if (!this.getEquippedStack(EquipmentSlot.OFFHAND).isOf(Items.SHIELD)) {
            this.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        }
        if (!this.getEquippedStack(EquipmentSlot.MAINHAND).isEmpty()) {
            this.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    // ------------------------------------------------------------------
    // Tick
    // ------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld() instanceof ServerWorld world) {
            this.ensureEquipment();
            // The dummy can never die. It shows damage briefly, then resets to full health.
            if (this.getHealth() < this.getMaxHealth()
                    && world.getTime() - this.lastDamageTime >= HEALTH_RESET_DELAY_TICKS) {
                this.setHealth(this.getMaxHealth());
            }
            if (this.lastNamedDifficulty != this.getDifficulty().ordinal() || !this.hasCustomName()) {
                this.lastNamedDifficulty = this.getDifficulty().ordinal();
                this.refreshName(this.getDifficulty());
            }
            DummyParryBrain.tick(this, world);
        }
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

    /** The dummy never loses or breaks its shield. */
    @Override
    public void damageShield(float amount) {
    }

    @Override
    protected void dropEquipment(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        // Never drop the shield.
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
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        DummyDifficulty difficulty = nbt.contains("PerfectParryDifficulty", NbtElement.STRING_TYPE)
                ? DummyDifficulty.fromId(nbt.getString("PerfectParryDifficulty"))
                : DummyDifficulty.NORMAL;
        this.setDifficulty(difficulty);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.stopShieldGuard();
        this.parryState.reset();
        super.remove(reason);
    }
}
