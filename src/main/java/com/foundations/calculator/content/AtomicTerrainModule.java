package com.foundations.calculator.content;

import com.foundations.calculator.core.*;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Two-step material binding; replacements respect break/place protection and never copy block entities. */
public final class AtomicTerrainModule {
    public static InteractionResult use(ItemStack module,ItemStack battery,UseOnContext c){
        var player=c.getPlayer();var level=c.getLevel();var pos=c.getClickedPos();var state=level.getBlockState(pos);
        if(player==null||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,c.getClickedFace(),battery))return InteractionResult.FAIL;
        if(level.getBlockEntity(pos)!=null||state.getDestroySpeed(level,pos)<0||state.is(TagKey.create(Registries.BLOCK,Content.id("atomic_terrain_blacklist"))))return InteractionResult.FAIL;
        if(level.isClientSide())return InteractionResult.SUCCESS;
        var tag=CircuitData.tag(module);
        if(player.isShiftKeyDown()){
            if(!tag.contains("TerrainSource")||tag.contains("TerrainTarget")){tag.putString("TerrainSource",BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());tag.remove("TerrainTarget");player.sendOverlayMessage(Component.literal("Source selected. Sneak-use the replacement material next."));}
            else {tag.put("TerrainTarget",NbtUtils.writeBlockState(state));player.sendOverlayMessage(Component.literal("Replacement selected. Use on the source material to replace it."));}
            UtilityItems.put(module,tag);return InteractionResult.CONSUME;
        }
        if(!tag.contains("TerrainTarget")||!tag.getStringOr("TerrainSource","").equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()))return InteractionResult.PASS;
        var replacement=placed(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK),tag.getCompoundOrEmpty("TerrainTarget")));
        if(replacement.isAir()||replacement.hasBlockEntity()||replacement.getDestroySpeed(level,pos)<0||replacement.is(state.getBlock())||!replacement.canSurvive(level,pos)||replacement.is(TagKey.create(Registries.BLOCK,Content.id("atomic_terrain_blacklist"))))return InteractionResult.FAIL;
        int slot=-1;boolean consume=!player.isCreative()&&CalculatorConfig.flag("module.atomic_terrain_module.requireReplacementItem",true);
        if(consume){for(int i=0;i<player.getInventory().getNonEquipmentItems().size();i++)if(player.getInventory().getItem(i).is(replacement.getBlock().asItem())){slot=i;break;}if(slot<0){player.sendOverlayMessage(Component.literal("A replacement block is required in your inventory."));return InteractionResult.FAIL;}}
        int cost=CalculatorConfig.integer("module.atomic_terrain_module.cost",1);
        if(!(battery.getItem() instanceof CalculatorItem power)||!player.isCreative()&&power.energy(battery)<cost)return InteractionResult.FAIL;
        final int replacementSlot=slot;
        if(!PlayerWorldActions.replace(c,pos,state,replacement,()->
            (player.isCreative()||power.energyLong(battery)>=cost)
            &&(!consume||player.getInventory().getItem(replacementSlot).is(replacement.getBlock().asItem()))))return InteractionResult.FAIL;
        if(consume)player.getInventory().removeItem(slot,1);
        if(!player.isCreative())power.storage(battery).extractEnergy(cost,false);
        if(CalculatorConfig.flag("module.atomic_terrain_module.dropOriginal",true)&&!player.isCreative())for(ItemStack drop:Block.getDrops(state,(ServerLevel)level,pos,null,player,player.getMainHandItem()))player.getInventory().placeItemBackInInventory(drop,net.minecraft.util.Prediction.SERVER_ONLY);
        level.updateNeighborsAt(pos,replacement.getBlock());level.sendBlockUpdated(pos,state,replacement,3);return InteractionResult.CONSUME;
    }
    /** What one item places: the chosen orientation, but never extra layers, slabs, candles, growth or water that one item does not pay for. */
    public static BlockState placed(BlockState chosen){
        BlockState state=chosen.getBlock().defaultBlockState();
        for(Property<?> p:chosen.getProperties()){
            Class<?> type=p.getValueClass();
            if(type==Direction.class||type==Direction.Axis.class||type==Half.class||type==SlabType.class&&chosen.getValue(BlockStateProperties.SLAB_TYPE)!=SlabType.DOUBLE)state=copy(state,chosen,p);
        }
        return state;
    }
    private static <T extends Comparable<T>> BlockState copy(BlockState into,BlockState from,Property<T> property){return into.setValue(property,from.getValue(property));}
    private AtomicTerrainModule(){}
}
