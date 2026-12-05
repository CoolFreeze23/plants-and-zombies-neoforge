package joshxviii.plantz.gui.almanac

import joshxviii.plantz.gui.PazButton
import joshxviii.plantz.item.component.AlmanacTab
import joshxviii.plantz.pazResource
import joshxviii.plantz.gui.pazBlit
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents

class AlmanacTabButton(
    val tab: AlmanacTab,
    x: Int,
    y: Int,
    clickAction: OnPress,
    enabledRequirement: (PazButton) -> Boolean
): PazButton(
    x + 8 + tab.ordinal * (TAB_WIDTH + 2), y - TAB_HEIGHT + 8, TAB_WIDTH, TAB_HEIGHT, clickAction,
    texture = TAB_UNSELECTED,
    disabledTexture = TAB_SELECTED,
    enabledRequirement = enabledRequirement,
    sound = SoundEvents.BOOK_PAGE_TURN,
) {
    companion object {
        private const val TAB_WIDTH = 16
        private const val TAB_HEIGHT = 14
        private val TAB_SELECTED = pazResource("textures/gui/almanac/tab_selected.png")
        private val TAB_UNSELECTED = pazResource("textures/gui/almanac/tab_unselected.png")
        private val TAB_ICONS = listOf(
            pazResource("textures/gui/almanac/tab_icon_plant.png"),
            pazResource("textures/gui/almanac/tab_icon_zombie.png"),
            pazResource("textures/gui/almanac/tab_icon_info.png")
        )
    }

    init {
        setTooltip(Tooltip.create(Component.translatable("gui.plantz.almanac.tab.${tab.name.lowercase()}")))
    }

    override fun renderWidget(graphics: GuiGraphics, mx: Int, my: Int, a: Float) {
        super.renderWidget(graphics, mx, my, a)
        graphics.pazBlit(TAB_ICONS[tab.ordinal], x, y + if (isPressed()) 0 else 2, 0f, 0f, width, height, width, height)
    }
}