package com.foundations.calculator.content;

import com.foundations.calculator.core.CalculatorConfig;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import javax.annotation.Nullable;

public class MachineBlock extends BaseEntityBlock {
    public static final java.util.Set<String> MODELED=java.util.Set.of("reinforced_chest","extraction_chamber","precision_chamber","reassembly_chamber","restoration_chamber","processing_chamber","conductor_mast","transmitter","scarecrow","docking_station","crank_handle","weather_station","magnetic_flux");
    public static final MapCodec<MachineBlock> CODEC = simpleCodec(MachineBlock::new);
    public static final BooleanProperty ACTIVE=BlockStateProperties.POWERED;
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public MachineBlock(Properties p) { super(p);registerDefaultState(stateDefinition.any().setValue(FACING,net.minecraft.core.Direction.NORTH).setValue(ACTIVE,false)); }
    protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,ACTIVE);}
    public BlockState getStateForPlacement(BlockPlaceContext c){for(int i=1;i<height();i++)if(!c.getLevel().getBlockState(c.getClickedPos().above(i)).canBeReplaced()||c.getClickedPos().getY()+i>=c.getLevel().getMaxBuildHeight())return null;return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
    protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
    protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
    protected boolean isSignalSource(BlockState state){return true;}
    protected int getSignal(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.core.Direction side){return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath().equals("rain_sensor")&&state.getValue(ACTIVE)?15:0;}
    protected int getDirectSignal(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.core.Direction side){return getSignal(state,level,pos,side);}
    /** Outline and collision follow the visible model of machines that do not fill their block. */
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){
        return switch(kind()){
            case "rain_sensor","weather_controller","magnetic_flux"->box(0,0,0,16,6,16);
            case "calculator_plug"->box(0,0,0,16,9,16);
            case "calculator_locator"->box(0,0,0,16,12,16);
            case "stone_assimilator","algorithm_assimilator"->box(0,0,0,16,14,16);
            case "crank_handle"->box(3,0,3,13,10,13);
            case "gas_lantern_off"->box(5,0,5,11,12,11);
            case "transmitter"->box(4.8,0,4.8,11.2,16,11.2);
            case "calculator_screen_block"->switch(s.getValue(FACING)){
                case SOUTH->box(1,3,0,15,13,2);case EAST->box(0,3,1,2,13,15);case WEST->box(14,3,1,16,13,15);default->box(1,3,14,15,13,16);};
            default->super.getShape(s,l,p,c);
        };
    }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){return kind().equals("calculator_screen_block")?net.minecraft.world.phys.shapes.Shapes.empty():super.getCollisionShape(s,l,p,c);}
    @Override protected BlockState updateShape(BlockState s,net.minecraft.core.Direction d,BlockState n,LevelAccessor l,BlockPos p,BlockPos np){
        return kind().equals("calculator_screen_block")&&d==s.getValue(FACING).getOpposite()&&n.isAir()?Blocks.AIR.defaultBlockState():super.updateShape(s,d,n,l,p,np);
    }
    static void smoke(Level l,BlockPos p,net.minecraft.util.RandomSource random,double height){
        double x=p.getX()+random.nextFloat(),y=p.getY()+height,z=p.getZ()+random.nextFloat();
        for(int i=0;i<2;i++)l.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,x,y,z,0,0,0);
    }
    /** Smoke and sparks from working machines, as in the original. */
    @Override public void animateTick(BlockState s,Level l,BlockPos p,net.minecraft.util.RandomSource random){
        if(!com.foundations.calculator.core.ClientConfig.flag(com.foundations.calculator.core.ClientConfig.ANIMATIONS))return;
        switch(kind()){
            case "calculator_locator","gas_lantern_off"->{if(s.getValue(ACTIVE))smoke(l,p,random,.5);}
            case "transmitter"->{smoke(l,p,random,.5);smoke(l,p,random,1.5);}
            case "atomic_multiplier"->{if(l.getBlockEntity(p) instanceof MachineBlockEntity m&&m.progress>0)smoke(l,p,random,.5);}
            case "fabrication_chamber"->{if(l.getBlockEntity(p) instanceof MachineBlockEntity m&&m.progress>0)for(int x=-1;x<=1;x+=2)for(int z=-1;z<=1;z+=2){
                l.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,p.getX()+.5+.1*x,p.getY()+.5,p.getZ()+.5+.1*z,0,0,0);
                l.addParticle(net.minecraft.core.particles.DustParticleOptions.REDSTONE,p.getX()+.5+.1*x,p.getY()+.5,p.getZ()+.5+.1*z,0,0,0);
            }}
            default->{}
        }
    }
    /** Program values that travel with the dropped machine. */
    private java.util.List<String> keptValues(){return kind().endsWith("_greenhouse")?java.util.List.of("Carbon"):kind().equals("stone_assimilator")?java.util.List.of("health","hunger"):java.util.List.of();}
    /** Dropped machines keep their stored energy, greenhouse carbon and assimilator points, as in the original; creative cubes refill themselves. */
    @Override protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState s,net.minecraft.world.level.storage.loot.LootParams.Builder params){
        var drops=super.getDrops(s,params);
        if(params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity m&&!kind().equals("creative_power_cube"))for(var drop:drops)if(drop.is(asItem())){
            if(m.energy.stored()>0)drop.set(Content.ENERGY_LONG.get(),m.energy.stored());
            var tag=com.foundations.calculator.core.CircuitData.tag(drop);boolean kept=false;
            for(String key:keptValues()){int value=m.program.getInt(key);if(value>0){tag.putInt(key,value);kept=true;}}
            if(kept)UtilityItems.put(drop,tag);
        }
        return drops;
    }
    public String kind(){return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath();}
    public int height(){return kind().equals("conductor_mast")?4:kind().equals("scarecrow")?3:1;}
    public void setPlacedBy(Level l,BlockPos p,BlockState s,net.minecraft.world.entity.LivingEntity placer,net.minecraft.world.item.ItemStack stack){super.setPlacedBy(l,p,s,placer,stack);if(!l.isClientSide&&stack.has(Content.ENERGY_LONG.get())&&l.getBlockEntity(p) instanceof MachineBlockEntity charged){charged.energy.load(Math.min(stack.get(Content.ENERGY_LONG.get()),charged.energy.capacity()));charged.setChanged();}if(!l.isClientSide&&!keptValues().isEmpty()&&l.getBlockEntity(p) instanceof MachineBlockEntity kept){var tag=com.foundations.calculator.core.CircuitData.tag(stack);for(String key:keptValues())if(tag.contains(key))kept.program.putInt(key,Math.clamp(tag.getInt(key),0,key.equals("Carbon")?100000:Integer.MAX_VALUE));kept.setChanged();}if(!l.isClientSide&&placer instanceof Player player&&l.getBlockEntity(p) instanceof MachineBlockEntity machine){machine.program.putUUID("Owner",player.getUUID());machine.setChanged();}if(!l.isClientSide)for(int i=1;i<height();i++)l.setBlockAndUpdate(p.above(i),Content.EXTENSION.get().defaultBlockState().setValue(MachineExtensionBlock.HEIGHT,i));}
    protected RenderShape getRenderShape(BlockState s){return MODELED.contains(kind())?RenderShape.ENTITYBLOCK_ANIMATED:RenderShape.MODEL;}
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new MachineBlockEntity(p,s);}
    @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState s,BlockEntityType<T> type){
        if(level.isClientSide&&!kind().equals("reinforced_chest"))return null;
        return level.isClientSide?createTickerHelper(type,Content.MACHINE_ENTITY.get(),MachineBlockEntity::clientTick):createTickerHelper(type,Content.MACHINE_ENTITY.get(),MachineBlockEntity::tick);
    }
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,net.minecraft.world.InteractionHand hand,BlockHitResult hit){
        if(stack.is(Content.item("wrench"))){var result=WrenchActions.use(new net.minecraft.world.item.context.UseOnContext(player,hand,hit));return result==InteractionResult.FAIL?net.minecraft.world.ItemInteractionResult.FAIL:net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);}
        if(kind().equals("calculator_plug")&&level.getBlockEntity(pos) instanceof MachineBlockEntity plug&&CalculatorConfig.machineEnabled(plug.kind())
            &&plug.inventory.getStackInSlot(0).isEmpty()&&plug.inventory.isItemValid(0,stack)&&level.mayInteract(player,pos)&&player.mayUseItemAt(pos,hit.getDirection(),stack)){
            if(!level.isClientSide()){plug.inventory.setStackInSlot(0,stack.copyWithCount(1));if(!player.isCreative())stack.shrink(1);plug.setChanged();}
            return net.minecraft.world.ItemInteractionResult.SUCCESS;
        }
        return super.useItemOn(stack,state,level,pos,player,hand,hit);
    }
    protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.getBlockEntity(pos) instanceof MachineBlockEntity machine){
            if(!CalculatorConfig.machineEnabled(machine.kind()))return InteractionResult.FAIL;
            if(machine.kind().equals("calculator_screen_block"))return InteractionResult.PASS; // a display only: it has no slots or settings
            if(!level.isClientSide){
                if(!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,hit.getDirection(),player.getMainHandItem()))return InteractionResult.FAIL;
                if(!machine.program.hasUUID("Owner")){machine.program.putUUID("Owner",player.getUUID());machine.setChanged();}
                if(machine.kind().equals("crank_handle")){
                    if(level.getBlockEntity(pos.below()) instanceof MachineBlockEntity generator&&generator.kind().equals("hand_cranked_generator")&&(machine.lastCrankTick==Long.MIN_VALUE||level.getGameTime()-machine.lastCrankTick>=CalculatorConfig.integer("generation.crankHandleCooldown",18))){generator.energy.receiveEnergy(CalculatorConfig.CRANK_ENERGY.get(),false);machine.lastCrankTick=level.getGameTime();}
                }else if(machine.kind().equals("hand_cranked_generator") && !player.isShiftKeyDown()){
                    if(machine.lastCrankTick!=level.getGameTime()){
                        machine.energy.receiveEnergy(CalculatorConfig.CRANK_ENERGY.get(),false);machine.lastCrankTick=level.getGameTime();
                    }
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(String.format("%,d",machine.energy.stored())+" FE — sneak-use to open"),true);
                }else if(java.util.Set.of("transmitter","scarecrow","weather_station","rain_sensor").contains(machine.kind())){
                    String message=switch(machine.kind()){case "transmitter"->"Speeds up conductor masts within 20 blocks.";case "scarecrow"->"Grows nearby plants every "+CalculatorConfig.SCARECROW_INTERVAL.get()+" ticks.";case "rain_sensor"->level.isRaining()?"Rain detected · redstone 15":"Dry · redstone 0";default->machine.program.contains("Mast")?"Linked to mast at "+net.minecraft.core.BlockPos.of(machine.program.getLong("Mast")).toShortString():"No conductor mast within 10 blocks.";};
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(message),true);
                }else ((ServerPlayer)player).openMenu(machine,b->{b.writeBoolean(true);b.writeBlockPos(pos);});
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }return InteractionResult.PASS;
    }
    protected void onRemove(BlockState old,Level level,BlockPos pos,BlockState state,boolean moving){
        if(!old.is(state.getBlock())){if(level.getBlockEntity(pos) instanceof MachineBlockEntity m)m.dropContents();for(int i=1;i<height();i++){var extension=level.getBlockState(pos.above(i));if(extension.is(Content.EXTENSION.get())&&extension.getValue(MachineExtensionBlock.HEIGHT)==i)level.removeBlock(pos.above(i),false);}}
        super.onRemove(old,level,pos,state,moving);
    }
}
