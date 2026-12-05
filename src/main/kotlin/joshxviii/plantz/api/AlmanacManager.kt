package joshxviii.plantz.api

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.HolderLookup
import net.minecraft.core.UUIDUtil
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.MinecraftServer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.saveddata.SavedData
import java.util.UUID

data class AlmanacData(
    val seedPackets: List<ItemStack> = emptyList(),
    val zombieProgress: Set<ResourceLocation> = emptySet(),
) {
    companion object {
        const val MAX_SEED_PACKETS = 512

        val CODEC: Codec<AlmanacData> = RecordCodecBuilder.create { instance ->
            instance.group(
                ItemStack.OPTIONAL_CODEC.sizeLimitedListOf(MAX_SEED_PACKETS).optionalFieldOf("seed_packets", emptyList())
                    .forGetter(AlmanacData::seedPackets),
                ResourceLocation.CODEC.listOf().optionalFieldOf("zombie_progress", emptyList())
                    .forGetter { it.zombieProgress.toList() },
            ).apply(instance) { packets, zombies -> AlmanacData(packets, zombies.toSet()) }
        }
    }
}

fun MinecraftServer.getAlmanacManager(): AlmanacManager =
    overworld().dataStorage.computeIfAbsent(AlmanacManager.TYPE, AlmanacManager.FILE_ID)

class AlmanacManager private constructor(
    private val almanacs: MutableMap<UUID, AlmanacData> = mutableMapOf()
) : SavedData() {

    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), this).result().ifPresent { encoded ->
            if (encoded is CompoundTag) tag.merge(encoded)
        }
        return tag
    }

    fun get(player: UUID): AlmanacData = almanacs[player] ?: AlmanacData()

    fun set(player: UUID, data: AlmanacData) {
        almanacs[player] = data
        setDirty()
    }

    fun setSeedPackets(player: UUID, seedPackets: List<ItemStack>) =
        set(player, get(player).copy(seedPackets = seedPackets.map { it.copy() }))

    fun discoverZombie(player: UUID, zombie: ResourceLocation) {
        val data = get(player)
        if (zombie in data.zombieProgress) return
        set(player, data.copy(zombieProgress = data.zombieProgress + zombie))
    }

    companion object {
        private val ENTRY_CODEC: Codec<Pair<UUID, AlmanacData>> = RecordCodecBuilder.create { instance ->
            instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter { it.first },
                AlmanacData.CODEC.fieldOf("data").forGetter { it.second },
            ).apply(instance) { id, data -> id to data }
        }

        val CODEC: Codec<AlmanacManager> = ENTRY_CODEC.listOf().fieldOf("almanacs").codec().xmap(
            { entries -> AlmanacManager(entries.toMap().toMutableMap()) },
            { manager -> manager.almanacs.map { it.key to it.value } }
        )

        /** 26.1 SavedDataType id plantz:almanacs; 1.21.1 data files are flat names */
        const val FILE_ID = "plantz_almanacs"

        private fun load(tag: CompoundTag, registries: HolderLookup.Provider): AlmanacManager =
            CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag).result().orElseGet { AlmanacManager() }

        @JvmField
        val TYPE: Factory<AlmanacManager> = Factory({ AlmanacManager() }, ::load, null) // no datafixer for mod data (26.1 passed DataFixTypes.LEVEL)
    }
}
