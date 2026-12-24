package com.foundations.calculator.content;

import com.foundations.calculator.core.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/** Original workflow: choose an output, then build it from this chamber's slots and every connected Storage Chamber.
 * Without a selection the chamber keeps matching whatever is placed in its own slots. */
public final class FabricationProgram {
    public static final String KIND="fabrication_chamber",SELECTED="FabricationRecipe",QUEUE="FabricationQueue",REPEAT="FabricationRepeat";
    public static final int PREVIOUS=30,NEXT=31,AUTOMATIC=32,MAKE=33,TOGGLE_REPEAT=34,MAX_QUEUE=64;
    private static final int NETWORK=256,RECHECK=10;
    private static final Direction[] DIRECTIONS=Direction.values();
    private record Source(net.neoforged.neoforge.items.ItemStackHandler own,BulkStorage bulk,int slot) {
        ItemStack stack(){return own!=null?own.getStackInSlot(slot):bulk.getStackInSlot(slot).copyWithCount(bulk.count(slot));}
        void take(int amount){
            while(amount>0){int taken=(own!=null?own.extractItem(slot,amount,false):bulk.extractItem(slot,amount,false)).getCount();if(taken<=0)return;amount-=taken;}
        }
    }
    private record Plan(List<Source> sources,int[] used) {}
    private FabricationProgram() {}
    public static String selection(MachineBlockEntity m){return m.program.getStringOr(SELECTED,"");}
    public static int queued(MachineBlockEntity m){return m.program.getIntOr(QUEUE,0);}
    public static boolean repeating(MachineBlockEntity m){return m.program.getBooleanOr(REPEAT,false);}
    public static List<RecipeHolder<ProcessRecipe>> choices(MachineBlockEntity m){return RecipeIndex.forMachine(m.getLevel(),KIND,m.owner());}
    public static Optional<RecipeHolder<ProcessRecipe>> selected(MachineBlockEntity m){
        String id=selection(m);return id.isEmpty()?Optional.empty():choices(m).stream().filter(r->r.id().identifier().toString().equals(id)).findFirst();
    }
    public static boolean action(MachineBlockEntity m,int action){
        switch(action){
            case PREVIOUS,NEXT->{
                var choices=choices(m);String id=selection(m);int current=0;
                for(int i=0;i<choices.size();i++)if(choices.get(i).id().identifier().toString().equals(id))current=i+1;
                int next=Math.floorMod(current+(action==NEXT?1:-1),choices.size()+1);
                select(m,next==0?"":choices.get(next-1).id().identifier().toString());
            }
            case AUTOMATIC->select(m,"");
            case MAKE->{if(selected(m).isEmpty())return false;m.program.putInt(QUEUE,Math.min(MAX_QUEUE,queued(m)+1));}
            case TOGGLE_REPEAT->{
                if(selected(m).isEmpty())return false;boolean repeat=!repeating(m);
                m.program.putBoolean(REPEAT,repeat);if(!repeat)m.program.putInt(QUEUE,0);
            }
            default->{return false;}
        }
        m.circuitsCheckedAt=Long.MIN_VALUE;return true;
    }
    private static void select(MachineBlockEntity m,String id){
        m.progress=0;m.program.putInt(QUEUE,0);m.program.putBoolean(REPEAT,false);
        if(id.isEmpty())m.program.remove(SELECTED);else m.program.putString(SELECTED,id);
    }
    /** Loaded Storage Chambers reachable through touching Storage Chambers, nearest first. */
    public static List<MachineBlockEntity> chambers(MachineBlockEntity m){
        Level level=m.getLevel();var found=new ArrayList<MachineBlockEntity>();
        if(!CalculatorConfig.machineEnabled("storage_chamber"))return found;
        var visited=new HashSet<BlockPos>();var queue=new ArrayDeque<BlockPos>();queue.add(m.getBlockPos());visited.add(m.getBlockPos());
        while(!queue.isEmpty()&&found.size()<NETWORK){
            BlockPos at=queue.removeFirst();
            for(Direction side:DIRECTIONS){
                BlockPos next=at.relative(side);if(!visited.add(next)||!level.hasChunkAt(next))continue;
                if(level.getBlockEntity(next) instanceof MachineBlockEntity chamber&&chamber.kind().equals("storage_chamber")&&found.size()<NETWORK){found.add(chamber);queue.add(next);}
            }
        }
        return found;
    }
    private static Plan plan(MachineBlockEntity m,ProcessRecipe recipe){
        var sources=new ArrayList<Source>();var stacks=new ArrayList<ItemStack>();
        for(int slot=0;slot<m.inputCount();slot++)offer(new Source(m.inventory,null,slot),recipe,sources,stacks);
        for(var chamber:chambers(m))if(chamber.itemOutput(null))
            for(int slot=0;slot<chamber.bulk.getSlots();slot++)if(chamber.bulk.count(slot)>0)offer(new Source(null,chamber.bulk,slot),recipe,sources,stacks);
        int[] used=recipe.allocation(new ProcessInput(stacks));
        return used==null?null:new Plan(sources,used);
    }
    private static void offer(Source source,ProcessRecipe recipe,List<Source> sources,List<ItemStack> stacks){
        ItemStack stack=source.stack();
        if(stack.isEmpty()||!RecipePolicies.itemEnabled(stack)||recipe.inputs().stream().noneMatch(i->i.test(stack)))return;
        sources.add(source);stacks.add(stack);
    }
    /** Shared by processing and the status line; the network is walked at most twice a second. */
    public static boolean ready(MachineBlockEntity m,ProcessRecipe recipe){
        long now=m.getLevel().getGameTime();
        if(m.circuitsCheckedAt==Long.MIN_VALUE||now-m.circuitsCheckedAt>=RECHECK||now<m.circuitsCheckedAt){m.circuitsCheckedAt=now;m.circuitsReady=plan(m,recipe)!=null;}
        return m.circuitsReady;
    }
    /** Returns false only when nothing is selected, leaving ordinary slot matching in charge. */
    public static boolean tick(MachineBlockEntity m){
        if(selection(m).isEmpty())return false;
        var choice=selected(m);
        if(choice.isEmpty()||!repeating(m)&&queued(m)<=0||!ready(m,choice.get().value())){if(m.progress!=0){m.progress=0;m.setChanged();}return true;}
        var recipe=choice.get().value();long cost=MachineDiagnostics.cost(choice.get(),m);
        m.totalTicks=m.upgradeProcessTicks(CalculatorConfig.ticks(KIND,recipe.ticks()));
        if(m.energy.stored()<cost){if(!CalculatorConfig.machineFlag(KIND,"retainProgressWithoutPower"))m.progress=0;return true;}
        if(++m.progress>=m.totalTicks){
            m.progress=0;m.circuitsCheckedAt=Long.MIN_VALUE;
            // Other chambers may have taken circuits since the last look, so allocate again before committing.
            var plan=plan(m,recipe);
            if(plan!=null){
                m.energy.extract(cost,false);
                for(int i=0;i<plan.used.length;i++)if(plan.used[i]>0){
                    ItemStack remainder=PlatformItems.remainder(plan.sources.get(i).stack());
                    if(!remainder.isEmpty())for(int n=0;n<plan.used[i];n++)m.pending.add(remainder.copy());
                    plan.sources.get(i).take(plan.used[i]);
                }
                for(var output:recipe.outputs()){ItemStack stack=output.roll(m.getLevel().getRandom());if(!stack.isEmpty())m.pending.add(stack);}
                if(!repeating(m))m.program.putInt(QUEUE,queued(m)-1);
            }
        }
        m.setChanged();return true;
    }
}
