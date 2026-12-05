package joshxviii.plantz.mixin.client;

import joshxviii.plantz.PazComponents;
import joshxviii.plantz.animation.HumanoidModelAnimation;
import joshxviii.plantz.compat.client.animation.KeyframeAnimation;
import joshxviii.plantz.item.RollerSkatesItem;
import joshxviii.plantz.renderer.RenderingUtilsKt;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

/**
 * HumanoidModelMixin for 1.21.1's own HumanoidModel (players, vanilla mobs). 1.21.1 has no render state, so the skating
 * flags come from the entity setupAnim receives (the renderer passes the frozen-pose values through its arguments).
 * 26.1 resets every part before posing it; 1.21.1 never resets positions it does not set, so the skate animation's
 * offsets are cleared from the initial pose before the next frame is posed.
 */
@Mixin(HumanoidModel.class)
public class HumanoidModelVanillaMixin {

    @Unique
    private KeyframeAnimation plantz$skateAnimation;
    @Unique
    private KeyframeAnimation plantz$railGrindAnimation;
    @Unique
    private boolean plantz$skatePosed;

    @Shadow @Final
    public ModelPart head;
    @Shadow @Final
    public ModelPart hat;
    @Shadow @Final
    public ModelPart rightArm;
    @Shadow @Final
    public ModelPart leftArm;
    @Shadow @Final
    public ModelPart rightLeg;
    @Shadow @Final
    public ModelPart leftLeg;
    @Shadow @Final
    public ModelPart body;

    @Inject(method = "<init>(Lnet/minecraft/client/model/geom/ModelPart;Ljava/util/function/Function;)V", at = @At("TAIL"))
    private void plantz$addAnim(ModelPart root, Function<?, ?> renderType, CallbackInfo ci) {
        plantz$skateAnimation = KeyframeAnimation.bake(HumanoidModelAnimation.roller_skate, root);
        plantz$railGrindAnimation = KeyframeAnimation.bake(HumanoidModelAnimation.rail_grind, root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void plantz$resetSkatePose(LivingEntity entity, float walkPos, float walkSpeed, float ageInTicks, float yRot, float xRot, CallbackInfo ci) {
        if (!plantz$skatePosed) return;
        plantz$skatePosed = false;
        for (ModelPart part : new ModelPart[]{head, hat, body, rightArm, leftArm, rightLeg, leftLeg}) part.resetPose();
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void plantz$setupAnim(LivingEntity entity, float walkPos, float walkSpeed, float ageInTicks, float yRot, float xRot, CallbackInfo ci) {
        var isSkating = RollerSkatesItem.Companion.isSkating(entity);
        var isRailGrinding = RollerSkatesItem.Companion.isRailGrinding(entity);
        if (isSkating || isRailGrinding) {
            var f = 1 - (walkSpeed);
            RenderingUtilsKt.scaleDownRotation(leftArm, f);
            RenderingUtilsKt.scaleDownRotation(rightArm, f);
            RenderingUtilsKt.scaleDownRotation(leftLeg, f);
            RenderingUtilsKt.scaleDownRotation(rightLeg, f);
            if (isRailGrinding) plantz$railGrindAnimation.applyWalk(0, walkSpeed, 2f, 1f);
            else plantz$skateAnimation.applyWalk(walkPos, walkSpeed, 2f, 1f);
            plantz$skatePosed = true;
        }

        var hasBodyBlocker = entity.getItemBySlot(EquipmentSlot.CHEST).has(PazComponents.WORN_BODY_BLOCKER);
        if (hasBodyBlocker) {
            head.x = 0f;
            head.z = 0f;
            head.xRot = body.xRot;
            head.yRot = body.yRot;
            head.zRot = body.zRot;
            plantz$skatePosed = true;
        }
        // 1.21.1's hat is not a child of the head
        if (isSkating || isRailGrinding || hasBodyBlocker) hat.copyFrom(head);
    }
}
