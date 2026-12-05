package joshxviii.plantz.gui

import joshxviii.plantz.PazComponents
import joshxviii.plantz.gui.Fonts.withFont
import joshxviii.plantz.inventory.TimeMachineMenu
import joshxviii.plantz.pazResource
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import joshxviii.plantz.compat.ARGB
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.Slot
import org.lwjgl.glfw.GLFW

class TimeMachineScreen(
    val menu: TimeMachineMenu,
    val inventory: Inventory,
    title: Component,
) : AbstractContainerScreen<TimeMachineMenu>(menu, inventory, title) {

    init {
        imageWidth = 208
        imageHeight = 183
    }

    var activeTime: Int = 0

    companion object {
        val BACKGROUND: ResourceLocation = pazResource("textures/gui/time_machine/background.png")
        val SUN_BATTERY_SLOT: ResourceLocation = pazResource("textures/gui/time_machine/sun_battery_slot.png")
    }

    override fun init() {
        super.init()
        val xo = (width - imageWidth) / 2
        val yo = (height - imageHeight) / 2
        this.leftPos = xo
        this.topPos = yo
    }

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, a: Float) {
        super.render(graphics, mouseX, mouseY, a)
        renderTooltip(graphics, mouseX, mouseY)
    }

    override fun renderLabels(graphics: GuiGraphics, xm: Int, ym: Int) {}

    override fun renderBg(graphics: GuiGraphics, a: Float, xm: Int, ym: Int) {
        val xo = leftPos
        val yo = topPos

        val batterySlot: Slot = this.menu.batterySlot

        graphics.pazBlit(BACKGROUND, xo, yo, 0f, 0f, imageWidth, imageHeight, 256, 256)
        if (!batterySlot.hasItem()) {
            graphics.pazBlit(SUN_BATTERY_SLOT, xo + batterySlot.x, yo + batterySlot.y, 0f, 0f, 16, 16, 16, 16)
        }

        val dimensionName = Component.translatable(minecraft!!.level?.dimensionTypeRegistration()?.registeredName ?: "").withStyle(ChatFormatting.GREEN)
        val wipText = Component.translatable("container.plantz.time_machine.display", dimensionName).withStyle(ChatFormatting.RED).withFont(Fonts.DOT_DISPLAY)

        if (hasPower()) drawScrollingText(
            graphics,
            wipText,
            x = xo + 119,
            y = yo + 20,
            displayWidth = 68
        )
    }

    fun hasPower(): Boolean {
        val batterySlot: Slot = this.menu.batterySlot
        return batterySlot.item.get(PazComponents.STORED_SUN)?.hasSun() ?: false
    }

    fun drawScrollingText(
        graphics: GuiGraphics,
        text: Component,
        x: Int,
        y: Int,
        displayWidth: Int,
        pixelsPerTick: Float = 0.75f,
        gap: Int = 20,
    ) {
        val pixelInterval = 2
        val textWidth = font.width(text)
//FF4545
        val textColor = ARGB.opaque(0xFFFFFF)
        val outlineColor = 0

        if (textWidth <= displayWidth) {
            graphics.outlineText(font, text, x, y, textColor, outlineColor)
            return
        }

        val loopWidth = textWidth + gap
        val scroll = (((activeTime * pixelsPerTick * pixelInterval) % loopWidth) / pixelInterval).toInt() * pixelInterval

        graphics.enableScissor(x, y - 1, x + displayWidth, y + font.lineHeight + 1)

        val x1 = x - scroll
        graphics.drawString(font, text, x1, y, textColor, false)
        graphics.drawString(font, text, x1 + loopWidth, y, textColor, false)

        graphics.disableScissor()
    }

    override fun containerTick() {
        if (hasPower()) {
            activeTime++
            if (activeTime == 1) playPoweredSound()
        }
        else activeTime = 0
    }

    fun playPoweredSound() {
        val sound = SoundEvents.COPPER_BULB_TURN_ON
        minecraft!!.soundManager.play(SimpleSoundInstance.forUI(sound, 1.0f))
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val xo = leftPos + 152
        val yo = topPos + 28

        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dx: Double, dy: Double): Boolean {
        return super.mouseDragged(mouseX, mouseY, button, dx, dy)
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        return super.mouseReleased(mouseX, mouseY, button)
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        return super.mouseScrolled(x, y, scrollX, scrollY)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            Minecraft.getInstance().player!!.closeContainer()
            return true
        } else return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun resize(minecraft: Minecraft, width: Int, height: Int) {
        super.resize(minecraft, width, height)
    }

}
