package joshxviii.plantz

import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.levelgen.SurfaceRules
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource
import terrablender.api.Regions
import terrablender.api.SurfaceRuleManager


object PazWorldGen {

    /**
     * Was the Fabric `terrablender` entrypoint; on NeoForge it runs from FMLCommonSetupEvent.enqueueWork.
     * 1.21.1 has no data-driven material rules, so the graveyard's surface stays a TerraBlender surface rule.
     */
    fun onTerraBlenderInitialized() {
        Regions.register(OverworldRegion("graveyard"))
        SurfaceRuleManager.addSurfaceRules(SurfaceRuleManager.RuleCategory.OVERWORLD, PazMain.MODID, SurfaceRuleData.makeRules())
    }

    @JvmField val GRAVEYARD = registerBiome("graveyard")
    @JvmField val ANCIENT_EGYPT = registerBiome("ancient_egypt")
    @JvmField val JURASSIC_PERIOD = registerBiome("jurassic_period")
    @JvmField val DARK_AGES = registerBiome("dark_ages")
    @JvmField val FAR_FUTURE = registerBiome("far_future")
    @JvmField val GNOME_SPACE_BIOME = registerBiome("gnome_space")


    private fun registerBiome(name: String) : ResourceKey<Biome> {
        return ResourceKey.create(Registries.BIOME, pazResource(name) )
    }

    @JvmField val TIME_SPACE = ResourceKey.create(Registries.DIMENSION, pazResource("time_space"))
    @JvmField val GNOME_SPACE = ResourceKey.create(Registries.DIMENSION, pazResource("gnome_space"))

    fun isTimeDimension(dimension: ResourceKey<Level>): Boolean = dimension == TIME_SPACE || dimension == GNOME_SPACE

    fun initialize() {}
}

/** Upstream's `plantz:graveyard` material rule (data/plantz/worldgen/material_rule/graveyard.json). */
object SurfaceRuleData {
    private val DIRT = makeStateRule(Blocks.DIRT)
    private val MYCELIUM_BLOCK = makeStateRule(Blocks.MYCELIUM)

    internal fun makeRules(): RuleSource {
        val isAtOrAboveWaterLevel = SurfaceRules.waterBlockCheck(-1, 0)

        return SurfaceRules.ifTrue(
            SurfaceRules.isBiome(PazWorldGen.GRAVEYARD),
            SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                SurfaceRules.ifTrue(
                    SurfaceRules.ON_FLOOR,
                    SurfaceRules.ifTrue(isAtOrAboveWaterLevel, MYCELIUM_BLOCK)
                ),
                SurfaceRules.ifTrue(
                    SurfaceRules.UNDER_FLOOR,
                    DIRT
                )
            ))
        )
    }

    private fun makeStateRule(block: Block): RuleSource {
        return SurfaceRules.state(block.defaultBlockState())
    }
}