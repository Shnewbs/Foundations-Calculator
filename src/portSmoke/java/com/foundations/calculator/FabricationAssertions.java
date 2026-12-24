package com.foundations.calculator;

import com.foundations.calculator.content.*;
import com.foundations.calculator.core.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Output selection, connected Storage Chambers and exact consumption, for every fabrication recipe. */
public final class FabricationAssertions {
    private static ServerLevel level;private static net.minecraft.server.level.ServerPlayer player;
    public static void run(ServerLevel world,BlockPos pos,BiConsumer<Boolean,String> check){
        level=world;player=FakePlayerFactory.get(level,new GameProfile(UUID.fromString("0b9b8d0e-52f3-4a5e-9f6f-0f1b7f3c2a11"),"Fabricator"));player.setPos(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        check.accept(RecipeReachability.shadowed(level).stream().allMatch(s->s.startsWith("fabrication_chamber ")),"Every machine recipe is reachable from its own ingredients: "+RecipeReachability.shadowed(level));
        var recipes=RecipeIndex.allForMachine(level,FabricationProgram.KIND);check.accept(recipes.size()==12,"All twelve original fabrication recipes load");
        for(var holder:recipes){
            var recipe=holder.value();String name=Content.path(recipe.outputs().getFirst().stack());
            var machine=place(pos,FabricationProgram.KIND);var near=place(pos.east(),"storage_chamber");var far=place(pos.east(2),"storage_chamber");
            // Split across two chambers so the far one is only reachable through the near one.
            for(int i=0;i<recipe.inputs().size();i++){var need=recipe.inputs().get(i);var stack=circuit(need);var into=i%2==0?far:near;store(into,stack,check);}
            machine.energy.receive(50000,false);int guard=0;
            while(!FabricationProgram.selection(machine).equals(id(holder))&&guard++<20)check.accept(machine.action(player,FabricationProgram.NEXT),"Selection advances");
            check.accept(FabricationProgram.selection(machine).equals(id(holder)),name+" can be selected");
            work(machine,250);check.accept(output(machine,name)==0&&machine.progress==0,name+" waits for a request");
            check.accept(MachineDiagnostics.machine(machine).status()==MachineStatus.READY,name+" reports ready");
            check.accept(machine.action(player,FabricationProgram.MAKE),name+" accepts a request");long before=machine.energy.stored();
            work(machine,450);
            check.accept(output(machine,name)==recipe.outputs().getFirst().stack().getCount(),name+" is built exactly once");
            check.accept(stored(near)+stored(far)==0,name+" consumes exactly its circuits");
            check.accept(before-machine.energy.stored()==1000&&FabricationProgram.queued(machine)==0,name+" costs one cycle");
            clear(pos,3);
        }
        var machine=place(pos,FabricationProgram.KIND);var chamber=place(pos.east(2),"storage_chamber");machine.energy.receive(50000,false);
        var screen=recipes.stream().filter(r->Content.path(r.value().outputs().getFirst().stack()).equals("calculator_screen")).findFirst().orElseThrow();
        var one=circuit(screen.value().inputs().getFirst());store(chamber,one.copyWithCount(5),check);
        while(!FabricationProgram.selection(machine).equals(id(screen)))machine.action(player,FabricationProgram.PREVIOUS);
        machine.action(player,FabricationProgram.MAKE);work(machine,450);
        check.accept(output(machine,"calculator_screen")==0&&stored(chamber)==5,"A detached Storage Chamber is never used");
        check.accept(MachineDiagnostics.machine(machine).status()==MachineStatus.NEED_CIRCUITS,"Missing circuits are reported");
        var bridge=place(pos.east(),"storage_chamber");machine.action(player,FabricationProgram.TOGGLE_REPEAT);machine.inventory.setStackInSlot(0,one.copyWithCount(1));
        work(machine,1300);
        check.accept(output(machine,"calculator_screen")==6&&stored(chamber)==0&&machine.inventory.getStackInSlot(0).isEmpty(),"Repeat drains its own slots and the network, then stops");
        check.accept(FabricationProgram.repeating(machine)&&!bridge.isRemoved(),"Repeat keeps waiting for more circuits");
        machine.action(player,FabricationProgram.AUTOMATIC);store(chamber,one.copyWithCount(2),check);work(machine,450);
        check.accept(output(machine,"calculator_screen")==6&&stored(chamber)==2,"Automatic mode leaves Storage Chambers alone");
        machine.inventory.setStackInSlot(0,one.copyWithCount(1));work(machine,250);
        check.accept(output(machine,"calculator_screen")==7,"Automatic mode still builds from its own slots");
        check.accept(!machine.action(player,FabricationProgram.MAKE),"Automatic mode rejects a specific request");
        clear(pos,3);System.out.println("FOUNDATIONS_FABRICATION_PASSED");
    }
    private static String id(net.minecraft.world.item.crafting.RecipeHolder<?> r){return r.id().identifier().toString();}
    private static ItemStack circuit(CountedIngredient need){
        var stack=new ItemStack(need.ingredient().items().findFirst().orElseThrow(),need.count());var tag=CircuitData.tag(stack);
        tag.putInt("Stable",need.circuitState()==2?1:0);tag.putBoolean("Analysed",true);UtilityItems.put(stack,tag);return stack;
    }
    private static void store(MachineBlockEntity chamber,ItemStack stack,BiConsumer<Boolean,String> check){
        int slot=Integer.parseInt(Content.path(stack).substring("circuit_board_".length()));check.accept(chamber.bulk.insertItem(slot,stack,false).isEmpty(),"Storage Chamber accepts analysed circuits");
    }
    private static int stored(MachineBlockEntity m){int n=0;for(int i=0;i<m.bulk.getSlots();i++)n+=m.bulk.count(i);return n;}
    private static int output(MachineBlockEntity m,String path){int n=0;for(int i=14;i<20;i++)if(Content.path(m.inventory.getStackInSlot(i)).equals(path))n+=m.inventory.getStackInSlot(i).getCount();return n;}
    /** Game time stands still inside one server callback, so availability caching must not depend on it alone. */
    private static void work(MachineBlockEntity m,int ticks){for(int i=0;i<ticks;i++)MachineBlockEntity.tick(level,m.getBlockPos(),m.getBlockState(),m);}
    private static MachineBlockEntity place(BlockPos pos,String kind){level.setBlockAndUpdate(pos,Content.block(kind).defaultBlockState());return (MachineBlockEntity)level.getBlockEntity(pos);}
    private static void clear(BlockPos pos,int count){for(int i=0;i<count;i++){if(level.getBlockEntity(pos.east(i)) instanceof MachineBlockEntity m)m.suppressDrops=true;level.setBlockAndUpdate(pos.east(i),Blocks.AIR.defaultBlockState());}}
    private FabricationAssertions(){}
}
