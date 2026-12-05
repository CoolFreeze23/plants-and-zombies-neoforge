package joshxviii.plantz.compat.jade

import joshxviii.plantz.PazComponents
import joshxviii.plantz.block.entity.SunBatteryBlockEntity
import joshxviii.plantz.item.component.StoredSun
import joshxviii.plantz.pazResource
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceLocation
import snownee.jade.api.Accessor
import snownee.jade.api.theme.IThemeHelper
import snownee.jade.api.view.ClientViewGroup
import snownee.jade.api.view.IClientExtensionProvider
import snownee.jade.api.view.IServerExtensionProvider
import snownee.jade.api.view.ProgressView
import snownee.jade.api.view.ViewGroup

// 26.1 Jade's ProgressView.Data(progress, MessageType) is Jade 15's ProgressView.create(progress) tag; the WARNING type colours the bar on the client
object SunBatteryProgress : IServerExtensionProvider<CompoundTag>, IClientExtensionProvider<CompoundTag, ProgressView> {
    private val UID: ResourceLocation = pazResource("sun_battery")

    override fun getUid(): ResourceLocation = UID

    override fun getGroups(accessor: Accessor<*>): List<ViewGroup<CompoundTag>> {
        val sun = (accessor.target as? SunBatteryBlockEntity)?.theItem?.get(PazComponents.STORED_SUN) ?: StoredSun()
        val group = ViewGroup(listOf(ProgressView.create(sun.storagePercentage())))
        group.getExtraData().putInt("Sun", sun.storedSun)
        group.getExtraData().putInt("Max", sun.max)
        return listOf(group)
    }

    override fun getClientGroups(accessor: Accessor<*>, groups: List<ViewGroup<CompoundTag>>): List<ClientViewGroup<ProgressView>> =
        ClientViewGroup.map(groups, ProgressView::read) { group, clientGroup ->
            val sun = group.getExtraData().getInt("Sun")
            val max = group.getExtraData().getInt("Max")
            clientGroup.views.forEach {
                it.style.color(IThemeHelper.get().theme().text.colors().warning())
                it.text = Component.translatable("component.plantz.stored_sun", sun, max).withStyle(ChatFormatting.YELLOW)
            }
        }
}
