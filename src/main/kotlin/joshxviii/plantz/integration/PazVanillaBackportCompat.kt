package joshxviii.plantz.integration

import joshxviii.plantz.PazMain.MODID
import joshxviii.plantz.compat.ai.SpearUseGoal
import joshxviii.plantz.pazResource
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.repository.Pack
import net.minecraft.server.packs.repository.PackSource
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.item.Item
import net.neoforged.fml.ModList
import net.neoforged.neoforge.event.AddPackFindersEvent
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent

/**
 * Vanilla Backport (`vanillabackport`) registers newer vanilla content (pale garden, leaf litter, firefly bushes,
 * copper tools and chests, shelves, spears, ...) under the `minecraft` namespace on 1.21.1. When it is installed, this
 * restores what the port had to drop from the 26.1 original:
 * - the built-in data pack `resourcepacks/vanillabackport_compat` (graveyard pale moss / leaf litter / firefly bushes,
 *   pale oak dead trees with moss and litter, gravestones on pale moss, the copper shovel advancement icon);
 * - copper tools and spears for gnomes ([item]);
 * - the 26.1 spear fighting of gnomes and zombies ([joshxviii.plantz.compat.KineticWeapon], [SpearUseGoal]);
 * - the `on_shelf` item transform on its shelves (`ShelfRendererMixin`);
 * - its 26.1 sound events, which [joshxviii.plantz.PazCompatSounds] prefers over the port's stand-ins.
 * Optional tag entries such as `minecraft:pale_moss_carpet` or `minecraft:pale_garden` resolve on their own.
 */
object PazVanillaBackportCompat {
    const val MOD_ID = "vanillabackport"

    @JvmField val LOADED: Boolean = ModList.get().isLoaded(MOD_ID)

    private val PACK_LOCATION: ResourceLocation = pazResource("resourcepacks/vanillabackport_compat")

    private const val MOD_SPEAR_GOAL = "com.blackgear.vanillabackport.common.level.entities.ai.goal.SpearUseGoal"

    fun addPackFinders(event: AddPackFindersEvent) {
        if (!LOADED || event.packType != PackType.SERVER_DATA) return
        event.addPackFinders(
            PACK_LOCATION,
            PackType.SERVER_DATA,
            Component.literal("Plants & Zombies: Vanilla Backport features"),
            PackSource.BUILT_IN,
            true,
            Pack.Position.TOP
        )
    }

    /** The `minecraft:` item [id] when Vanilla Backport registers it, else [fallback]. */
    @JvmStatic
    fun item(id: String, fallback: Item): Item =
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.withDefaultNamespace(id)).orElse(fallback)

    /**
     * Vanilla Backport gives every zombie its own copy of 26.1's spear goal when the zombie joins a level. The mod's
     * mobs already have the port's [SpearUseGoal] (gnomes, and zombies through `addBehaviourGoalsNoMelee`), so they
     * drop the backport's copy; the mod's zombies that have none get the port's goal in its place. Vanilla mobs keep
     * the backport's goal. Runs after the backport's join handler.
     */
    fun onEntityJoinLevel(event: EntityJoinLevelEvent) {
        if (!LOADED || event.level.isClientSide) return
        val mob = event.entity as? Monster ?: return
        if (BuiltInRegistries.ENTITY_TYPE.getKey(mob.type).namespace != MODID) return
        val goals = mob.goalSelector.availableGoals
        val modGoals = goals.filter { it.goal.javaClass.name == MOD_SPEAR_GOAL }
        if (modGoals.isEmpty()) return
        val hasOwnGoal = goals.any { it.goal is SpearUseGoal<*> }
        modGoals.forEach { mob.goalSelector.removeGoal(it.goal) }
        if (!hasOwnGoal) mob.goalSelector.addGoal(modGoals.first().priority, SpearUseGoal(mob, 1.0, 1.0, 10.0f, 2.0f))
    }
}
