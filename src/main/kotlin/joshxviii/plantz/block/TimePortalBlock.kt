package joshxviii.plantz.block

import com.mojang.serialization.MapCodec
import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazWorldGen
import joshxviii.plantz.block.entity.TimeMachineBlockEntity
import joshxviii.plantz.api.getTimeMachineManager
import joshxviii.plantz.block.entity.TimePortalBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.*
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.GameRules
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.level.portal.DimensionTransition
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import kotlin.math.max

class TimePortalBlock(properties: Properties) : BaseEntityBlock(properties), SimpleWaterloggedBlock, Portal {

    companion object {
        val CODEC: MapCodec<TimePortalBlock> = simpleCodec(::TimePortalBlock)
        // 26.1 Shapes.rotateAll
        val SHAPES: Map<Direction, VoxelShape> = column(16.0, 2.0, 0.0, 16.0).let { north ->
            PazShapes.rotateHorizontal(north).apply {
                put(Direction.UP, PazShapes.rotate(north, PazShapes.BLOCK_ROT_X_270))
                put(Direction.DOWN, PazShapes.rotate(north, PazShapes.BLOCK_ROT_X_90))
            }
        }

        val FACING: EnumProperty<Direction> = DirectionalBlock.FACING
        val WATERLOGGED: BooleanProperty = BlockStateProperties.WATERLOGGED
    }

    override fun <T : BlockEntity> getTicker(
        level: Level,
        blockState: BlockState,
        type: BlockEntityType<T>
    ): BlockEntityTicker<T>? {
        return if (type == PazBlocks.TIME_PORTAL_ENTITY)
            BlockEntityTicker { level, pos, state, blockEntity -> TimePortalBlockEntity.tick(level, pos, state, blockEntity as TimePortalBlockEntity) }
        else
            null
    }

    override fun codec(): MapCodec<out TimePortalBlock> = CODEC

    override fun newBlockEntity(worldPosition: BlockPos, blockState: BlockState): BlockEntity = TimePortalBlockEntity(worldPosition, blockState)

    init {
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(FACING, WATERLOGGED)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState {
        return defaultBlockState()
            .setValue(FACING, context.horizontalDirection)
            .setValue(WATERLOGGED, false)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
        return SHAPES.getValue(state.getValue(FACING))
    }

    override fun getFluidState(state: BlockState): FluidState {
        return if (state.getValue(TimeMachineBlock.WATERLOGGED)) Fluids.WATER.getSource(false) else super.getFluidState(state)
    }

    override fun getRenderShape(state: BlockState): RenderShape = RenderShape.INVISIBLE

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (entity.canUsePortal(false)) entity.setAsInsidePortal(this, pos)
    }

    override fun getPortalDestination(
        currentLevel: ServerLevel,
        entity: Entity,
        portalEntryPos: BlockPos
    ): DimensionTransition? {
        if (!PazConfig.EXPERIMENTAL_FEATURES_ENABLED) return null
        val source = currentLevel.getBlockEntity(portalEntryPos.below(2)) as? TimeMachineBlockEntity ?: return null
        if (source.blockState.getValue(TimeMachineBlock.STATE) != TimeMachineState.ACTIVE) return null
        val newDimension = if (PazWorldGen.isTimeDimension(currentLevel.dimension())) Level.OVERWORLD else PazWorldGen.TIME_SPACE
        val newLevel = currentLevel.server.getLevel(newDimension) ?: return null
        if (!currentLevel.server.isLevelEnabled(newLevel) || !entity.canChangeDimensions(currentLevel, newLevel)) return null
        if (!currentLevel.getTimeMachineManager().createDestination(source, newLevel)) return null
        return DimensionTransition(
            newLevel, entity.position(), entity.deltaMovement, entity.yRot, entity.xRot,
            DimensionTransition.PLACE_PORTAL_TICKET
        )
    }

    override fun getPortalTransitionTime(level: ServerLevel, entity: Entity): Int {
        return if (entity is Player) max(0, level.gameRules.getInt( if (entity.hasInfiniteMaterials()) GameRules.RULE_PLAYERS_NETHER_PORTAL_CREATIVE_DELAY else GameRules.RULE_PLAYERS_NETHER_PORTAL_DEFAULT_DELAY))
        else 0
    }

    override fun getLocalTransition(): Portal.Transition = Portal.Transition.NONE

    override fun updateShape(
        state: BlockState,
        directionToNeighbour: Direction,
        neighbourState: BlockState,
        level: LevelAccessor,
        pos: BlockPos,
        neighbourPos: BlockPos
    ): BlockState {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level))
        }
        val machine = level.getBlockState(pos.below(2))
        if (!machine.`is`(PazBlocks.TIME_MACHINE) || machine.getValue(TimeMachineBlock.STATE) != TimeMachineState.ACTIVE) {
            return Blocks.AIR.defaultBlockState()
        }
        return super.updateShape(state, directionToNeighbour, neighbourState, level, pos, neighbourPos)
    }

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
        return super.canSurvive(state, level, pos)
    }

}
