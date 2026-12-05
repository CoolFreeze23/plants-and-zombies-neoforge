package joshxviii.plantz.item

import joshxviii.plantz.PazSounds
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.UseAnim
import net.minecraft.world.level.Level

class SunStaffItem(properties: Properties) : Item(properties) {
    companion object {
        const val USE_DURATION = 8
        private const val BEAM_RANGE = 14.0
        private const val BEAM_WIDTH = 0.1
        private const val BEAM_DAMAGE = 7.0f
        private const val BEAM_COLOR = 0xFF00FF
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        player.startUsingItem(hand)
        return InteractionResultHolder.consume(player.getItemInHand(hand))
    }

    // 26.1 useCooldown(2): two seconds between uses
    override fun finishUsingItem(stack: ItemStack, level: Level, entity: LivingEntity): ItemStack {
        (entity as? Player)?.cooldowns?.addCooldown(this, 40)
        return stack
    }

    // 26.1 enchantable(1)
    override fun getEnchantmentValue(stack: ItemStack): Int = 1

    override fun onUseTick(level: Level, livingEntity: LivingEntity, itemStack: ItemStack, ticksRemaining: Int) {
        if (ticksRemaining==USE_DURATION)
            level.playSound(livingEntity, livingEntity.blockPosition(), PazSounds.PLANT_GENERATE_SUN, livingEntity.soundSource, 1.0f, 0.5f)
        if (ticksRemaining==1) healingBeam(level, livingEntity, itemStack, BEAM_DAMAGE)
    }

    private fun healingBeam(
        level: Level,
        livingEntity: LivingEntity,
        itemStack: ItemStack?,
        damage: Float
    ) {

    }

    override fun getUseDuration(itemStack: ItemStack, user: LivingEntity): Int {
        return USE_DURATION
    }

    // 26.1 ItemUseAnimation.SPEAR (raised overhead): 1.21.1's closest is the trident's
    override fun getUseAnimation(itemStack: ItemStack): UseAnim = UseAnim.SPEAR
}