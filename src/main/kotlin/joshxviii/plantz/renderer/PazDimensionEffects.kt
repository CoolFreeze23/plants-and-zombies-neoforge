package joshxviii.plantz.renderer

import joshxviii.plantz.pazResource
import net.minecraft.client.renderer.DimensionSpecialEffects
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent

/** Time Space and Gnome Space have no sun, moon, stars or clouds (26.x `"skybox": "none"`); the sky is the biome fog colour. */
object PazDimensionEffects {
    private class NoSkyEffects : DimensionSpecialEffects(Float.NaN, true, SkyType.NONE, false, false) {
        override fun getBrightnessDependentFogColor(fogColor: Vec3, brightness: Float): Vec3 = fogColor
        override fun isFoggyAt(x: Int, y: Int): Boolean = false
    }

    fun register(event: RegisterDimensionSpecialEffectsEvent) {
        event.register(pazResource("time_space"), NoSkyEffects())
        event.register(pazResource("gnome_space"), NoSkyEffects())
    }
}
