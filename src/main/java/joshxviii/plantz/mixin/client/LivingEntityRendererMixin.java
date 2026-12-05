package joshxviii.plantz.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import joshxviii.plantz.item.RollerSkatesItem;
import joshxviii.plantz.renderer.*;
import joshxviii.plantz.mixin.LivingEntityAccessor;
import joshxviii.plantz.compat.client.model.EntityModel;
import joshxviii.plantz.compat.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import joshxviii.plantz.compat.client.renderer.LivingEntityRenderer;
import joshxviii.plantz.compat.client.renderer.layers.RenderLayerParent;
import joshxviii.plantz.compat.client.renderer.layers.RenderLayer;
import joshxviii.plantz.compat.client.state.LivingEntityRenderState;
import joshxviii.plantz.compat.client.CameraRenderState;
import joshxviii.plantz.compat.ARGB;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static joshxviii.plantz.PazModels.*;

/**
 * Port: targets the compat 26.1-style LivingEntityRenderer the mod's renderers run on; 1.21.1's own living renderer
 * (players, vanilla mobs) gets the same from LivingEntityRendererVanillaMixin.
 */
@Mixin(LivingEntityRenderer.class)
abstract public class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> implements RenderLayerParent<S, M> {

    @Shadow
    protected abstract boolean addLayer(RenderLayer<S, M> layer);

    @Inject(method = "<init>(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;Ljoshxviii/plantz/compat/client/model/EntityModel;F)V", at = @At("TAIL"))
    private void plantz$addDuckyTubeLayer(EntityRendererProvider.Context context, M model, float shadow, CallbackInfo ci) {
        //TODO try to consolidate these into one render layer
        this.addLayer(new DuckyTubeRenderLayer<>(this));
        this.addLayer(new DyeVatRenderLayer<>(this));
        this.addLayer(new BodyBlockerRenderLayer<>(this));
        this.addLayer(new RollerSkateRenderLayer<>(this));
        this.addLayer(new PlantHeadAttachmentRenderLayer<>(this));

        this.addLayer(new SpecialEffectsLayer<>(this));
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Ljoshxviii/plantz/compat/client/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void checkForHypnoEffect(T entity, S state, float partialTicks, CallbackInfo ci) {
        boolean hasHypno = ((LivingEntityAccessor) entity).plantz$getHypnoId();
        state.setData(HAS_HYPNO_KEY, hasHypno);
        boolean hasChill = ((LivingEntityAccessor) entity).plantz$getChillId();
        state.setData(HAS_CHILL_KEY, hasChill);
        boolean hasFrozen = ((LivingEntityAccessor) entity).plantz$getFrozenId();
        state.setData(HAS_FROZEN_KEY, hasFrozen);
        boolean hasButter = ((LivingEntityAccessor) entity).plantz$getButterId();
        state.setData(HAS_BUTTER_KEY, hasButter);
        Map<Integer, Integer> paintColors = ((LivingEntityAccessor) entity).plantz$getPaintedColors();
        state.setData(PAINT_COLORS_KEY, paintColors);

        PlantHeadAttachmentRenderLayer.extractWornPlant(entity, state, partialTicks, this.getModel());
        state.setData(IS_SKATING, RollerSkatesItem.Companion.isSkating(entity));
        state.setData(IS_RAIL_GRINDING, RollerSkatesItem.Companion.isRailGrinding(entity));

        if (hasFrozen && plantz$hasPreviousState) {
            state.ageInTicks = plantz$ageInTicks;
            state.walkAnimationPos = plantz$walkAnimationPos;
            state.walkAnimationSpeed = plantz$walkAnimationSpeed;
            state.bodyRot = plantz$bodyRot;
            state.yRot = plantz$yRot;
            state.xRot = plantz$xRot;
        } else {
            plantz$ageInTicks = state.ageInTicks;
            plantz$walkAnimationPos = state.walkAnimationPos;
            plantz$walkAnimationSpeed = state.walkAnimationSpeed;
            plantz$bodyRot = state.bodyRot;
            plantz$yRot = state.yRot;
            plantz$xRot = state.xRot;
        }
        plantz$hasPreviousState = true;
    }

    @Unique private boolean plantz$hasPreviousState;
    @Unique private float plantz$ageInTicks;
    @Unique private float plantz$walkAnimationPos;
    @Unique private float plantz$walkAnimationSpeed;
    @Unique private float plantz$bodyRot;
    @Unique private float plantz$yRot;
    @Unique private float plantz$xRot;

    @Unique
    private static final int PLANTZ_HYPNO_TINT = ARGB.opaque(0xD036FF);
    @Unique
    private static final int PLANTZ_FREEZE_TINT = ARGB.opaque(0x0098DC);
    @Unique
    private static final int PLANTZ_BUTTER_TINT = ARGB.opaque(0xdbdc8c);

    @ModifyExpressionValue(
        method = "submit(Ljoshxviii/plantz/compat/client/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Ljoshxviii/plantz/compat/client/renderer/SubmitNodeCollector;Ljoshxviii/plantz/compat/client/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Ljoshxviii/plantz/compat/ARGB;multiply(II)I")
    )
    private int plantz$applyHypnoTint(int tintedColor, S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        AtomicInteger finalColor = new AtomicInteger(tintedColor);

        if (state.getDataOrDefault(HAS_HYPNO_KEY, false)) {
            finalColor.set(ARGB.multiply(finalColor.get(), PLANTZ_HYPNO_TINT));
        }
        if (state.getDataOrDefault(HAS_CHILL_KEY, false) || state.getDataOrDefault(HAS_FROZEN_KEY, false)) {
            finalColor.set(ARGB.multiply(finalColor.get(), PLANTZ_FREEZE_TINT));
        }
        if (state.getDataOrDefault(HAS_BUTTER_KEY, false)) {
            finalColor.set(ARGB.multiply(finalColor.get(), PLANTZ_BUTTER_TINT));
        }

        // multiple colors end up just looking black. not gonna use this for now.
//        Map<Integer, Integer> colors = state.getDataOrDefault(PAINT_COLORS_KEY, new HashMap<>());
//        colors.forEach( (color, amplifier) -> {
//            if (color != -1) finalColor.set(ARGB.multiply(finalColor.get(), ARGB.opaque(color)));
//        });

        return finalColor.get();
    }
}
