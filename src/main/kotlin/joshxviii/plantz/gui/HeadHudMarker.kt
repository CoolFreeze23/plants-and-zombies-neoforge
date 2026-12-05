package joshxviii.plantz.gui

import com.mojang.blaze3d.platform.Lighting
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import joshxviii.plantz.gui.ZombieHudMarkers.ICON_SIZE
import joshxviii.plantz.compat.client.model.EntityModel
import joshxviii.plantz.raid.isBoss
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import joshxviii.plantz.compat.ARGB
import joshxviii.plantz.compat.LightCoordsUtil
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.monster.Zombie
import net.minecraft.world.item.ItemDisplayContext
import org.joml.Vector3f

private val LIGHT = LightCoordsUtil.FULL_BRIGHT
private val NO_OVERLAY = OverlayTexture.NO_OVERLAY

/**
 * 26.1 queued the head as GuiElementRenderStates (cubes and worn item quads sorted back-to-front, batched per texture)
 * for the HEAD_MARKER pipelines; 1.21.1 draws it right away with entityCutoutNoCull and the depth buffer, full bright,
 * lit from the front and back, tinted by the vertex colour (black outline, red boss).
 */
class HeadHudMarker private constructor(
    private val zombie: Zombie,
    private val model: EntityModel<*>,
    private val texture: ResourceLocation,
    private val cx: Double,
    private val cy: Double,
    private val scale: Float,
    private val outlinePad: Float,
) {
    companion object {
        const val OUTLINE_COLOR = 0x000000
        const val BOSS_OUTLINE_COLOR = 0xFF0000

        private val LIGHT_FRONT = Vector3f(0f, 0f, 1f)
        private val LIGHT_BACK = Vector3f(0f, 0f, -1f)

        /**
         * TODO: Hash the head model part for each entity model to reuse
         */
        fun EntityModel<*>.findHead(): ModelPart? = findPart(this.root(), "head")

        // 26.1 ModelPart.createPartLookup().apply(name)
        private fun findPart(part: ModelPart, name: String): ModelPart? {
            part.children[name]?.let { return it }
            for (child in part.children.values) findPart(child, name)?.let { return it }
            return null
        }

        fun build(
            zombie: Zombie,
            model: EntityModel<*>,
            texture: ResourceLocation,
            cx: Double,
            cy: Double,
            scale: Float,
            outlinePad: Float = 0f
        ): List<HeadHudMarker> = listOf(HeadHudMarker(zombie, model, texture, cx, cy, scale, outlinePad))
    }

    val mc = Minecraft.getInstance()

    fun render(graphics: GuiGraphics) {
        val outline = outlinePad > 0f
        val tint = ARGB.opaque(if (zombie.isBoss()) (if (outline) BOSS_OUTLINE_COLOR else ARGB.addRgb(BOSS_OUTLINE_COLOR, 0xBBBBBB)) else (if (outline) OUTLINE_COLOR else 0xFFFFFF))

        model.resetPose()
        val head = model.findHead() ?: return
        head.setPos(0f, 0f, 0f)

        val pose = graphics.pose()
        pose.pushPose()
        pose.translate(cx, cy, if (outline) 149.0 else 150.0)
        pose.translate(0.0, (ICON_SIZE + outlinePad) * 0.5, 0.0)
        pose.mulPose(Axis.YP.rotationDegrees(180.0f))
        if (zombie.isBoss()) pose.scale(1.25f, 1.25f, 1.25f)
        pose.scale(scale, scale, scale)
        if (outline) pose.scale(outlinePad, outlinePad, outlinePad)

        graphics.flush()
        RenderSystem.setShaderLights(LIGHT_FRONT, LIGHT_BACK)
        head.render(pose, graphics.bufferSource().getBuffer(RenderType.entityCutoutNoCull(texture)), LIGHT, NO_OVERLAY, tint)
        renderWornItem(pose, graphics.bufferSource(), tint)
        graphics.flush()
        Lighting.setupFor3DItems()

        pose.popPose()
    }

    private fun renderWornItem(pose: PoseStack, bufferSource: MultiBufferSource, tint: Int) {
        val stack = zombie.getItemBySlot(EquipmentSlot.HEAD)
        if (stack.isEmpty) return

        pose.pushPose()
        pose.scale(0.6f, 0.6f, 0.6f)
        pose.mulPose(Axis.ZP.rotationDegrees(180f))
        pose.translate(0f, 0.4f, 0f)
        val tinted = MultiBufferSource { TintedVertexConsumer(bufferSource.getBuffer(it), tint) }
        mc.itemRenderer.renderStatic(stack, ItemDisplayContext.HEAD, LIGHT, NO_OVERLAY, pose, tinted, mc.level, 0)
        pose.popPose()
    }

    /** 26.1 multiplied the marker tint into the worn item's quad colours. */
    private class TintedVertexConsumer(private val delegate: VertexConsumer, private val tint: Int) : VertexConsumer {
        override fun addVertex(x: Float, y: Float, z: Float): VertexConsumer = apply { delegate.addVertex(x, y, z) }
        override fun setColor(red: Int, green: Int, blue: Int, alpha: Int): VertexConsumer = apply {
            delegate.setColor(red * ARGB.red(tint) / 255, green * ARGB.green(tint) / 255, blue * ARGB.blue(tint) / 255, alpha)
        }
        override fun setUv(u: Float, v: Float): VertexConsumer = apply { delegate.setUv(u, v) }
        override fun setUv1(u: Int, v: Int): VertexConsumer = apply { delegate.setUv1(u, v) }
        override fun setUv2(u: Int, v: Int): VertexConsumer = apply { delegate.setUv2(u, v) }
        override fun setNormal(normalX: Float, normalY: Float, normalZ: Float): VertexConsumer = apply { delegate.setNormal(normalX, normalY, normalZ) }
    }
}
