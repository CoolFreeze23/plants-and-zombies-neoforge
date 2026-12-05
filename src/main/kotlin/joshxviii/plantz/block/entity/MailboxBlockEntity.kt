package joshxviii.plantz.block.entity

import com.mojang.serialization.Codec
import joshxviii.plantz.*
import joshxviii.plantz.PazCompatSounds
import joshxviii.plantz.api.getMailboxMailQueue
import joshxviii.plantz.block.MailboxBlock.Companion.FACING
import joshxviii.plantz.block.MailboxBlock.Companion.STATE
import joshxviii.plantz.block.MailboxState
import joshxviii.plantz.inventory.MailboxMenu
import joshxviii.plantz.compat.menu.ExtendedMenuProvider
import joshxviii.plantz.item.RewardLetterItem
import joshxviii.plantz.raid.CompletedWave
import joshxviii.plantz.raid.GardenHeroRewards
import joshxviii.plantz.raid.WaveType
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.NonNullList
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceKey
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.Container
import net.minecraft.world.ContainerHelper
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity
import net.minecraft.world.level.block.entity.ContainerOpenersCounter
import net.minecraft.world.level.block.state.BlockState
import joshxviii.plantz.compat.ValueInput
import joshxviii.plantz.compat.ValueOutput
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.LootTable
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.Vec3
import kotlin.jvm.optionals.getOrDefault

class MailboxBlockEntity(
    worldPosition: BlockPos,
    blockState: BlockState,
    var color : DyeColor = DyeColor.WHITE,
) : BaseContainerBlockEntity(PazBlocks.MAILBOX_ENTITY, worldPosition, blockState), ExtendedMenuProvider<MailboxData> {
    private var name: Component? = null
    private var ejectTimer: Int = 0
    private var tickCount : Int = 0
    private var heroMailBuffer: MutableList<CompletedWave> = mutableListOf()
    private var heroMailIndex: Int = 0

    companion object {
        const val HERO_MAIL_EJECT_DELAY = 50
        val DEFAULT_NAME = Component.translatable("item.plantz.mailbox");
        private fun spread(spread: Double, random: RandomSource): Double = (2.0 * random.nextDouble() - 1.0) * spread

        fun tick(level: Level, pos: BlockPos, state: BlockState, blockEntity: MailboxBlockEntity) {
            blockEntity.tickCount++

            if (level.isClientSide && blockEntity.tickCount % 25 == 0) {
                blockEntity.tickCount += level.random.nextInt(3)
                if (state.getValue(STATE) == MailboxState.HAS_MAIL)
                    level.addParticle(PazServerParticles.NOTIFY, pos.x+0.5, pos.y+0.8, pos.z+0.5, 0.0, 0.0, 0.0)
                return
            }

            if (blockEntity.ejectTimer > 0) {
                val buffer = blockEntity.heroMailBuffer
                if (buffer.isNotEmpty()) {// Hero Mail Rewards
                    if (blockEntity.ejectTimer % Mth.floor((HERO_MAIL_EJECT_DELAY+buffer.size)/buffer.size.toFloat()) == 0) buffer.getOrNull(blockEntity.heroMailIndex)?.let { reward ->
                        if (reward.type == WaveType.DEFAULT) {// normal loot for regular waves
                            blockEntity.getHeroMail(reward.type.lootTableFn(blockEntity.heroMailIndex)).forEach { item -> blockEntity.ejectItem(item) }
                        }// letters for special waves
                        else blockEntity.ejectItem(RewardLetterItem.create(reward, blockEntity.heroMailIndex))
                        if (reward.boss!=null) {
                            blockEntity.getHeroMail(PazLootTables.MAIL_REWARDS_BONUS).forEach { item -> blockEntity.ejectItem(item) }
                            blockEntity.confetti()
                        }

                        blockEntity.playSound(SoundEvents.VAULT_EJECT_ITEM, .5f, (blockEntity.heroMailIndex / buffer.size.toFloat()) * 0.2f + 1.0f)
                        blockEntity.heroMailIndex++
                        if (blockEntity.heroMailIndex >= buffer.size) {
                            buffer.clear()
                            blockEntity.heroMailIndex = 0
                        }
                    }
                }
                blockEntity.ejectTimer--
                if (blockEntity.ejectTimer == 0) {
                    blockEntity.updateMailboxState(MailboxState.INACTIVE)
                    blockEntity.ejectTimer = 0
                    blockEntity.setChanged()
                    blockEntity.playSound(SoundEvents.VAULT_CLOSE_SHUTTER, 1.7f)
                }
            }

            if (blockEntity.tickCount % 100 == 0) {
                (level as? ServerLevel)?.getMailboxMailQueue()?.deliverTo(blockEntity)
            }
        }
        const val INVENTORY_SIZE = 5
    }

    private val inventory = SimpleContainer(INVENTORY_SIZE)
    private val openersCounter: ContainerOpenersCounter = object : ContainerOpenersCounter() {
        override fun onOpen(level: Level, pos: BlockPos, blockState: BlockState) {
            playSound(PazCompatSounds.COPPER_CHEST_OPEN.get(), 0.3f, 1.5f)
            updateMailboxState(MailboxState.EJECTING)
        }
        override fun onClose(level: Level, pos: BlockPos, blockState: BlockState) {
            playSound(PazCompatSounds.COPPER_CHEST_CLOSE.get(), 0.3f, 1.5f)
            if (ejectTimer <= 0 && inventory.isEmpty) updateMailboxState(MailboxState.INACTIVE)
        }
        override fun openerCountChanged(level: Level, pos: BlockPos, blockState: BlockState, previous: Int, current: Int) {}
        override fun isOwnContainer(player: Player): Boolean {
            return player.containerMenu is MailboxMenu && (player.containerMenu as MailboxMenu).inventory == this
        }
    }

    override fun getContainerSize(): Int = INVENTORY_SIZE

    // upstream hooked Fabric's ServerBlockEntityEvents.BLOCK_ENTITY_LOAD (its UNLOAD handler was empty)
    override fun onLoad() {
        super.onLoad()
        (level as? ServerLevel)?.let { PazMain.onBlockEntityLoad(this, it) }
    }

    override fun startOpen(player: Player) {
        if (!remove && !player.isSpectator) {
            openersCounter.incrementOpeners(player, getLevel()!!, blockPos, blockState)
        }
    }
    override fun stopOpen(player: Player) {
        if (!remove && !player.isSpectator) {
            openersCounter.decrementOpeners(player, getLevel()!!, blockPos, blockState)
        }
    }

    override fun createMenu(containerId: Int, inventory: Inventory): AbstractContainerMenu = MailboxMenu(containerId, inventory, asMailBoxData(), this)
    override fun getScreenOpeningData(player: ServerPlayer?): MailboxData = asMailBoxData()

    fun tryToGetMail(player: Player): Boolean {
        val currentState = blockState.getValue(STATE)
        val heroEffect = player.getEffect(PazEffects.GARDEN_HERO)?.effect

        if (heroEffect != null) {
            if (player !is ServerPlayer) return false
            heroMailBuffer = GardenHeroRewards.collectRewards(player)
            updateMailboxState(MailboxState.EJECTING)
            ejectTimer = HERO_MAIL_EJECT_DELAY+heroMailBuffer.size
            player.removeEffect(heroEffect)
            PazCriteria.RECEIVE_HERO_MAIL.trigger(player, true)
            setChanged()
            return true
        }
        return when (currentState) {
            MailboxState.HAS_MAIL -> {
                items.forEach { ejectItem(it) }
                playSound(SoundEvents.VAULT_EJECT_ITEM)
                updateMailboxState(MailboxState.EJECTING)
                ejectTimer = 25
                setChanged()
                true
            }
            else -> false
        }
    }

    fun getHeroMail(lootTable: ResourceKey<LootTable>): List<ItemStack> {
        val level = level as? ServerLevel ?: return emptyList()
        val params: LootParams = LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, blockPos.center)
            .create(LootContextParamSets.CHEST)
        val lootTable: LootTable = level.server.reloadableRegistries().getLootTable(lootTable)
        return lootTable.getRandomItems(params)
    }

    private fun getDropPos(): Vec3 = Vec3.atLowerCornerOf(blockState.getValue(FACING).normal).scale(0.6).add(blockPos.center)
    private fun ejectItem(item: ItemStack, glow: Boolean = false) {
        val level = level as? ServerLevel ?: return
        val random = level.getRandom()
        val dropPos = getDropPos()
        val direction = Vec3.atLowerCornerOf(blockState.getValue(FACING).normal).scale(0.1)

        while (!item.isEmpty) {
            val entity = ItemEntity(level, dropPos.x, dropPos.y, dropPos.z, item.split(random.nextInt(21) + 10))
            entity.setDeltaMovement(
                random.triangle(0.0, 0.11485000171139836) + direction.x, random.triangle(0.2, 0.11485000171139836) + direction.y, random.triangle(0.0, 0.11485000171139836) + direction.z
            )
            if (glow) entity.setGlowingTag(true)

            level.addFreshEntity(entity)
        }
    }

    private fun confetti(amount: Int = 25) {
        playSound(PazSounds.TACO_REWARD, 0.65f)

        val level = level as? ServerLevel?: return
        val s = 0.2
        val pos = getDropPos()
        val v = Vec3.atLowerCornerOf(blockState.getValue(FACING).normal)

        repeat(amount) {
            level.sendParticles(
                PazServerParticles.CONFETTI,
                pos.x + spread(s, level.random), pos.y + spread(s, level.random), pos.z + spread(s, level.random),
                0,
                v.x + (level.random.nextGaussian() * 0.5),
                v.y + (level.random.nextGaussian() * 0.5),
                v.z + (level.random.nextGaussian() * 0.5),
                0.2
            )
        }
    }

    fun updateMailboxState(newState: MailboxState) {
        val canUpdate = when (newState) {
            MailboxState.INACTIVE -> { ejectTimer <= 0 && inventory.isEmpty }
            else -> true
        }
        if (canUpdate) level!!.setBlock(blockPos, blockState.setValue(STATE, newState), 3)
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        val output = ValueOutput.of(tag, registries)
        output.store("Color", DyeColor.CODEC, color)
        this.name?.let { tag.putString("CustomName", Component.Serializer.toJson(it, registries)) }
        output.store("EjectTimer", Codec.INT, ejectTimer)
        ContainerHelper.saveAllItems(tag, inventory.items, registries)
    }
    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        val input = ValueInput.of(tag, registries)
        color = input.read("Color", DyeColor.CODEC).getOrDefault(DyeColor.WHITE)
        this.name = if (tag.contains("CustomName", 8)) parseCustomNameSafe(tag.getString("CustomName"), registries) else null
        ejectTimer = input.getInt("EjectTimer").orElse(0)
        ContainerHelper.loadAllItems(tag, inventory.items, registries)
    }

    override fun getName(): Component = this.name?: blockState.block.name
    override fun getDisplayName(): Component = this.name?: blockState.block.name
    override fun getDefaultName(): Component = DEFAULT_NAME

    override fun getItems(): NonNullList<ItemStack> = inventory.items
    override fun setItems(items: NonNullList<ItemStack>) {}

    override fun canPlaceItem(slot: Int, itemStack: ItemStack): Boolean {
        return if (blockState.getValue(STATE) == MailboxState.EJECTING) false
        else super.canPlaceItem(slot, itemStack)
    }
    override fun canTakeItem(into: Container, slot: Int, itemStack: ItemStack): Boolean {
        return if (blockState.getValue(STATE) == MailboxState.EJECTING) false
        else super.canTakeItem(into, slot, itemStack)
    }

    override fun setChanged() {
        super.setChanged()
        if (blockState.getValue(STATE) == MailboxState.EJECTING) return
        if (isEmpty) updateMailboxState(MailboxState.INACTIVE)
        else updateMailboxState(MailboxState.HAS_MAIL)
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket? {
        return ClientboundBlockEntityDataPacket.create(this)
    }
    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag {
        return this.saveWithoutMetadata(registries)
    }
    override fun applyImplicitComponents(components: DataComponentInput) {
        super.applyImplicitComponents(components)
        this.name = components.get<Component>(DataComponents.CUSTOM_NAME)
    }
    override fun collectImplicitComponents(components: DataComponentMap.Builder) {
        super.collectImplicitComponents(components)
        components.set<Component>(DataComponents.CUSTOM_NAME, this.name)
    }
    override fun removeComponentsFromTag(tag: CompoundTag) {
        tag.remove("CustomName")
    }
    fun playSound(event: SoundEvent, volume: Float = 0.5f, pitch: Float = 0.9f) {
        val direction = blockState.getValue(FACING).normal
        val x = worldPosition.x + 0.5 + direction.x / 2.0
        val y = worldPosition.y + 0.5 + direction.y / 2.0
        val z = worldPosition.z + 0.5 + direction.z / 2.0
        level!!.playSound(
            null, x, y, z, event, SoundSource.BLOCKS, volume, level!!.getRandom().nextFloat() * 0.1f + pitch
        )
    }
    fun asMailBoxData(): MailboxData {
        return MailboxData(
            blockPos,
            color.mailboxColor(),
            getName(),
        )
    }
}
