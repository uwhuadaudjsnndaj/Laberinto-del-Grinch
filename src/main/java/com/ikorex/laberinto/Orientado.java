package com.ikorex.laberinto;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Decoracion que mira hacia quien la coloca. La caja se define mirando al norte. */
final class Orientado extends HorizontalDirectionalBlock {
    private final double[] c;

    Orientado(Properties p, double... caja) {
        super(p);
        c = caja;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new Orientado(p, c));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState e, BlockGetter nivel, BlockPos pos, CollisionContext ctx) {
        return switch (e.getValue(FACING)) {
            case SOUTH -> Block.box(16 - c[3], c[1], 16 - c[5], 16 - c[0], c[4], 16 - c[2]);
            case EAST -> Block.box(16 - c[5], c[1], c[0], 16 - c[2], c[4], c[3]);
            case WEST -> Block.box(c[2], c[1], 16 - c[3], c[5], c[4], 16 - c[0]);
            default -> Block.box(c[0], c[1], c[2], c[3], c[4], c[5]);
        };
    }
}
