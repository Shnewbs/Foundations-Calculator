package com.foundations.calculator.content;

import com.foundations.calculator.core.CalculatorConfig;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

public class HarvestLeaves extends TintedParticleLeavesBlock {
    public static final IntegerProperty AGE=BlockStateProperties.AGE_4;
    private final String fruit;
    public HarvestLeaves(String fruit,Properties p){super(0.01f,p);this.fruit=fruit;registerDefaultState(defaultBlockState().setValue(AGE,0));}
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){super.createBlockStateDefinition(b);b.add(AGE);}
    protected boolean isRandomlyTicking(BlockState s){return true;}
    protected void randomTick(BlockState s,ServerLevel level,BlockPos p,RandomSource random){
        // The original leaves never decay, and only grow where at least one side is open to the air.
        if(s.getValue(AGE)<Math.max(3,CalculatorConfig.integer("plants.leafMatureAge",2))&&exposed(level,p)&&random.nextInt(growthChance())==0)level.setBlock(p,s.cycle(AGE),2);
    }
    private int growthChance(){return switch(fruit){case "pear"->CalculatorConfig.integer("plants.pearLeafGrowthChance",20);case "diamond"->CalculatorConfig.integer("plants.diamondLeafGrowthChance",50);default->CalculatorConfig.integer("plants.leafGrowthChance",8);};}
    private static boolean exposed(ServerLevel level,BlockPos p){
        for(Direction side:Direction.values()){BlockPos next=p.relative(side);if(level.hasChunkAt(next)&&level.isEmptyBlock(next))return true;}
        return false;
    }
}
