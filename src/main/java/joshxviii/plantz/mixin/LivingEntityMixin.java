package joshxviii.plantz.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;
import joshxviii.plantz.*;
import joshxviii.plantz.compat.ValueInput;
import joshxviii.plantz.compat.ValueOutput;
import joshxviii.plantz.effect.PaintedMobEffect;
import joshxviii.plantz.effect.PazMobEffectHooks;
import joshxviii.plantz.entity.plant.Plant;
import joshxviii.plantz.entity.plant.Pumpkin;
import joshxviii.plantz.entity.zombie.PazZombie;
import joshxviii.plantz.item.DuckTubeItem;
import joshxviii.plantz.raid.CompletedWave;
import joshxviii.plantz.raid.GardenHeroRewards;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;

import static joshxviii.plantz.PazDataSerializers.DATA_PAINT_COLORS;

@Mixin(LivingEntity.class)
abstract public class LivingEntityMixin implements PlantHeadAttachment, GardenHeroRewards, joshxviii.plantz.item.RailGrindHolder {

    @Unique
    private joshxviii.plantz.item.RailGrindState plantz$grindState = null;

    @Override
    public joshxviii.plantz.item.RailGrindState plantz$getGrindState() { return plantz$grindState; }

    @Override
    public void plantz$setGrindState(joshxviii.plantz.item.RailGrindState value) { plantz$grindState = value; }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void plantz$railGrind(Vec3 input, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isControlledByLocalInstance() && joshxviii.plantz.item.RailGrinding.tick(self)) ci.cancel();
    }


    @Unique
    private static final EntityDataAccessor<Boolean> DATA_HYPNO_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> DATA_CHILL_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> DATA_FROZEN_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> DATA_BUTTER_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    /** NBT compound keys must be strings, so the colour keys are stored as decimal strings. */
    @Unique
    private static final Codec<Map<Integer, Integer>> PAINTED_COLORS_CODEC = Codec.unboundedMap(Codec.STRING.xmap(Integer::parseInt, String::valueOf), Codec.INT);
    @Unique
    private static final EntityDataAccessor<Map<Integer, Integer>> DATA_PAINTED_COLORS = SynchedEntityData.defineId(LivingEntity.class, DATA_PAINT_COLORS);

    @Unique
    private static final EntityDataAccessor<Integer> DATA_HEAD_PLANT_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.INT);

    @Shadow
    public abstract boolean hasEffect(Holder<MobEffect> effect);

    @Shadow
    public abstract @Nullable MobEffectInstance getEffect(Holder<MobEffect> effect);

    /** Transient, non-authoritative pointer to the worn plant; see {@link PlantHeadAttachment}. */
    @Unique
    private @Nullable Plant plantz$wornPlant = null;
    /** Serialized worn plant waiting to be spawned (after loading, dimension change, ...). */
    @Unique
    private CompoundTag plantz$pendingPlant = new CompoundTag();

    @Unique
    private List<CompletedWave> completedRaidWaveList = List.of();

    @Override
    public @Nullable Plant plantz$getPlantPointer() {
        return plantz$wornPlant;
    }

    @Override
    public void plantz$setPlantPointer(@Nullable Plant value) {
        plantz$wornPlant = value;
        ((Entity) (Object) this).getEntityData().set(DATA_HEAD_PLANT_ID, value == null ? -1 : value.getId());
    }

    @Override
    public int plantz$getPlantId() {
        return ((Entity) (Object) this).getEntityData().get(DATA_HEAD_PLANT_ID);
    }

    @Override
    public @NotNull CompoundTag plantz$getPendingPlant() {
        return plantz$pendingPlant;
    }

    @Override
    public void plantz$setPendingPlant(@NotNull CompoundTag value) {
        plantz$pendingPlant = value;
    }

    @Override
    public @NotNull List<CompletedWave> plantz$getWaveList() {
        return completedRaidWaveList;
    }

    @Override
    public void plantz$setWaveList(@NotNull List<CompletedWave> value) {
        completedRaidWaveList = value;
    }

    // read through LivingEntityAccessor's invokers
    @Unique
    private boolean plantz$hypnoFlag() {
        return ((Entity) (Object) this).getEntityData().get(DATA_HYPNO_ID);
    }
    @Unique
    private boolean plantz$chillFlag() {
        return ((Entity) (Object) this).getEntityData().get(DATA_CHILL_ID);
    }
    @Unique
    private boolean plantz$frozenFlag() {
        return ((Entity) (Object) this).getEntityData().get(DATA_FROZEN_ID);
    }
    @Unique
    private boolean plantz$butterFlag() {
        return ((Entity) (Object) this).getEntityData().get(DATA_BUTTER_ID);
    }
    @Unique
    private Map<Integer, Integer> plantz$paintedColors() {
        return ((Entity) (Object) this).getEntityData().get(DATA_PAINTED_COLORS);
    }

    @Unique
    private boolean prevFloatTag = false;
    @Unique
    private float prevWaterMalus = 0f;

    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void plantz$dropBrainFromZombie(ServerLevel level, DamageSource source, CallbackInfo ci) {
        PazZombie.Companion.brainDropChance((LivingEntity) (Object) this, level, source);
    }

    @Inject(method = "onEquipItem", at = @At("TAIL"))
    private void plantz$checkFloatTag(EquipmentSlot slot, ItemStack oldStack, ItemStack stack, CallbackInfo ci) {
        if ((LivingEntity) (Object) this instanceof PathfinderMob mob) {
            if (stack.is(PazItems.DUCKY_TUBE) && slot == EquipmentSlot.LEGS) {
                prevFloatTag = mob.getNavigation().canFloat();
                prevWaterMalus = mob.getPathfindingMalus(PathType.WATER);
                mob.getNavigation().setCanFloat(true);
            }
            else if (oldStack.is(PazItems.DUCKY_TUBE) && slot == EquipmentSlot.LEGS) {
                mob.getNavigation().setCanFloat(prevFloatTag);
                mob.setPathfindingMalus(PathType.WATER, 0.0F);
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void plantz$tickWornPlant(CallbackInfo ci) {
        PlantHeadAttachment.tickWearer((LivingEntity) (Object) this);
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void plantz$applyDuckyTubeBuoyancy(CallbackInfo ci) {
        DuckTubeItem.Companion.floatOnWater((LivingEntity) (Object) this);
    }

    @Inject(method = "defineSynchedData", at = @At(value = "TAIL"))
    public void defineData(SynchedEntityData.Builder entityData, CallbackInfo ci) {
        entityData.define(DATA_HEAD_PLANT_ID, -1);
        entityData.define(DATA_HYPNO_ID, false);
        entityData.define(DATA_CHILL_ID, false);
        entityData.define(DATA_FROZEN_ID, false);
        entityData.define(DATA_BUTTER_ID, false);
        entityData.define(DATA_PAINTED_COLORS, new HashMap<>());
    }
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void saveCustomFlags(CompoundTag tag, CallbackInfo ci) {
        var self = (LivingEntity) (Object) this;
        ValueOutput output = ValueOutput.of(tag, self.registryAccess());
        output.putBoolean("plantz:IsHypnotized", self.getEntityData().get(DATA_HYPNO_ID));
        output.putBoolean("plantz:IsChilled", self.getEntityData().get(DATA_CHILL_ID));
        output.putBoolean("plantz:IsFrozen", self.getEntityData().get(DATA_FROZEN_ID));
        output.putBoolean("plantz:IsButtered", self.getEntityData().get(DATA_BUTTER_ID));
        output.store("plantz:PaintedColor", PAINTED_COLORS_CODEC, self.getEntityData().get(DATA_PAINTED_COLORS));
        CompoundTag wornPlant = PlantHeadAttachment.dataToSave(self);
        if (wornPlant != null) output.store("plantz:AttachedPlant", CompoundTag.CODEC, wornPlant);
        if (self instanceof ServerPlayer) output.store("plantz:CompletedWaveList", Codec.list(CompletedWave.Companion.getCODEC()), this.plantz$getWaveList());
    }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void loadCustomFlags(CompoundTag tag, CallbackInfo ci) {
        var self = (LivingEntity) (Object) this;
        ValueInput input = ValueInput.of(tag, self.registryAccess());
        self.getEntityData().set(DATA_HYPNO_ID, input.getBooleanOr("plantz:IsHypnotized", false));
        self.getEntityData().set(DATA_CHILL_ID, input.getBooleanOr("plantz:IsChilled", false));
        self.getEntityData().set(DATA_FROZEN_ID, input.getBooleanOr("plantz:IsFrozen", false));
        self.getEntityData().set(DATA_BUTTER_ID, input.getBooleanOr("plantz:IsButtered", false));
        self.getEntityData().set(DATA_PAINTED_COLORS, input.read("plantz:PaintedColor", PAINTED_COLORS_CODEC).orElseGet(HashMap::new));
        // spawned on the next server tick by PlantHeadAttachment.tickWearer
        plantz$setPendingPlant(input.read("plantz:AttachedPlant", CompoundTag.CODEC).orElseGet(CompoundTag::new));
        if (self instanceof ServerPlayer) {
            plantz$setWaveList(input.read("plantz:CompletedWaveList", Codec.list(CompletedWave.Companion.getSAVE_CODEC())).map(java.util.ArrayList::new).orElseGet(java.util.ArrayList::new));
        }
        // Fix (upstream too): the flags above mirror active effects, which LivingEntity has just loaded, so derive them
        // from the effects. The old int-keyed map codec could never be written to NBT, so paint was lost on reload.
        if (!self.level().isClientSide()) updateEffects();

        if (self instanceof PathfinderMob mob) {
            prevFloatTag = mob.getNavigation().canFloat();
            prevWaterMalus = mob.getPathfindingMalus(PathType.WATER);
            if (mob.getItemBySlot(EquipmentSlot.LEGS).is(PazItems.DUCKY_TUBE)) {
                mob.getNavigation().setCanFloat(true);
                mob.setPathfindingMalus(PathType.WATER, 0.0F);
            }
        }
    }

    @Inject(method = "onEffectAdded", at = @At(value = "TAIL"))
    public void onHypnoAdded(MobEffectInstance effect, Entity source, CallbackInfo ci) {
        updateEffects();
        // 26.1 Fabric API MobEffect.onEffectAdded(instance, entity)
        if (effect.getEffect().value() instanceof PazMobEffectHooks hooks) hooks.onEffectAdded(effect, (LivingEntity) (Object) this);
    }

    // 26.1 Fabric API MobEffect.onEffectStarted(instance, entity): runs where vanilla calls MobEffectInstance.onEffectStarted
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;onEffectStarted(Lnet/minecraft/world/entity/LivingEntity;)V", shift = At.Shift.AFTER))
    public void plantz$onEffectStarted(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (effect.getEffect().value() instanceof PazMobEffectHooks hooks) hooks.onEffectStarted(effect, (LivingEntity) (Object) this);
    }

    // 26.1 onEffectsRemoved(Collection) -> 1.21.1 onEffectRemoved(MobEffectInstance), called per effect
    // (removeAllEffects calls it before the effect leaves the map, so the removed effect is excluded explicitly)
    @Inject(method = "onEffectRemoved", at = @At(value = "TAIL"))
    public void onHypnoRemoved(MobEffectInstance effect, CallbackInfo ci) {
        updateEffects(effect);
        // 26.1 Fabric API MobEffect.onEffectRemoved(instance, entity)
        if (effect.getEffect().value() instanceof PazMobEffectHooks hooks) hooks.onEffectRemoved(effect, (LivingEntity) (Object) this);
    }
    @Unique
    public void updateEffects() {
        updateEffects(null);
    }
    @Unique
    private boolean plantz$hasEffectExcept(Holder<MobEffect> effect, @Nullable MobEffectInstance removed) {
        return this.hasEffect(effect) && (removed == null || !removed.is(effect));
    }
    @Unique
    public void updateEffects(@Nullable MobEffectInstance removed) {
        var self = (LivingEntity) (Object) this;

        self.getEntityData().set(DATA_HYPNO_ID, plantz$hasEffectExcept(PazEffects.HYPNOTIZE, removed));
        self.getEntityData().set(DATA_CHILL_ID, plantz$hasEffectExcept(PazEffects.CHILLED, removed));
        self.getEntityData().set(DATA_FROZEN_ID, plantz$hasEffectExcept(PazEffects.FROZEN, removed));
        self.getEntityData().set(DATA_BUTTER_ID, plantz$hasEffectExcept(PazEffects.BUTTERED, removed));
        Map<Integer, Integer> colors = PaintedMobEffect.getPaintColors(self);
        if (removed != null && removed.getEffect().value() instanceof PaintedMobEffect painted && self.hasEffect(removed.getEffect())) {
            colors = new HashMap<>(colors);
            colors.remove(painted.getPaintColor());
        }
        self.getEntityData().set(DATA_PAINTED_COLORS, colors);
    }

    @Inject(method = "canBeAffected", at = @At(value = "RETURN"), cancellable = true)
    public void immuneToHypnosisOrFreeze(MobEffectInstance newEffect, CallbackInfoReturnable<Boolean> cir) {
        var entity = (LivingEntity) (Object) this;
        if (newEffect.is(PazEffects.HYPNOTIZE)) {
            cir.setReturnValue(!entity.getType().is(PazTags.EntityTypes.CANNOT_HYPNOTIZE));
        }
        if (newEffect.is(PazEffects.CHILLED) || newEffect.is(PazEffects.FROZEN)) {
            cir.setReturnValue(entity.canFreeze());
        }
        updateEffects();
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At(value = "RETURN"), cancellable = true)
    public void noStopAttackingEffects(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (this.hasEffect(PazEffects.FROZEN) || this.hasEffect(PazEffects.BUTTERED)) {
            cir.setReturnValue(false);
        }
        if (this.hasEffect(PazEffects.HYPNOTIZE) && (target instanceof Plant || target instanceof Player || target.hasEffect(PazEffects.HYPNOTIZE))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "onEffectUpdated", at = @At("TAIL"))
    public void updateEffect(CallbackInfo ci) {
        updateEffects();
    }

    // 26.1 hurtServer -> 1.21.1 hurt (server side only, like hurtServer)
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    public void plantz$pumpkinTanksWearerDamage(DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        var self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) return;
        if (source.is(PazTags.DamageTypes.BYPASSES_PUMPKIN_ARMOR)) return;
        if (!(PlantHeadAttachment.wornPlant(self) instanceof Pumpkin pumpkin)) return;
        self.playSound(SoundEvents.WOOD_HIT, 0.5f, 1.0f);
        cir.setReturnValue(pumpkin.hurt(source, damage));
        cir.cancel();
    }

    // 26.1 hurtServer -> 1.21.1 hurt (server side only, like hurtServer)
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    public void ownerIgnorePlantAttacks(DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        var self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) return;
        var sourceEntity = source.getEntity();
        var directEntity = source.getDirectEntity();
        if (source.is(DamageTypes.LIGHTNING_BOLT)) self.addEffect(new MobEffectInstance(PazEffects.ELECTRIFIED, 300, 1));
        if (source.is(PazTags.DamageTypes.IS_ELECTRIC) && self.getType().is(PazTags.EntityTypes.IMMUNE_TO_ELECTRICITY)) {
            cir.setReturnValue(false);
            cir.cancel();
        }
        if (sourceEntity instanceof Plant plant) {
            if (plant.hasSameOwner(self)) {
                cir.setReturnValue(false);
                cir.cancel();
            }
        }
        else if (directEntity instanceof Plant plant) {
            if (plant.hasSameOwner(self)) {
                cir.setReturnValue(false);
                cir.cancel();
            }
        }
    }

    // 26.1 blockedByItem: blocked attackers aren't knocked back
    @Inject(method = "blockedByShield", at = @At("HEAD"), cancellable = true)
    private void plantz$preventKnockbackWhileBlocking(LivingEntity defender, CallbackInfo ci) {
        ci.cancel();
    }

    /** 26.3's minecraft:friction_modifier, which roller skates lower so the wearer glides unless sneaking. */
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    private float plantz$skateFriction(float friction) {
        return joshxviii.plantz.item.RollerSkatesItem.Companion.applyFrictionModifier((LivingEntity) (Object) this, friction);
    }

    /** 26.1 ticks every mob's equipment (EntityEquipment.tick); 1.21.1 only ticks player inventories, so the mod's own worn items tick here for mobs. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void plantz$tickModEquipment(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof net.minecraft.world.entity.player.Player) return;
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            net.minecraft.world.item.ItemStack stack = self.getItemBySlot(slot);
            if (!stack.isEmpty() && joshxviii.plantz.PazMain.MODID.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
                stack.inventoryTick(self.level(), self, -1, slot == net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
        }
    }

}
