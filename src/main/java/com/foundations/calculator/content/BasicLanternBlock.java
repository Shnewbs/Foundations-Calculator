package com.foundations.calculator.content;

import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.*;

/** The original's lantern: stands, hangs from a ceiling, or hangs on a wall, and always smokes a little. */
public final class BasicLanternBlock extends LanternBlock {
    private static final EnumProperty<Direction> FACING=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    public BasicLanternBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH).setValue(GasLanternBlock.WALL,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(FACING,GasLanternBlock.WALL);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        var face=c.getClickedFace();
        if(face.getAxis().isHorizontal()&&GasLanternBlock.supported(c.getLevel(),c.getClickedPos(),face))
            return defaultBlockState().setValue(FACING,face).setValue(GasLanternBlock.WALL,true).setValue(WATERLOGGED,c.getLevel().getFluidState(c.getClickedPos()).is(Fluids.WATER));
        return super.getStateForPlacement(c);
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return s.getValue(GasLanternBlock.WALL)?GasLanternBlock.supported(l,p,s.getValue(FACING)):super.canSurvive(s,l,p);}
    @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos p,Direction d,BlockPos np,BlockState n,RandomSource random){
        return s.getValue(GasLanternBlock.WALL)&&d==s.getValue(FACING).getOpposite()&&!s.canSurvive(l,p)?Blocks.AIR.defaultBlockState():super.updateShape(s,l,ticks,p,d,np,n,random);
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return s.getValue(GasLanternBlock.WALL)?GasLanternBlock.wallShape(s.getValue(FACING)):s.getValue(HANGING)?box(5,4,5,11,16,11):box(5,0,5,11,12,11);}
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource random){if(!s.getValue(WATERLOGGED))MachineBlock.smoke(l,p,random,.5);}
}
