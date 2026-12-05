package joshxviii.plantz.entity.plant

import joshxviii.plantz.dropAllLeashConnections
import joshxviii.plantz.item.SeedPacketCooldowns
import joshxviii.plantz.item.entityDataOf
import joshxviii.plantz.item.entityTypeOf
import joshxviii.plantz.*
import joshxviii.plantz.PazCompatSounds
import joshxviii.plantz.compat.ValueOutput
import joshxviii.plantz.item.SeedPacketItem
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3


object PlantUtils {
}

// PLANT ITEM INTERACTIONS
// sun interaction
fun Plant.processSunItem(player: Player, item: ItemStack, hand: InteractionHand, growNeeds: PlantGrowNeeds): Boolean {
    val hasStoredSun = item.get(PazComponents.STORED_SUN)?.hasSun() == true
    val isSunItem = item.`is`(PazItems.SUN)
    if (!hasStoredSun && !isSunItem) return false
    var success = false

    if (isTame && health < maxHealth) {// heal
        sunHeal(1)
        success = true
    }
    else if (!isTame) {// try to tame
        val level = level() as? ServerLevel?: return false
        if (random.nextFloat() < PazConfig.getTameChance(type)) {
            tame(player)
            level.broadcastEntityEvent(this, 7.toByte())
        } else level.broadcastEntityEvent(this, 6.toByte())
        success = true
    }
    else if (growNeeds == PlantGrowNeeds.SUN && verifyOwner(player)) {// grow seeds
        playSound(
            PazCompatSounds.UI_HUD_BUBBLE_POP.get(), 1.0f,
            receivedSun.toFloat()/sunRequiredForSeeds() + 0.9f
        )
        if (receivedSun++ >= sunRequiredForSeeds()) awardSeedPacket(player)
        funnyBounce()
        success = true
    }

    if (success) {
        if (hasStoredSun) item.set(PazComponents.STORED_SUN, item.get(PazComponents.STORED_SUN)?.removeSun(1))
        else item.consume(1, player)
    }
    return success
}

// watering interaction
fun Plant.processWateringItem(player: Player, item: ItemStack, hand: InteractionHand, growNeeds: PlantGrowNeeds): Boolean {
    if (growNeeds != PlantGrowNeeds.WATER) return false
    val isWaterBottle = item.components.get(DataComponents.POTION_CONTENTS)?.`is`(Potions.WATER) == true
    val isWaterBucket = item.`is`(Items.WATER_BUCKET)
    val hasStoredWater = item.get(PazComponents.STORED_WATER)?.hasWater() == true
    val infiniteWater = player.hasInfiniteMaterials()
    val waterAmount = when (true) {
        isWaterBottle -> {
            if (!infiniteWater) player.setItemInHand(hand, ItemUtils.createFilledResult(item, player, ItemStack(Items.GLASS_BOTTLE)))
            this.playSound(SoundEvents.BOTTLE_EMPTY)
            1
        }
        isWaterBucket -> {
            if (!infiniteWater) player.setItemInHand(hand, ItemStack(Items.BUCKET))
            this.playSound(SoundEvents.BUCKET_EMPTY, 1.0f, 1.0f)
            8
        }
        (hasStoredWater) -> {
            this.playSound(PazSounds.WATERING_CAN)
            if (!infiniteWater) item.set(PazComponents.STORED_WATER, item.get(PazComponents.STORED_WATER)?.removeWater(2))
            2
        }
        else -> 0
    }
    this.receivedWater+=waterAmount
    if (waterAmount>0) {
        addParticlesAroundSelf()
        funnyBounce()
        return true
    }
    return false
}

// glove interaction
fun Plant.processGloveItem(player: Player, item: ItemStack, hand: InteractionHand): Boolean {
    if (!item.`is`(PazItems.GARDENING_GLOVE)) return false
    if (isAttached()) return false
    when {
        // owner check
        !verifyOwner(player) -> return false
        // roll wallnut
        (this.rolling) -> {
            dropAllLeashConnections(player)
            deltaMovement = Vec3.ZERO
        }
        // hold plant
        (player.isSecondaryUseActive) -> {
            if (item.has(DataComponents.ENTITY_DATA)) {
                player.displayClientMessage(Component.translatable("message.plantz.glove_full").withStyle(ChatFormatting.RED), true)
                return true
            }

            if (level().isClientSide) return true

            val data = this.saveAsCompoundTag()
            // 26.1 TypedEntityData(type, tag): the tag with an "id" field
            data.putString("id", EntityType.getKey(this.type).toString())
            item.set(DataComponents.ENTITY_DATA, CustomData.of(data))

            playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value())
            addParticlesAroundSelf(level(), ParticleTypes.DUST_PLUME, verticalSpreadScale = 0.5, height = 0f)
            this.restorePumpkinFromArmor()
            this.discard()
            return true
        }
        // exit early when holding plant
        (item.has(DataComponents.ENTITY_DATA)) -> return false
        // pet :)
        else -> {
            if (!this.onValidGround()) return false
            this.funnyBounce()
            addParticlesAroundSelf(level(), ParticleTypes.HEART, amount = 0..0, height = eyeHeight)
        }
    }
    return true
}

// seed packet / held glove interaction
fun Plant.processSeedPacketInteraction(player: Player, itemStack: ItemStack, hand: InteractionHand): PacketInteractionResult {
    if (!itemStack.has(DataComponents.ENTITY_DATA)) return PacketInteractionResult.FAIL
    // 26.1 player.cooldowns.isOnCooldown(itemStack): seed packet USE_COOLDOWN groups are SeedPacketCooldowns
    if (SeedPacketCooldowns.isOnCooldown(player, itemStack) || player.cooldowns.isOnCooldown(itemStack.item)) return PacketInteractionResult.FAIL
    if (!verifyOwner(player)) return PacketInteractionResult.FAIL
    val type = SeedPacketItem.typeFromStack(itemStack)
    val availableSun = player.getTotalSun()
    val sunCost = itemStack.get(PazComponents.SUN_COST)?.getSunCost(type)?: 0
    val cantAfford = sunCost > availableSun && !player.hasInfiniteMaterials()

    val result = when (type) {
        PazEntities.COFFEE_BEAN -> {
            when {
                !isAsleep -> PacketInteractionResult.NO_INTERACTION
                isGrowingSeeds -> {
                    player.displayClientMessage(Component.translatable("message.plantz.growing", name.copy().withStyle(ChatFormatting.RED)).withStyle(ChatFormatting.DARK_RED), true)
                    PacketInteractionResult.FAIL
                }
                cantAfford -> PacketInteractionResult.CANT_AFFORD
                coffeeBuff>0 -> PacketInteractionResult.FAIL
                else -> {
                    applyCoffeeBuff()
                    PacketInteractionResult.SUCCESS
                }
            }
        }
        PazEntities.PUMPKIN -> pumpkinSeedInteraction(itemStack, cantAfford, player)
        else -> PacketInteractionResult.NO_INTERACTION
    }

    when (result) {
        PacketInteractionResult.CANT_AFFORD -> {// show error message
            player.displayClientMessage(Component.translatable("message.plantz.not_enough_item", PazItems.SUN.description, availableSun, sunCost).withStyle(ChatFormatting.RED), true)
        }
        PacketInteractionResult.SUCCESS -> {
            if (!player.hasInfiniteMaterials()) {// remove used sun
                player.removeSunFromStorageAndInventory(sunCost)
                if (!itemStack.`is`(PazItems.SEED_PACKET)) SeedPacketItem.applyCooldown(itemStack, player)
            }
        }
        PacketInteractionResult.NO_INTERACTION -> {
            return when (this) {// placing plant into pumpkin
                is Pumpkin -> if (isGrowingSeeds) PacketInteractionResult.NO_INTERACTION else pumpkinSeedInteraction(itemStack, cantAfford, player)
                else -> PacketInteractionResult.NO_INTERACTION
            }
        }
        else -> {}
    }
    return result
}

fun Plant.pumpkinSeedInteraction(itemStack: ItemStack, cantAfford: Boolean, player: Player): PacketInteractionResult {
    if (this.hasPumpkinArmor()) return PacketInteractionResult.NO_INTERACTION
    if (this !is Pumpkin) {
        if (this.type.`is`(PazTags.EntityTypes.CANNOT_PUMPKIN)) return PacketInteractionResult.NO_INTERACTION
        applyPumpkinArmor(pumpkinData = itemStack.get(DataComponents.ENTITY_DATA))
        return PacketInteractionResult.SUCCESS
    }
    val seedData = itemStack.get(DataComponents.ENTITY_DATA)?: return PacketInteractionResult.NO_INTERACTION
    val seedType = entityTypeOf(seedData) ?: return PacketInteractionResult.NO_INTERACTION
    if (seedType.`is`(PazTags.EntityTypes.CANNOT_PUMPKIN)) return PacketInteractionResult.NO_INTERACTION
    if (cantAfford) return PacketInteractionResult.CANT_AFFORD
    (level() as? ServerLevel)?.let { level ->
        seedType.create(
            level, EntityType.createDefaultStackConfig(level, itemStack, null), blockPosition(), MobSpawnType.SPAWN_EGG, true, true
        )?.let {
            val pumpkinData = this.saveAsCompoundTag()

            //TODO pumpkin gets received sun / water
            val filteredData = pumpkinData.copy().apply {
                remove("Health")
                remove("CustomName")
                remove("plantz:State")
                remove("plantz:Cooldown")
                remove("plantz:ReceivedSun")
                remove("plantz:ReceivedWater")
            }
            val mergedData = entityDataOf(seedType, seedData.copyTag().apply { remove("id") }.merge(filteredData))
            mergedData.loadInto(it)
            if (it is Plant) it.applyPumpkinArmor(
                amount = if (pumpkinData.contains("Health")) pumpkinData.getFloat("Health") else PazConfig.PUMPKIN_ARMOR_AMOUNT.toFloat(),
                pumpkinData = entityDataOf(this.type, pumpkinData))
            if (level.addFreshEntity(it)) discard()
        }
        return PacketInteractionResult.SUCCESS
    }
    return PacketInteractionResult.SUCCESS
}

// 26.1 TagValueOutput / discard: the same save on a 1.21.1 CompoundTag
fun Entity.saveAsCompoundTag(discards: List<String> = listOf("Pos")): CompoundTag {
    if (level().isClientSide) return CompoundTag()
    val tag = CompoundTag()
    saveWithoutId(tag)
    if (this is Plant) plantSaveData(ValueOutput.of(tag, registryAccess()))
    discards.forEach { tag.remove(it) }
    tag.remove("plantz:PumpkinArmor")
    tag.remove("plantz:IsAsleep")
    tag.remove("Motion")
    tag.remove("leash")
    tag.remove("UUID")
    return tag
}

fun Entity.loadFromCompoundTag(data: CompoundTag) {
    this.load(data)
}

enum class PacketInteractionResult {
    SUCCESS,
    FAIL,
    CANT_AFFORD,
    NO_INTERACTION
}

enum class PlantGrowNeeds {
    CANNOT_GROW,
    SOIL,
    SUN,
    WATER,
    TIME;
}