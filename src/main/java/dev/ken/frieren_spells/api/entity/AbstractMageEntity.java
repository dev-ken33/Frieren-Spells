package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.*;

public abstract class AbstractMageEntity extends PathfinderMob implements IMageEntity {

    // ■ Synched Data Definition
    private static final EntityDataAccessor<Float> DATA_MANA =
            SynchedEntityData.defineId(AbstractMageEntity.class, EntityDataSerializers.FLOAT);

    // ■ Fields
    private boolean isFlying;
    private boolean isMageInitialized = false;

    // 汎用クールダウン管理
    private final Map<ResourceLocation, Integer> spellCooldowns = new HashMap<>();

    // 詠唱管理
    @Nullable
    private ResourceLocation currentCastingSpell = null;
    private int castTicksRemaining = 0;

    // サポート魔法（ホールド・トグル）の維持管理リスト
    private final Set<ResourceLocation> activeSupportSpells = new HashSet<>();

    protected AbstractMageEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.isFlying = false;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_MANA, 100.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    public float getManaRegen() { return 0.5F; }

    protected void initializeMageAbilities() {
        this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
            AbstractManaManipulation detection = ManipulationRegistry.MANA_DETECTION.get();
            if (!cap.isUnlocked(detection)) {
                cap.unlock(detection);
            }
            if (!cap.isManaActive(detection)) {
                cap.setEffectActive(detection, true, this);
            }
        });

        if (this.getAttribute(Attributes.FOLLOW_RANGE) != null) {
            double currentDetectionRange = Math.min(128.0, 32.0 + (this.getMageLevel() * 2.0));
            Objects.requireNonNull(this.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(currentDetectionRange);
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            if (!this.isMageInitialized) {
                this.initializeMageAbilities();
                this.isMageInitialized = true;
            }

            float current = this.getMana();
            float max = this.getMaxMana();
            if (current < max) {
                float regen = this.getManaRegen();
                this.setMana(Math.min(max, current + regen));
            }

            this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> cap.tick(this));
            this.spellCooldowns.replaceAll((id, ticks) -> ticks > 0 ? ticks - 1 : 0);

            if (this.currentCastingSpell != null) {
                if (this.castTicksRemaining > 0) {
                    this.castTicksRemaining--;
                } else {
                    ResourceLocation spellToFire = this.currentCastingSpell;
                    this.currentCastingSpell = null;
                    this.executeSpell(spellToFire);
                }
            }

            if (!this.activeSupportSpells.isEmpty()) {
                for (ResourceLocation spellId : List.copyOf(this.activeSupportSpells)) {
                    AbstractSpell spell = SpellRegistry.get(spellId);
                    if (spell instanceof AbstractSupportSpell supportSpell) {
                        supportSpell.onTickCast(this.level(), this.getMageLevel(), this, false);
                    }
                }
            }
        }

        // AI側で setNoGravity が操作されている場合は、そちらの重力制御を優先
        if (!this.isNoGravity()) {
            this.setNoGravity(this.isFlying);
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Mana", this.getMana());

        if (this.currentCastingSpell != null) {
            tag.putString("CastingSpell", this.currentCastingSpell.toString());
            tag.putInt("CastTicks", this.castTicksRemaining);
        }

        ListTag cooldownList = new ListTag();
        for (Map.Entry<ResourceLocation, Integer> entry : this.spellCooldowns.entrySet()) {
            if (entry.getValue() > 0) {
                CompoundTag cdTag = new CompoundTag();
                cdTag.putString("Spell", entry.getKey().toString());
                cdTag.putInt("Ticks", entry.getValue());
                cooldownList.add(cdTag);
            }
        }
        tag.put("SpellCooldowns", cooldownList);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Mana")) {
            this.setMana(tag.getFloat("Mana"));
        }

        if (tag.contains("CastingSpell")) {
            this.currentCastingSpell = new ResourceLocation(tag.getString("CastingSpell"));
            this.castTicksRemaining = tag.getInt("CastTicks");
        }

        this.spellCooldowns.clear();
        if (tag.contains("SpellCooldowns", Tag.TAG_LIST)) {
            ListTag cooldownList = tag.getList("SpellCooldowns", Tag.TAG_COMPOUND);
            for (int i = 0; i < cooldownList.size(); i++) {
                CompoundTag cdTag = cooldownList.getCompound(i);
                ResourceLocation spellId = new ResourceLocation(cdTag.getString("Spell"));
                int ticks = cdTag.getInt("Ticks");
                this.spellCooldowns.put(spellId, ticks);
            }
        }
    }

    @Override
    public float getMana() { return this.entityData.get(DATA_MANA); }

    @Override
    public void setMana(float mana) {
        float clamped = Math.max(0, Math.min(mana, this.getMaxMana()));
        this.entityData.set(DATA_MANA, clamped);
        this.getCapability(StatusProvider.CAP).ifPresent(m -> m.setMana(clamped));
    }

    @Override
    public float getMaxMana() {
        return this.getCapability(StatusProvider.CAP)
                .map(cap -> cap.getEffectiveStatus().getMaxMana())
                .orElse(100.0F);
    }

    @Override
    public RaceType getRaceType() {
        return this.getCapability(StatusProvider.CAP).map(IStatusData::getRace).orElse(RaceType.HUMAN);
    }

    @Override
    public float getMagicAttack() {
        return this.getCapability(StatusProvider.CAP)
                .map(cap -> cap.getEffectiveStatus().getMagicAttack())
                .orElse(1.0F);
    }

    @Override
    public float getMagicDefense() {
        return this.getCapability(StatusProvider.CAP)
                .map(cap -> cap.getEffectiveStatus().getMagicDefense())
                .orElse(1.0F);
    }

    public int getMageLevel() {
        return this.getCapability(StatusProvider.CAP).map(IStatusData::getLevel).orElse(1);
    }

    @Override
    public int getSpellLevel(ResourceLocation spellId) {
        return this.getCapability(SpellProvider.CAP).map(cap -> cap.getSpellLevel(spellId)).orElse(1);
    }

    @Override
    public boolean hasManaRestriction() { return checkManaActive(ManipulationRegistry.RESTRICTION.get()); }
    @Override
    public boolean hasManaConcealment() { return checkManaActive(ManipulationRegistry.CONCEALMENT.get()); }
    @Override
    public boolean hasManaDetection() { return checkManaActive(ManipulationRegistry.MANA_DETECTION.get()); }
    @Override
    public boolean hasManaShieldActive() { return checkManaActive(ManipulationRegistry.MANA_SHIELD.get()); }
    @Override
    public boolean hasManaReinforced() { return checkManaActive(ManipulationRegistry.MANA_REINFORCEMENT.get()); }

    private boolean checkManaActive(AbstractManaManipulation manipulation) {
        return this.getCapability(ManaManipulationProvider.CAP).map(cap -> cap.isManaActive(manipulation)).orElse(false);
    }

    @Override
    public boolean startCasting(ResourceLocation spellId, int castTimeTicks, float manaCost) {
        if (this.currentCastingSpell != null || this.getMana() < manaCost) {
            return false;
        }
        this.currentCastingSpell = spellId;
        this.castTicksRemaining = castTimeTicks;
        this.setMana(this.getMana() - manaCost);
        return true;
    }

    @Override
    public void cancelCasting() {
        this.currentCastingSpell = null;
        this.castTicksRemaining = 0;
    }

    @Override
    public void setSpellCooldown(ResourceLocation spellId, int ticks) {
        this.spellCooldowns.put(spellId, ticks);
    }

    @Override
    public boolean isSpellReady(ResourceLocation spellId) {
        return this.spellCooldowns.getOrDefault(spellId, 0) <= 0;
    }

    @Override
    public boolean isCasting() { return this.currentCastingSpell != null; }

    protected void executeSpell(ResourceLocation spellId) {
        AbstractSpell spell = SpellRegistry.get(spellId);
        if (spell != null) {
            int spellLevel = this.getMageLevel();
            if (spell instanceof AbstractAttackSpell attackSpell) {
                int patternIndex = 0;
                attackSpell.onCast(this.level(), spellLevel, this, patternIndex);
            }
        }
    }

    public void spawnMagicCircle(ResourceLocation spellId, int lifeTicks) {
        if (this.level().isClientSide) return;

        Vec3 look = this.getLookAngle();
        Vec3 pos = this.getEyePosition().add(look.scale(1.5));

        dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity circle =
                new dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity(
                        dev.ken.frieren_spells.entity.ModEntities.MAGIC_CIRCLE.get(), this.level()
                );

        circle.setPos(pos.x, pos.y, pos.z);
        float scale = spellId.getPath().contains("zoltraak") ? 1.5f : 1.0f;
        circle.init(lifeTicks + 10, look, scale);
        this.level().addFreshEntity(circle);
        this.playSound(net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 1.5F);
    }

    public void startSupportSpell(ResourceLocation spellId) {
        if (this.activeSupportSpells.contains(spellId)) return;
        AbstractSpell spell = SpellRegistry.get(spellId);
        if (spell instanceof AbstractSupportSpell supportSpell) {
            this.activeSupportSpells.add(spellId);
            supportSpell.onStartCast(this.level(), this.getMageLevel(), this, false);
        }
    }

    public void endSupportSpell(ResourceLocation spellId) {
        if (!this.activeSupportSpells.contains(spellId)) return;
        AbstractSpell spell = SpellRegistry.get(spellId);
        if (spell instanceof AbstractSupportSpell supportSpell) {
            supportSpell.onEndCast(this.level(), this.getMageLevel(), this);
        }
        this.activeSupportSpells.remove(spellId);
    }

    public boolean shouldAttack(net.minecraft.world.entity.LivingEntity target) {
        if (target == null || !target.isAlive()) return false;

        boolean isTargetHidden = target.getCapability(ManaManipulationProvider.CAP)
                .map(cap -> cap.isManaActive(ManipulationRegistry.CONCEALMENT.get()))
                .orElse(false);

        if (isTargetHidden && !this.hasLineOfSight(target)) {
            if (this.distanceToSqr(target) > 64.0) {
                return false;
            }
        }

        return target.getCapability(StatusProvider.CAP).map(cap -> {
            if (cap.getRace().toString().equalsIgnoreCase("DEMON")) return true;
            return target == this.getLastAttacker();
        }).orElseGet(() -> target instanceof Enemy);
    }

    @Override
    public void setFlying(boolean flying) { this.isFlying = flying; }

    public boolean isFlying() { return this.isFlying; }

    @Override
    public List<ResourceLocation> getLearnedSpells() { return List.of(); }

    @Override
    public ResourceLocation getCurrentSpellId() { return null; }

    @Override
    public boolean hasReverseDetection() { return false; }
}