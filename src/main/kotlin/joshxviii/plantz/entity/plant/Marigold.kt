package joshxviii.plantz.entity.plant

import joshxviii.plantz.PazDataSerializers.MARIGOLD_COLORS
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.util.Mth
import net.minecraft.world.entity.EntityType
import net.minecraft.world.level.Level
import joshxviii.plantz.compat.ValueInput
import joshxviii.plantz.compat.ValueOutput
import kotlin.jvm.optionals.getOrDefault

class Marigold(type: EntityType<out Plant>, level: Level, ) : Plant(type, level) {
    companion object {
        const val REQUIRED_SUN = 32
        val MARIGOLD_COLOR: EntityDataAccessor<MarigoldColor> = SynchedEntityData.defineId(Marigold::class.java, MARIGOLD_COLORS)
    }

    var color: MarigoldColor
        get() = entityData.get(MARIGOLD_COLOR)
        set(value) = entityData.set(MARIGOLD_COLOR, value)

    override fun defineSynchedData(entityData: SynchedEntityData.Builder) {
        super.defineSynchedData(entityData)
        entityData.define(MARIGOLD_COLOR, MarigoldColor.getDefault())
    }

    override fun addAdditionalSaveData(tag: CompoundTag) {
        super.addAdditionalSaveData(tag)
        val output = ValueOutput.of(tag, registryAccess())
        output.store("color", MarigoldColor.CODEC, color)
    }

    override fun readAdditionalSaveData(tag: CompoundTag) {
        super.readAdditionalSaveData(tag)
        val input = ValueInput.of(tag, registryAccess())
        color = input.read("color", MarigoldColor.CODEC).getOrDefault(MarigoldColor.getDefault())
    }

    override fun saveRetainedData(tag: CompoundTag) {
        if (color != MarigoldColor.NONE) tag.putString("color", color.serializedName)
    }

    override fun getTypeName(): Component {
        return if (color != MarigoldColor.NONE) Component.translatable("entity.plantz.marigold.color.${color.name.lowercase()}")
        else super.getTypeName()
    }

    override fun attackGoals() {}
    override fun registerGoals() {
        super.registerGoals()
    }

    override fun tick() {
        super.tick()
        if (isGrowingSeeds && tickCount % 25 == 0) {
            val progress = receivedSun / REQUIRED_SUN.toFloat()
            val amount = Mth.floor(progress * 10)
            if (amount > 0) addParticlesAroundSelf(
                particle = ParticleTypes.FIREWORK,
                amount = amount-1..amount+1,
                horizontalSpreadScale = 0.1,
                height = 0f,
                speed = 0.05
            )
        }
    }
    override fun sunRequiredForSeeds(): Int = REQUIRED_SUN
}