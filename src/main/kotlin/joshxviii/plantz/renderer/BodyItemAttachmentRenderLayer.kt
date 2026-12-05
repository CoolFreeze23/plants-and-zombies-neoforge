package joshxviii.plantz.renderer

import joshxviii.plantz.item.RollerSkatesItem
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import joshxviii.plantz.PazComponents
import joshxviii.plantz.PazEntities
import joshxviii.plantz.PazItems
import joshxviii.plantz.PazModels
import joshxviii.plantz.PlantHeadAttachment
import joshxviii.plantz.entity.plant.Plant
import joshxviii.plantz.renderer.entity.plant.PlantRenderState
import joshxviii.plantz.renderer.entity.plant.PlantRenderer
import net.minecraft.world.entity.LivingEntity
import joshxviii.plantz.PazModels.HAS_BUTTER_KEY
import joshxviii.plantz.PazModels.PAINT_COLORS_KEY
import joshxviii.plantz.PazRenderPipelines
import joshxviii.plantz.model.projectiles.ButterModel
import joshxviii.plantz.pazResource
import joshxviii.plantz.renderer.entity.ProjectileRenderState
import net.minecraft.client.Minecraft
import joshxviii.plantz.compat.client.CameraRenderState
import joshxviii.plantz.compat.client.model.EntityModel
import joshxviii.plantz.compat.client.model.HumanoidModel
import joshxviii.plantz.compat.client.model.Model
import joshxviii.plantz.compat.client.renderer.SubmitNodeCollector
import joshxviii.plantz.compat.client.renderer.LivingEntityRenderer
import joshxviii.plantz.compat.client.renderer.layers.RenderLayerParent
import joshxviii.plantz.compat.client.renderer.layers.RenderLayer
import joshxviii.plantz.compat.client.state.HumanoidRenderState
import joshxviii.plantz.compat.client.state.LivingEntityRenderState
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import joshxviii.plantz.compat.ARGB
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import kotlin.math.pow

class SpecialEffectsLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(private val renderer: RenderLayerParent<S, M>) : RenderLayer<S, M>(
    renderer
) {
    companion object {
        private val NOISE_TEXTURE = pazResource("textures/entity/paint_overlay.png")
        // amplifier/color only named the 26.1 render type; the paint tint comes from the vertex colour
        @Suppress("UNUSED_PARAMETER")
        fun paintOverlay(entityTexture: ResourceLocation, amplifier: Int = 0, color: Int = 0): RenderType =
            PazRenderPipelines.paintOverlay(entityTexture, NOISE_TEXTURE)
        val BUTTER_MODEL by lazy { ButterModel(Minecraft.getInstance().entityModels.bakeLayer(ButterModel.LAYER_LOCATION)) }
    }

    override fun submit(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        lightCoords: Int,
        state: S,
        yRot: Float,
        xRot: Float
    ) {
        submitButterLayer(poseStack, collector, lightCoords, state)
        submitPaintLayer(poseStack, collector, lightCoords, state)
    }

    fun submitButterLayer(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        lightCoords: Int,
        state: S
    ) {
        val hasButterEffect = state.getDataOrDefault(HAS_BUTTER_KEY, false)
        if (!hasButterEffect) return

        val humanoidModel = parentModel as? HumanoidModel<*> ?: return

        val butterState = ProjectileRenderState().apply { entityType = PazEntities.BUTTER }
        val texture = butterState.getProjectileTextureLocation() ?: return

        poseStack.pushPose()
        humanoidModel.root().translateAndRotate(poseStack)
        humanoidModel.head.translateAndRotate(poseStack)
        poseStack.mulPose(Axis.YP.rotationDegrees(90f))
        poseStack.mulPose(Axis.XP.rotationDegrees(25f))
        poseStack.mulPose(Axis.ZP.rotationDegrees(90f))
        poseStack.translate(-0.6,-1.4,0.2)

        collector.submitModel(
            BUTTER_MODEL,
            butterState,
            poseStack,
            RenderType.entityCutout(texture),
            lightCoords,
            OverlayTexture.NO_OVERLAY,
            0,
            null
        )
        poseStack.popPose()
    }

    fun submitPaintLayer(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        lightCoords: Int,
        state: S
    ) {
        val texture = entityTexture(state) ?: return
        val colors = state.getDataOrDefault(PAINT_COLORS_KEY, mapOf())
        var colorMix = -1
        var amplifier = 0
        colors.forEach { (color, amp) ->
            amplifier += amp
            if (colorMix == -1) {
                colorMix = ARGB.opaque(color)
                return@forEach
            }
            colorMix = ARGB.average(colorMix, ARGB.opaque(color))
        }
        if (amplifier == 0) return

        if (colorMix == -1) return
        poseStack.pushPose()

        collector.order(0).submitModel(
            parentModel,
            state,
            poseStack,
            paintOverlay(texture, amplifier, colorMix),
            lightCoords,
            OverlayTexture.NO_OVERLAY,
            alphaFromAmplifier(colorMix, amplifier),
            null,
            state.outlineColor,
            null
        )
        poseStack.popPose()
    }

    private fun entityTexture(state: S): ResourceLocation? {
        val living = renderer as? LivingEntityRenderer<*, S, M> ?: return null
        return living.getTextureLocation(state)
    }

    fun alphaFromAmplifier(rgb: Int, amplifier: Int): Int {
        val strength = (amplifier.coerceIn(0, 10) / 10f).pow(.5f).coerceIn(0f, 1f)
        val a = (strength * 0xFF).toInt().coerceIn(50, 0xFF)
        return (a shl 24) or (rgb and 0x00FFFFFF)
    }

}

class DuckyTubeRenderLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(
    parent: RenderLayerParent<S, M>
) : BodyItemAttachmentRenderLayer<S, M>(
    parent = parent,
    stackSelector = { listOf(it.legsEquipment) },
    matches = { it.`is`(PazItems.DUCKY_TUBE) },
)

class DyeVatRenderLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(
    parent: RenderLayerParent<S, M>
) : BodyItemAttachmentRenderLayer<S, M>(
    parent = parent,
    stackSelector = { listOf(it.rightHandItemStack, it.leftHandItemStack) },
    matches = { it.`is`(PazItems.DYE_BLASTER) },
)

class BodyBlockerRenderLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(
    parent: RenderLayerParent<S, M>
) : BodyItemAttachmentRenderLayer<S, M>(
    parent = parent,
    stackSelector = { listOf(it.chestEquipment) },
    matches = { it.has(PazComponents.WORN_BODY_BLOCKER) },
)

class RollerSkateRenderLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(
    parent: RenderLayerParent<S, M>
) : FeetItemAttachmentRenderLayer<S, M>(
    parent = parent,
    stackSelector = { listOf(it.feetEquipment) },
    matches = { it.`is`(PazItems.ROLLER_SKATES) && !RollerSkatesItem.isModelHidden(it) },
)

class WornPlantRenderData(val state: PlantRenderState, val renderer: PlantRenderer)
/**
 * Renders the plant worn on an entity's head [ModelPart].
 */
class PlantHeadAttachmentRenderLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(
    parent: RenderLayerParent<S, M>,
) : RenderLayer<S, M>(parent) {

    companion object {
        const val HEAD_TOP_SINK = 0.08f
        private const val HEAD_HALF_HEIGHT = 0.5f
        private const val MAX_LOOK_YAW = 75f
        private const val MAX_LOOK_PITCH = 45f

        fun findHeadPart(model: Model<*>): ModelPart? = when {
            model is HumanoidModel<*> -> model.head
            model.root().hasChild("head") -> model.root().getChild("head")
            else -> null
        }

        fun findWornPlant(entity: LivingEntity): Plant? {
            val id = (entity as PlantHeadAttachment).`plantz$getPlantId`()
            if (id < 0) return null
            val plant = entity.level().getEntity(id) as? Plant ?: return null
            return plant.takeIf { it.attachedEntity === entity }
        }

        fun wearerRendersPlant(wearer: LivingEntity): Boolean {
            val wearerRenderer = Minecraft.getInstance().entityRenderDispatcher.getRenderer(wearer)
            // port: 1.21.1 renderers (players, vanilla mobs) draw it with VanillaPlantHeadAttachmentRenderLayer
            if (wearerRenderer is net.minecraft.client.renderer.entity.LivingEntityRenderer<*, *>)
                return VanillaPlantHeadAttachmentRenderLayer.findHeadPart(wearerRenderer.model) != null
            val renderer = wearerRenderer as? RenderLayerParent<*, *> ?: return false
            return findHeadPart(renderer.model) != null
        }

        @JvmStatic
        fun extractWornPlant(entity: LivingEntity, state: LivingEntityRenderState, partialTick: Float, model: Model<*>) {
            if (findHeadPart(model) == null) return
            val plant = findWornPlant(entity) ?: return
            val renderer = Minecraft.getInstance().entityRenderDispatcher.getRenderer(plant) as? PlantRenderer ?: return
            val plantState = renderer.createRenderState()
            renderer.extractRenderState(plant, plantState, partialTick)
            val humanoidState = state as? HumanoidRenderState
            val headLocked = humanoidState?.chestEquipment?.has(PazComponents.WORN_BODY_BLOCKER) == true
            val wearerYaw = if (headLocked) state.bodyRot else state.bodyRot + state.yRot
            val wearerPitch = when {
                !headLocked -> state.xRot
                humanoidState.isCrouching -> 25f
                else -> 0f
            }
            val plantYaw = plantState.bodyRot + plantState.yRot
            plantState.renderedByWearer = false
            plantState.embeddedOnWearer = true
            plantState.rotations.identity()
            plantState.bodyRot = 180f
            plantState.yRot = Mth.wrapDegrees(plantYaw - wearerYaw).coerceIn(-MAX_LOOK_YAW, MAX_LOOK_YAW)
            plantState.xRot = (plantState.xRot - wearerPitch).coerceIn(-MAX_LOOK_PITCH, MAX_LOOK_PITCH)
            plantState.walkAnimationPos = 0f
            plantState.walkAnimationSpeed = 0f
            state.setData(PazModels.HEAD_PLANT_KEY, WornPlantRenderData(plantState, renderer))
        }
    }

    override fun submit(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        lightCoords: Int,
        state: S,
        yRot: Float,
        xRot: Float
    ) {
        val data = state.getData(PazModels.HEAD_PLANT_KEY) ?: return
        val head = findHeadPart(parentModel) ?: return
        if (!head.visible) return

        poseStack.pushPose()
        parentModel.root().translateAndRotate(poseStack)
        head.translateAndRotate(poseStack)
        poseStack.translate(0f, -(HEAD_HALF_HEIGHT - HEAD_TOP_SINK), 0f)
        poseStack.mulPose(Axis.ZP.rotationDegrees(180f))

        data.state.lightCoords = lightCoords
        data.renderer.submit(data.state, poseStack, collector, CameraRenderState.current())
        poseStack.popPose()
    }
}


abstract class FeetItemAttachmentRenderLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(
    parent: RenderLayerParent<S, M>,
    private val stackSelector: (HumanoidRenderState) -> List<ItemStack>,
    private val matches: (ItemStack) -> Boolean,
) : RenderLayer<S, M>(parent) {
    override fun submit(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        lightCoords: Int,
        state: S,
        yRot: Float,
        xRot: Float
    ) {
        val humanoidModel = parentModel as? HumanoidModel<*> ?: return
        val humanState = state as? HumanoidRenderState ?: return
        val itemStack = stackSelector(humanState).firstOrNull { matches(it) } ?: return

        poseStack.pushPose()
        humanoidModel.root().translateAndRotate(poseStack)
        renderLegItem(poseStack, collector, itemStack, lightCoords, humanoidModel.leftLeg, true)
        renderLegItem(poseStack, collector, itemStack, lightCoords, humanoidModel.rightLeg, false)
        poseStack.popPose()
    }

    fun renderLegItem(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        itemStack: ItemStack,
        lightCoords: Int,
        leg: ModelPart,
        left: Boolean,
    ) {
        poseStack.pushPose()

        leg.translateAndRotate(poseStack)
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0f))

        val minecraft = Minecraft.getInstance()
        minecraft.itemRenderer.render(
            itemStack,
            ItemDisplayContext.HEAD,
            false,
            poseStack,
            collector.bufferSource(),
            lightCoords,
            OverlayTexture.NO_OVERLAY,
            legModel(itemStack, left)
        )
        poseStack.popPose()
    }
}

// 26.1 picks the leg models with a custom_model_data string ("left"/"right"); 1.21.1 bakes them as standalone models
private fun legModel(itemStack: ItemStack, left: Boolean): BakedModel {
    val minecraft = Minecraft.getInstance()
    if (itemStack.`is`(PazItems.ROLLER_SKATES)) {
        return minecraft.modelManager.getModel(if (left) PazModels.ROLLER_SKATE_LEFT else PazModels.ROLLER_SKATE_RIGHT)
    }
    return minecraft.itemRenderer.getModel(itemStack, minecraft.level, null, 0)
}

abstract class BodyItemAttachmentRenderLayer<S : LivingEntityRenderState, M : EntityModel<in S>>(
    parent: RenderLayerParent<S, M>,
    private val stackSelector: (HumanoidRenderState) -> List<ItemStack>,
    private val matches: (ItemStack) -> Boolean,
) : RenderLayer<S, M>(parent) {

    override fun submit(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        lightCoords: Int,
        state: S,
        yRot: Float,
        xRot: Float
    ) {
        val humanoidModel = parentModel as? HumanoidModel<*> ?: return
        val humanState = state as? HumanoidRenderState ?: return
        val itemStack = stackSelector(humanState).firstOrNull { matches(it) } ?: return

        poseStack.pushPose()

        humanoidModel.root().translateAndRotate(poseStack)
        humanoidModel.body.translateAndRotate(poseStack)
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0f))

        if (itemStack.has(PazComponents.WORN_BODY_BLOCKER)) {
            poseStack.pushPose()
            //this moves worn headgear up a bit
            humanoidModel.head.y -= 3f
            poseStack.popPose()
        }

        if (state.isBaby) {
            poseStack.scale(0.5f, 0.5f, 0.5f)
            poseStack.translate(0.0, 0.5, 0.0)
        }

        val minecraft = Minecraft.getInstance()
        minecraft.itemRenderer.renderStatic(
            itemStack,
            ItemDisplayContext.HEAD,
            lightCoords,
            OverlayTexture.NO_OVERLAY,
            poseStack,
            collector.bufferSource(),
            minecraft.level,
            0
        )

        poseStack.popPose()
    }
}