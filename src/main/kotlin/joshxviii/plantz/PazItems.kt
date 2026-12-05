package joshxviii.plantz

import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.resources.ResourceLocation
import joshxviii.plantz.PazEntities.ALL_STAR
import joshxviii.plantz.PazEntities.BACKUP_DANCER
import joshxviii.plantz.PazEntities.BARON_VON_BATS
import joshxviii.plantz.PazEntities.BROWN_COAT
import joshxviii.plantz.PazEntities.DIGGER_ZOMBIE
import joshxviii.plantz.PazEntities.DISCO_ZOMBIE
import joshxviii.plantz.PazEntities.ELECTRIC_SLIDE
import joshxviii.plantz.PazEntities.ELECTRO_TURRET
import joshxviii.plantz.PazEntities.ENGINEER_ZOMBIE
import joshxviii.plantz.PazEntities.GARGANTUAR
import joshxviii.plantz.PazEntities.GNOME
import joshxviii.plantz.PazEntities.GRAVE_DIGGER
import joshxviii.plantz.PazEntities.IMP
import joshxviii.plantz.PazEntities.NEWSPAPER_ZOMBIE
import joshxviii.plantz.PazEntities.PIRATE_CAPTAIN
import joshxviii.plantz.PazEntities.PIRATE_CAPTAIN_GHOST
import joshxviii.plantz.PazEntities.RA_ZOMBIE
import joshxviii.plantz.PazEntities.ROBO_ZOMBIE
import joshxviii.plantz.PazEntities.SOLDIER_ZOMBIE
import joshxviii.plantz.PazEntities.SUPER_BRAINZ
import joshxviii.plantz.PazEntities.ZOMBAT
import joshxviii.plantz.PazEntities.ZOMBIE_DRONE
import joshxviii.plantz.PazEntities.ZOMBIE_GOAT
import joshxviii.plantz.PazEntities.ZOMBIE_TURRET
import joshxviii.plantz.PazEntities.ZOMBIE_YETI
import joshxviii.plantz.PazTags.ItemTags.BUCKET_WEARABLE
import joshxviii.plantz.entity.zombie.PazZombie
import joshxviii.plantz.item.*
import joshxviii.plantz.item.component.*
import joshxviii.plantz.item.crafting.TransmuteRecipe
import joshxviii.plantz.recipe.DoorShieldRecipe
import net.minecraft.core.Direction
import net.minecraft.core.Holder
import net.minecraft.core.HolderSet
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponents
import net.minecraft.core.dispenser.BlockSource
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.DamageTypeTags
import net.minecraft.tags.ItemTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.*
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.food.FoodProperties
import net.minecraft.world.item.*
import net.minecraft.world.item.Item.BASE_ATTACK_DAMAGE_ID
import net.minecraft.world.item.Item.BASE_ATTACK_SPEED_ID
import net.minecraft.world.item.Items.GLASS_BOTTLE
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.DispenserBlock
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.common.DeferredSpawnEggItem
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent
import java.util.*
import java.util.function.Function
import kotlin.jvm.java

object PazItems {
    @JvmField
    val SUN: Item = registerItem(
        "sun", ::SunItem,
        properties = Item.Properties()
    )
    @JvmField
    val BRAIN: Item = registerItem(
        "brain",
        properties = Item.Properties()
            .food(FoodProperties.Builder().nutrition(5).saturationModifier(0.1F)
                // 26.1 Consumables.defaultFood().onConsume(ApplyStatusEffectsConsumeEffect(...)) (GENERIC_EAT is the default sound)
                .effect(MobEffectInstance(MobEffects.HUNGER, 180, 3), 1.0f)
                .effect(MobEffectInstance(MobEffects.CONFUSION, 200, 0), 1.0f)
                .build())
    )
    @JvmField
    val SUN_BOTTLE: Item = registerItem(
        "sun_bottle", ::SunBottleItem,
        properties = Item.Properties().craftRemainder(GLASS_BOTTLE)
    )
    @JvmField
    val SUN_BATTERY: Item = registerItem(
        "sun_battery", ::SunBatteryItem,
        properties = Item.Properties()
            .stacksTo(1)
            .rarity(Rarity.RARE)
            .component(PazComponents.STORED_SUN, StoredSun())
    )
    @JvmField
    val WATERING_CAN: Item = registerItem(
        "watering_can", ::WateringCanItem,
        properties = Item.Properties()
            .stacksTo(1)
            .component(PazComponents.STORED_WATER, StoredWater())
    )
    @JvmField
    val GARDENING_GLOVE: Item = registerItem(
        "gardening_glove", ::GardeningGloveItem, // 26.1 repairable(LEATHER): GardeningGloveItem.isValidRepairItem
        properties = Item.Properties()
            .stacksTo(1)
            .rarity(Rarity.UNCOMMON)
            .durability(325) // 26.1 enchantable(10): GardeningGloveItem.getEnchantmentValue
            .component(DataComponents.TOOL, GardeningGloveItem.createToolProperties())
            .attributes(
                ItemAttributeModifiers.builder()
                    .add(Attributes.ENTITY_INTERACTION_RANGE, AttributeModifier(BASE_ATTACK_DAMAGE_ID, 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.ANY)
                    .add(Attributes.ATTACK_SPEED, AttributeModifier(BASE_ATTACK_SPEED_ID, -0.1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.ANY)
                    .build()
            )
    )
    @JvmField
    val BRAINZIUM: Item = registerItem(
        "brainzium",
        properties = Item.Properties()
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    )
    @JvmField
    val BRAINZ_ALLOY: Item = registerItem(
        "brainz_alloy",
        properties = Item.Properties()
    )
    @JvmField
    val NEWSPAPER: Item = registerItem(
        "newspaper", ::NewspaperItem,
        properties = Item.Properties()
            // 26.1 BREAK_SOUND (shield break): NewspaperItem.getBreakingSound
            .component(PazComponents.BLOCKS_ATTACKS, BlocksAttacks(
                0.25f,
                1.0f,
                listOf(BlocksAttacks.DamageReduction(90.0f, 0.0f, 0.9f)),
                blockSound = PazSounds.PROJECTILE_HIT_PAPER.value(),
                disableSound = SoundEvents.SHIELD_BREAK
            ))
            .component(PazComponents.BLOCK_BREAK_CHANCE, BlockBreakChanceComponent(0.08f))
    )
    @JvmField
    val TACO: Item = registerItem(
        "taco",
        properties = Item.Properties().food(FoodProperties.Builder().nutrition(10).saturationModifier(1.1f).build())
    )
    @JvmField
    val DOOR_SHIELD: Item = registerItem(
        "door_shield", ::DoorShieldItem, // 26.1 EQUIPPABLE(OFFHAND), BREAK_SOUND: see DoorShieldItem
        properties = Item.Properties()
            .durability(336)
            .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(
                    Attributes.ARMOR,
                    AttributeModifier(pazResource("door_shield"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.HAND
                ).build())
            .component(PazComponents.DOOR_SHIELD, DoorShieldComponent())
            .component(PazComponents.BLOCKS_ATTACKS, BlocksAttacks(
                0.25f,
                1.0f,
                listOf(BlocksAttacks.DamageReduction(90.0f, 0.0f, 1.0f)),
                blockSound = SoundEvents.SHIELD_BLOCK,
                disableSound = SoundEvents.SHIELD_BREAK
            ))
    )
    @JvmField
    val DUCKY_TUBE: Item = registerItem(
        "ducky_tube", ::DuckTubeItem, // 26.1 EQUIPPABLE(LEGS) + repairable(PHANTOM_MEMBRANE): see DuckTubeItem
        properties = Item.Properties()
            .durability(200)
            // 26.1 enchantable(1): DuckTubeItem.getEnchantmentValue
            .attributes(
                ItemAttributeModifiers.builder()
                    .add(
                        Attributes.WATER_MOVEMENT_EFFICIENCY,
                        AttributeModifier(pazResource("ducky_tube"), 1.5, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.LEGS
                    ).build())
    )
    @JvmField
    val COFFIN: Item = registerItem(
        "coffin", ::CoffinItem, // 26.1 EQUIPPABLE(CHEST), repairable(PLANKS), enchantable(1), BREAK_SOUND: see CoffinItem
        properties = Item.Properties()
            .durability(60)
            .component(PazComponents.WORN_BODY_BLOCKER, WornBodyBlockerComponent)
            .component(PazComponents.BLOCKS_ATTACKS, BlocksAttacks(
                0.0f,
                1.0f,
                listOf(BlocksAttacks.DamageReduction(360.0f, 0.0f, 1.0f)),
                blockSound = SoundEvents.SHIELD_BLOCK,
                disableSound = SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR
            ))
    )
    @JvmField val WHITE_BALLOON: Item = registerItem("white_balloon", {BalloonItem(it, DyeColor.WHITE)}, properties = Item.Properties())
    @JvmField val LIGHT_GRAY_BALLOON: Item = registerItem("light_gray_balloon", {BalloonItem(it, DyeColor.LIGHT_GRAY)}, properties = Item.Properties())
    @JvmField val GRAY_BALLOON: Item = registerItem("gray_balloon", {BalloonItem(it, DyeColor.GRAY)}, properties = Item.Properties())
    @JvmField val BLACK_BALLOON: Item = registerItem("black_balloon", {BalloonItem(it, DyeColor.BLACK)}, properties = Item.Properties())
    @JvmField val BROWN_BALLOON: Item = registerItem("brown_balloon", {BalloonItem(it, DyeColor.BROWN)}, properties = Item.Properties())
    @JvmField val RED_BALLOON: Item = registerItem("red_balloon", {BalloonItem(it, DyeColor.RED)}, properties = Item.Properties())
    @JvmField val ORANGE_BALLOON: Item = registerItem("orange_balloon", {BalloonItem(it, DyeColor.ORANGE)}, properties = Item.Properties())
    @JvmField val YELLOW_BALLOON: Item = registerItem("yellow_balloon", {BalloonItem(it, DyeColor.YELLOW)}, properties = Item.Properties())
    @JvmField val LIME_BALLOON: Item = registerItem("lime_balloon", {BalloonItem(it, DyeColor.LIME)}, properties = Item.Properties())
    @JvmField val GREEN_BALLOON: Item = registerItem("green_balloon", {BalloonItem(it, DyeColor.GREEN)}, properties = Item.Properties())
    @JvmField val CYAN_BALLOON: Item = registerItem("cyan_balloon", {BalloonItem(it, DyeColor.CYAN)}, properties = Item.Properties())
    @JvmField val LIGHT_BLUE_BALLOON: Item = registerItem("light_blue_balloon", {BalloonItem(it, DyeColor.LIGHT_BLUE)}, properties = Item.Properties())
    @JvmField val BLUE_BALLOON: Item = registerItem("blue_balloon", {BalloonItem(it, DyeColor.BLUE)}, properties = Item.Properties())
    @JvmField val PURPLE_BALLOON: Item = registerItem("purple_balloon", {BalloonItem(it, DyeColor.PURPLE)}, properties = Item.Properties())
    @JvmField val MAGENTA_BALLOON: Item = registerItem("magenta_balloon", {BalloonItem(it, DyeColor.MAGENTA)}, properties = Item.Properties())
    @JvmField val PINK_BALLOON: Item = registerItem("pink_balloon", {BalloonItem(it, DyeColor.PINK)}, properties = Item.Properties())
    val balloonByColor = mapOf(
        DyeColor.WHITE to      WHITE_BALLOON,
        DyeColor.LIGHT_GRAY to LIGHT_GRAY_BALLOON,
        DyeColor.GRAY to       GRAY_BALLOON,
        DyeColor.BLACK to      BLACK_BALLOON,
        DyeColor.BROWN to      BROWN_BALLOON,
        DyeColor.RED to        RED_BALLOON,
        DyeColor.ORANGE to     ORANGE_BALLOON,
        DyeColor.YELLOW to     YELLOW_BALLOON,
        DyeColor.LIME to       LIME_BALLOON,
        DyeColor.GREEN to      GREEN_BALLOON,
        DyeColor.CYAN to       CYAN_BALLOON,
        DyeColor.LIGHT_BLUE to LIGHT_BLUE_BALLOON,
        DyeColor.BLUE to       BLUE_BALLOON,
        DyeColor.PURPLE to     PURPLE_BALLOON,
        DyeColor.MAGENTA to    MAGENTA_BALLOON,
        DyeColor.PINK to       PINK_BALLOON
    )
    @JvmField
    val DYE_BLASTER: Item = registerItem(
        "dye_blaster", ::DyeBlasterItem, // 26.1 repairable(BRAINZ_ALLOY): DyeBlasterItem.isValidRepairItem
        properties = Item.Properties()
            .durability(855) // 26.1 enchantable(1): DyeBlasterItem.getEnchantmentValue
            .stacksTo(1)
    )
    @JvmField
    val SUN_STAFF: Item = registerItem(
        "sun_staff", ::SunStaffItem,
        properties = Item.Properties()
            .rarity(Rarity.RARE) // 26.1 useCooldown(2), enchantable(1): see SunStaffItem
            .durability(560)
            .stacksTo(1)
    )
    @JvmField
    val BARON_STAFF: Item = registerItem(
        "baron_staff", ::BaronStaffItem,
        properties = Item.Properties()
            .rarity(Rarity.EPIC) // 26.1 useCooldown(1), enchantable(1): see BaronStaffItem
            .durability(560)
    )
    @JvmField
    val ROLLER_SKATES: Item = registerItem(
        "roller_skates", ::RollerSkatesItem, // 26.1 EQUIPPABLE(FEET, roller_skates asset), repairable(BRAINZ_ALLOY), enchantable(1): see RollerSkatesItem
        properties = Item.Properties()
            .rarity(Rarity.RARE)
            .durability(750)
            .attributes(
                ItemAttributeModifiers.builder()
                    .add(
                        Attributes.MOVEMENT_SPEED,
                        AttributeModifier(pazResource("roller_skates"), 0.75, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        EquipmentSlotGroup.FEET
                    ).build())
    )
    @JvmField
    val FOOTBALL_HELMET: Item = registerItem(
        "football_helmet", ::FootballHelmetItem, // 26.1 humanoidArmor(CHAINMAIL, HELMET) + EQUIPPABLE(HEAD): see FootballHelmetItem
        properties = Item.Properties()
            .durability(FootballHelmetItem.DURABILITY)
            .component(PazComponents.PROTECTS_HEAD, ProtectsHeadDataComponent()
            )
            .component(
                DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                    .add(
                        Attributes.ARMOR,
                        AttributeModifier(pazResource("football_helmet"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HEAD
                    ).build()
            )
    )
    @JvmField
    val PARTY_HAT: Item = registerItem(
        "party_hat", ::PartyHatItem, // 26.1 EQUIPPABLE(HEAD) with the leather equip sound, enchantable(1): see PartyHatItem
        properties = Item.Properties()
            .durability(85)
            .component(
                DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                    .add(
                        Attributes.ARMOR,
                        AttributeModifier(pazResource("party_hat"), 1.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HEAD
                    ).build()
            )
    )
    @JvmField
    val BLUEPRINT: Item = registerItem(
        "blueprint", ::BlueprintItem, // 26.1 BREAK_SOUND (wolf armor break): BlueprintItem.getBreakingSound
        properties = Item.Properties()
            .stacksTo(1)
            .durability(20)
            .component(PazComponents.BRAINZ_ALLOY_COST, BrainzAlloyCost())
    )
    @JvmField
    val LETTER: Item = registerItem(
        "letter", ::LetterItem,
        properties = Item.Properties().stacksTo(1)
            .component(PazComponents.LETTER_DATA, LetterDataComponent())
    )
    @JvmField
    val REWARD_LETTER: Item = registerItem(
        "reward_letter", ::RewardLetterItem,
        properties = Item.Properties()
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    )
    @JvmField
    val ALMANAC: Item = registerItem(
        "almanac", ::AlmanacItem,
        properties = Item.Properties().stacksTo(1)
            .component(PazComponents.ALMANAC_DATA, AlmanacDataComponent())
    )
    @JvmField
    val SEED_PACKET: Item = registerItem(
        "seed_packet", ::SeedPacketItem,
        properties = Item.Properties()
            .component(PazComponents.SUN_COST, SunCost())
            .component(PazComponents.USE_COOLDOWN, UseCooldown(0f))
    )
    @JvmField
    val PLANT_POT_MINECART: Item = registerItem(
        "plant_pot_minecart", ::PlantPotMinecartItem,
        properties = Item.Properties().stacksTo(1)
    )
    @JvmField
    val PLANT_POT_HELMET: Item = registerItem(
        "plant_pot_helmet", ::PlantPotHelmetItem, // 26.1 EQUIPPABLE(HEAD) + repairable(BRICK): see PlantPotHelmetItem
        properties = Item.Properties()
            .durability(385) // 26.1 enchantable(1): PlantPotHelmetItem.getEnchantmentValue
            .rarity(Rarity.UNCOMMON)
    )
    @JvmField
    val MUSIC_DISC_GRASSY_GROOVE: Item = registerItem(
        "music_disc_grassy_groove",
        properties = Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).jukeboxPlayable(PazJukeboxSongs.GRASSY_GROOVE)
    )

    @JvmField val BROWN_COAT_SPAWN_EGG: Item = registerSpawnEgg(BROWN_COAT)
    @JvmField val NEWSPAPER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(NEWSPAPER_ZOMBIE)
    @JvmField val DIGGER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(DIGGER_ZOMBIE)
    @JvmField val ENGINEER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(ENGINEER_ZOMBIE)
    @JvmField val ZOMBIE_DRONE_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_DRONE)
    @JvmField val ZOMBIE_TURRET_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_TURRET)
    @JvmField val ELECTRO_TURRET_SPAWN_EGG: Item = registerSpawnEgg(ELECTRO_TURRET)
    @JvmField val ZOMBIE_YETI_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_YETI)
    @JvmField val DISCO_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(DISCO_ZOMBIE)
    @JvmField val BACKUP_DANCER_SPAWN_EGG: Item = registerSpawnEgg(BACKUP_DANCER)
    @JvmField val ALL_STAR_SPAWN_EGG: Item = registerSpawnEgg(ALL_STAR)
    @JvmField val GRAVE_DIGGER_SPAWN_EGG: Item = registerSpawnEgg(GRAVE_DIGGER)
    @JvmField val RA_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(RA_ZOMBIE)
    @JvmField val SOLDIER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(SOLDIER_ZOMBIE)
    @JvmField val ROBO_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(ROBO_ZOMBIE)
    @JvmField val PIRATE_CAPTAIN_SPAWN_EGG: Item = registerSpawnEgg(PIRATE_CAPTAIN)
    @JvmField val PIRATE_CAPTAIN_GHOST_SPAWN_EGG: Item = registerSpawnEgg(PIRATE_CAPTAIN_GHOST)
    @JvmField val SUPER_BRAINZ_SPAWN_EGG: Item = registerSpawnEgg(SUPER_BRAINZ)
    @JvmField val IMP_SPAWN_EGG: Item = registerSpawnEgg(IMP)
    @JvmField val GARGANTUAR_SPAWN_EGG: Item = registerSpawnEgg(GARGANTUAR)
    @JvmField val ELECTRIC_SLIDE_SPAWN_EGG: Item = registerSpawnEgg(ELECTRIC_SLIDE)
    @JvmField val BARON_VON_BATS_SPAWN_EGG: Item = registerSpawnEgg(BARON_VON_BATS)
    @JvmField val ZOMBAT_SPAWN_EGG: Item = registerSpawnEgg(ZOMBAT)
    @JvmField val ZOMBIE_GOAT_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_GOAT)

    @JvmField val GNOME_SPAWN_EGG: Item = registerSpawnEgg(GNOME)

    private fun registerItem(
        name: String,
        itemFactory: Function<Item.Properties, Item> = Function { p: Item.Properties -> Item(p) },
        properties: Item.Properties = Item.Properties()
    ) : Item {
        val key = ResourceKey.create(Registries.ITEM, pazResource(name) )
        val item = itemFactory.apply(properties)
        Registry.register(BuiltInRegistries.ITEM, key, item)
        return item
    }

    private fun registerSpawnEgg(type: EntityType<out Mob>): Item {
        val entityId = EntityType.getKey(type).path
        // 26.1 eggs have full-colour textures (white keeps the 1.21.1 egg tint off them) and dispense like vanilla ones
        return registerItem(
           "${entityId}_spawn_egg", { DeferredSpawnEggItem({ type }, 0xFFFFFF, 0xFFFFFF, it) },
            Item.Properties()
        )
    }

    /**
     * Fabric's `DefaultItemComponentEvents.MODIFY`, called from the mod-bus `ModifyDefaultComponentsEvent`.
     * 26.1 applied [bucketHeadItem] to the #plantz:bucket_wearable tag; this event runs before tags load, so it uses the
     * items that tag lists. 26.1's EQUIPPABLE(HEAD, iron equip sound) is BucketItemHelmetMixin (head slot, by the tag)
     * and LivingEntityBucketEquipSoundMixin (equip sound) on 1.21.1.
     */
    @JvmStatic
    fun modifyDefaultComponents(event: ModifyDefaultComponentsEvent) {
        for (id in BUCKET_WEARABLE_ITEMS) {
            val item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null) ?: continue
            event.modify(item) { builder -> bucketHeadItem(builder, item) }
        }
    }

    /** 26.1 `Enchantable` on items whose classes aren't the mod's, see ItemEnchantabilityMixin. */
    @JvmStatic
    fun enchantabilityOf(item: Item): Int = when (item) {
        Items.BUCKET, PazBlocks.CONE.asItem() -> 10
        else -> 0
    }

    /** The items data/plantz/tags/item/bucket_wearable.json lists. */
    private val BUCKET_WEARABLE_ITEMS = listOf("minecraft:bucket", "farmersdelight:skillet")

    fun bucketHeadItem(builder: DataComponentPatch.Builder, item: Item) {
        builder.set(PazComponents.PROTECTS_HEAD, ProtectsHeadDataComponent(
            blockSound = PazSounds.PROJECTILE_HIT_BUCKET
        ))
        // 26.1 Enchantable(10): BucketItemHelmetMixin
        builder.set(PazComponents.BLOCK_BREAK_CHANCE, BlockBreakChanceComponent(0.05f))
        builder.set(DataComponents.ATTRIBUTE_MODIFIERS, item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
            .withModifierAdded(
                Attributes.ARMOR,
                AttributeModifier(pazResource("bucket"), 15.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.HEAD
            ).withModifierAdded(
                Attributes.ARMOR_TOUGHNESS,
                AttributeModifier(pazResource("bucket"), 8.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.HEAD
            ).withModifierAdded(
                Attributes.KNOCKBACK_RESISTANCE,
                AttributeModifier(pazResource("bucket"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                EquipmentSlotGroup.HEAD
            )
        )
    }

    fun initialize() {
        // Fuel (Fabric FuelValueEvents): SunItem / NewspaperItem override getBurnTime.
        TransmuteRecipe.initialize()
        DoorShieldRecipe.register()

        // Composting (26.1 ComposterBlock.COMPOSTABLES): NeoForge's compostables data map, data/neoforge/data_maps/item/compostables.json

        // Dispenser behavior
        DispenserBlock.registerBehavior(
            SEED_PACKET, object : DefaultDispenseItemBehavior() {
            public override fun execute(source: BlockSource, dispensed: ItemStack): ItemStack {
                val level = source.level

                val dispenserPos = source.pos
                val facing = source.state().getValue(DispenserBlock.FACING)
                val plantPos = dispenserPos.relative(facing)

                val result = SeedPacketItem.tryPlantFromDispenser(
                    level = level,
                    itemStack = dispensed,
                    dispenserPos = dispenserPos,
                    pos = plantPos,
                    face = facing,
                    horizontalDir = if (facing.axis.isHorizontal) facing else Direction.getRandom(level.random),
                )

                if (result) {
                    dispensed.shrink(1)
                    playAnimation(source, facing)
                    return dispensed
                }
                else return dispensed
            }
        })

        balloonByColor.values.forEach {
            DispenserBlock.registerBehavior(
                it, object : DefaultDispenseItemBehavior() {
                    public override fun execute(source: BlockSource, dispensed: ItemStack): ItemStack {
                        val level = source.level

                        val dispenserPos = source.pos
                        val facing = source.state().getValue(DispenserBlock.FACING)
                        val balloonPos = dispenserPos.relative(facing)

                        val balloonItem = dispensed.item as? BalloonItem ?: return super.execute(source, dispensed)
                        val balloonEntity = PazEntities.BALLOON.create(level)?: return dispensed
                        balloonEntity.dyeColor = balloonItem.color
                        val center = balloonPos.center
                        balloonEntity.moveTo(center.x, center.y, center.z)
                        balloonEntity.applyImpulse(Vec3.atLowerCornerOf(facing.normal), pow = 0.15f, uncertainty = 20.0f)

                        if (level.addFreshEntity(balloonEntity)) {
                            balloonEntity.playSound(PazSounds.BALLOON_INFLATE)
                            dispensed.shrink(1)
                            playAnimation(source, facing)

                            for (entity in level.getEntitiesOfClass(
                                LivingEntity::class.java,
                                AABB(balloonPos),
                                EntitySelector.NO_SPECTATORS
                            )) {
                                if (entity is PazZombie && !entity.canEquipBalloons()) continue
                                balloonEntity.setLeashedTo(entity, true)
                                break
                            }

                            return dispensed
                        } else {
                            balloonEntity.discard()
                            return dispensed
                        }
                    }
                }
            )
        }

        DispenserBlock.registerProjectileBehavior(SUN_BOTTLE)

        DispenserBlock.registerBehavior(PLANT_POT_MINECART, PlantPotMinecartItem.DISPENSE_ITEM_BEHAVIOR)

        // 26.1 Equippable items are dispensable onto mobs/players by default
        listOf(FOOTBALL_HELMET, PLANT_POT_HELMET, DUCKY_TUBE, ROLLER_SKATES, PARTY_HAT, PazBlocks.CONE.asItem(), PazBlocks.BRAINZ_FLAG_BLOCK.asItem(), PazBlocks.PLANTZ_FLAG_BLOCK.asItem()).forEach {
            DispenserBlock.registerBehavior(it, ArmorItem.DISPENSE_ITEM_BEHAVIOR)
        }
    }
}

/** 26.1's party hat: EQUIPPABLE(HEAD) with the leather equip sound, enchantable(1). */
private class PartyHatItem(properties: Item.Properties) : Item(properties), Equipable {
    override fun getEquipmentSlot(): EquipmentSlot = EquipmentSlot.HEAD

    override fun getEquipSound(): Holder<SoundEvent> = SoundEvents.ARMOR_EQUIP_LEATHER

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> =
        swapWithEquipmentSlot(level, player, hand, EquipmentSlot.HEAD)

    override fun getEnchantmentValue(stack: ItemStack): Int = 1
}
