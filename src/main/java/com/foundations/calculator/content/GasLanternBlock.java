package com.foundations.calculator.content;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;

/** Stands on the floor, or hangs on the wall behind its facing; it drops back to the floor pose with the wall gone. */
public final class GasLanternBlock extends MachineBlock {
    public static final BooleanProperty WALL=BooleanProperty.create("wall");
    public GasLanternBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(WALL,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(WALL);}
    static boolean supported(BlockGetter level,BlockPos pos,Direction facing){var wall=pos.relative(facing.getOpposite());return level.getBlockState(wall).isFaceSturdy(level,wall,facing);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        var state=super.getStateForPlacement(c);var face=c.getClickedFace();
        return state!=null&&face.getAxis().isHorizontal()&&supported(c.getLevel(),c.getClickedPos(),face)?state.setValue(FACING,face).setValue(WALL,true):state;
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos p,Direction d,BlockPos np,BlockState n,net.minecraft.util.RandomSource random){
        return s.getValue(WALL)&&d==s.getValue(FACING).getOpposite()&&!n.isFaceSturdy(l,np,s.getValue(FACING))?s.setValue(WALL,false):super.updateShape(s,l,ticks,p,d,np,n,random);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        return s.getValue(WALL)?wallShape(s.getValue(FACING)):super.getShape(s,l,p,c);
    }
    static VoxelShape wallShape(Direction facing){return switch(facing){
        case SOUTH->box(5,0,0,11,12,6);case EAST->box(0,0,5,6,12,11);case WEST->box(10,0,5,16,12,11);default->box(5,0,10,11,12,16);};
    }
}
