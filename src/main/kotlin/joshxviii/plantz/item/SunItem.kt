package joshxviii.plantz.item

import net.minecraft.world.InteractionResult
import net.minecraft.world.item.BoneMealItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.block.LevelEvent
import net.minecraft.world.level.gameevent.GameEvent

class SunItem(properties: Properties) : Item(properties) {

    // Fabric FuelValueEvents: builder.add(SUN, baseSmeltTime * 0.5)
    override fun getBurnTime(itemStack: ItemStack, recipeType: RecipeType<*>?): Int = 50 // upstream: cookingFuel(COOKING_TIME_BAMBOO), a quarter smelt like bamboo

    // bone meal like behavior
    override fun useOn(context: UseOnContext): InteractionResult {
        val level = context.level
        val pos = context.clickedPos
        val relative = pos.relative(context.clickedFace)
        val sunStack = context.itemInHand
        if (BoneMealItem.applyBonemeal(sunStack, level, pos, context.player)) {
            if (!level.isClientSide && context.player!=null) {
                sunStack.causeUseVibration(context.player!!, GameEvent.ITEM_INTERACT_FINISH)
                level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15)
            }

            return InteractionResult.SUCCESS
        } else {
            val clickedState = level.getBlockState(pos)
            val solidBlockFace = clickedState.isFaceSturdy(level, pos, context.clickedFace)
            if (solidBlockFace && BoneMealItem.growWaterPlant(
                    sunStack,
                    level,
                    relative,
                    context.clickedFace
                )
            ) {
                if (!level.isClientSide && context.player!=null) {
                    sunStack.causeUseVibration(context.player!!, GameEvent.ITEM_INTERACT_FINISH)
                    level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, relative, 15)
                }

                return InteractionResult.SUCCESS
            } else {
                return InteractionResult.PASS
            }
        }
    }
}