package joshxviii.plantz.entity.zombie

import net.minecraft.world.item.DyeColor
import net.minecraft.nbt.CompoundTag
import joshxviii.plantz.PazDataSerializers.BROWN_COAT_VARIANT
import joshxviii.plantz.PazEntities
import joshxviii.plantz.PazServerParticles
import joshxviii.plantz.PazSounds
import joshxviii.plantz.PazTags
import joshxviii.plantz.dropAllLeashConnections
import joshxviii.plantz.entity.ZombieEquipment.equipZombieEquipment
import joshxviii.plantz.raid.BossType
import joshxviii.plantz.raid.WaveType
import net.minecraft.network.chat.Component
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.StructureTags
import net.minecraft.util.RandomSource
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.entity.*
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import joshxviii.plantz.compat.ValueInput
import joshxviii.plantz.compat.ValueOutput
import kotlin.jvm.optionals.getOrDefault

class BrownCoat(type: EntityType<out BrownCoat>, level: Level) : PazZombie(type, level) {
    companion object {
        val DATA_VARIANT_ID: EntityDataAccessor<BrownCoatVariant> = SynchedEntityData.defineId(BrownCoat::class.java, BROWN_COAT_VARIANT)
    }

    init {
        xpReward = 3
    }

    // 26.3 added and removed the goal with the flag. 1.21.1 keeps goals in a fastutil set that breaks when the goal
    // removes itself while the goals tick, so the goal stays once added and checks the flag instead.
    var transformationTrap: Boolean = false
        set(value) {
            if (value == field) return
            field = value
            if (value && !trapGoalAdded) {
                trapGoalAdded = true
                goalSelector.addGoal(1, transformationTrapGoal)
            }
        }
    private var trapGoalAdded = false
    private val transformationTrapGoal = TransformationTrapGoal()

    private inner class TransformationTrapGoal : Goal() {
        override fun canUse(): Boolean = transformationTrap && level().hasNearbyAlivePlayer(x, y, z, 10.0)
        override fun tick() {
            val level = level() as? ServerLevel ?: return
            transformationTrap = false
            EntityType.LIGHTNING_BOLT.create(level)?.let { bolt -> bolt.moveTo(x, y, z); bolt.setVisualOnly(true); level.addFreshEntity(bolt) }
            convertToSuperBrainz()
        }
    }

    var variant: BrownCoatVariant
        get() = this.entityData.get(DATA_VARIANT_ID)
        set(value) = this.entityData.set(DATA_VARIANT_ID, value)

    override fun defineSynchedData(entityData: SynchedEntityData.Builder) {
        super.defineSynchedData(entityData)
        entityData.define(DATA_VARIANT_ID, BrownCoatVariant.getDefault())
    }

    override fun tick() {
        super.tick()
        if (transformationTrap && tickCount % 6 == 0) (level() as? ServerLevel)?.sendParticles(PazServerParticles.ELECTRIFIED, x, y+bbHeight*0.5, z, 1, 0.25, bbHeight*0.15, 0.25, 0.0)// 26.1 force flags: not on 1.21.1
    }

    override fun doHurtTarget(target: Entity): Boolean {
        val result = super.doHurtTarget(target)
        return result
    }

    override fun thunderHit(level: ServerLevel, lightningBolt: LightningBolt) {
        super.thunderHit(level, lightningBolt)
        //if (transformationTrap) convertToSuperBrainz()
    }

    fun convertToSuperBrainz() {
        dropAllLeashConnections(null)
        convertToSingle(PazEntities.SUPER_BRAINZ, keepEquipment = true, preserveCanPickUpLoot = true) {
            it.playSound(SoundEvents.ZOMBIE_VILLAGER_CONVERTED)// TODO custom sounds
            it.playSound(PazSounds.SUPER_BRAINZ_HURT, 3f, 0.9f)
            it.heal(it.maxHealth)
            it.isFlying = isFlying
        }
    }

    override fun isBaby(): Boolean = isBabyZombie()
    override fun populateDefaultEquipmentSlots(random: RandomSource, difficulty: DifficultyInstance) {
        randomEquip(random, difficulty)
    }

    override fun addAdditionalSaveData(tag: CompoundTag) {
        super.addAdditionalSaveData(tag)
        val output = ValueOutput.of(tag, registryAccess())
        output.store("variant", BrownCoatVariant.CODEC, variant)
        output.putBoolean("transformation_trap", transformationTrap)
    }

    override fun readAdditionalSaveData(tag: CompoundTag) {
        super.readAdditionalSaveData(tag)
        val input = ValueInput.of(tag, registryAccess())
        variant = input.read<BrownCoatVariant>("variant", BrownCoatVariant.CODEC).getOrDefault(BrownCoatVariant.getDefault())
        transformationTrap = input.getBooleanOr("transformation_trap", false)
    }

    override fun canFreeze(): Boolean {
        return if (variant == BrownCoatVariant.SNOWCOAT) false
        else super.canFreeze()
    }

    fun spawnWithBalloons() {
        var balloonCount = random.nextIntBetweenInclusive(2,3)
        if (variant == BrownCoatVariant.BROWNCOAT && random.nextFloat() < 0.33) {
            variant = BrownCoatVariant.BALLOON
            balloonCount+=2
        }
        val balloonColors = when (variant) {
            BrownCoatVariant.DESERT -> listOf(DyeColor.ORANGE, DyeColor.BROWN)
            BrownCoatVariant.SNOWCOAT -> listOf(DyeColor.LIGHT_BLUE, DyeColor.WHITE)
            BrownCoatVariant.BUCCANEER -> listOf(DyeColor.BLACK, DyeColor.RED)
            else -> listOf(DyeColor.RED, DyeColor.YELLOW, DyeColor.BLUE)
        }
        spawnBalloons(balloonCount, balloonColors)
    }

    override fun onSpawnedFromItem() {
        if (variant == BrownCoatVariant.BALLOON) spawnWithBalloons()
        if (variant == BrownCoatVariant.BUCCANEER) WaveType.configurePirateInvasion(this)
    }

    override fun getTypeName(): Component {
        return if (variant != BrownCoatVariant.BROWNCOAT) Component.translatable("entity.plantz.browncoat.variant.${variant.name.lowercase()}")
        else super.getTypeName()
    }

    override fun finalizeSpawn(
        level: ServerLevelAccessor,
        difficulty: DifficultyInstance,
        spawnReason: MobSpawnType,
        groupData: SpawnGroupData?
    ): SpawnGroupData? {
        val data = super.finalizeSpawn(level, difficulty, spawnReason, groupData)
        val random = level.random
        setCanBreakDoors(true)
        val structureManager = (level as ServerLevel).structureManager()
        val isShipwreckSpawn = structureManager.getStructureWithPieceAt(blockPosition(), StructureTags.SHIPWRECK).isValid

        if (spawnReason != MobSpawnType.EVENT && spawnReason != MobSpawnType.SPAWN_EGG && spawnReason != MobSpawnType.COMMAND) {
            equipZombieEquipment(random, difficulty.specialMultiplier + 0.1f)

            variant = BrownCoatVariant.pickForBiome(
                level.getBiome(blockPosition()).`is`(PazTags.Biomes.HAS_BROWNCOAT_SNOW),
                level.getBiome(blockPosition()).`is`(PazTags.Biomes.HAS_BROWNCOAT_DESERT),
                level.getBiome(blockPosition()).`is`(PazTags.Biomes.HAS_BROWNCOAT_BEACH),
                isShipwreckSpawn,
                random
            )

            val spawnBalloons = (spawnReason != MobSpawnType.REINFORCEMENT && y > level.seaLevel && random.nextFloat() < 0.02)
            if (spawnBalloons) spawnWithBalloons()
        }

        if (spawnReason == MobSpawnType.NATURAL && variant == BrownCoatVariant.BROWNCOAT && level.random.nextFloat() < 0.001f + difficulty.specialMultiplier * 0.01f) {
            transformationTrap = true// super brainz trap chance
        }

        return data
    }


}
