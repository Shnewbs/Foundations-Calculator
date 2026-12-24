package com.foundations.calculator.content;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A machine whose faces show which sides are set to output, and whose front may animate while it runs. */
public final class SidedMachineBlock extends MachineBlock {
    private static final Direction[] SIDES=Direction.values();
    private static final BooleanProperty[] OUTPUTS=java.util.Arrays.stream(SIDES).map(d->BooleanProperty.create("output_"+d.getSerializedName())).toArray(BooleanProperty[]::new);
    public SidedMachineBlock(Properties p){super(p);var state=defaultBlockState();for(var output:OUTPUTS)state=state.setValue(output,false);registerDefaultState(state);}
    public static BooleanProperty output(Direction side){return OUTPUTS[side.get3DDataValue()];}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(OUTPUTS);}
    @Override protected BlockState rotate(BlockState s,Rotation r){var turned=super.rotate(s,r);for(var side:SIDES)turned=turned.setValue(output(r.rotate(side)),s.getValue(output(side)));return turned;}
    /** The state this machine should show; the same instance when nothing changed. */
    static BlockState shown(BlockState state,net.minecraft.nbt.CompoundTag program,boolean running){
        for(var side:SIDES)state=state.setValue(output(side),program.getIntOr("Side"+side.get3DDataValue(),0)==2);
        return state.setValue(ACTIVE,running);
    }
}
