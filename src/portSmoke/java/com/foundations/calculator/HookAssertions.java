package com.foundations.calculator;

import com.foundations.calculator.content.*;
import com.foundations.calculator.core.*;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Hooks are driven through vanilla entry points: a renamed or re-typed vanilla method otherwise compiles and never runs. */
public final class HookAssertions {
    private static final String ROOT="com.foundations.calculator.";
    public static void run(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> assertions){
        // Collect first, so one run names every broken hook.
        var failed=new ArrayList<String>();BiConsumer<Boolean,String> check=(passed,message)->{if(passed)assertions.accept(true,message);else failed.add(message);};
        var dead=new TreeSet<String>();var seen=new HashSet<Class<?>>();
        BuiltInRegistries.BLOCK.forEach(block->scan(block.getClass(),seen,dead));
        BuiltInRegistries.ITEM.forEach(item->scan(item.getClass(),seen,dead));
        scan(MachineBlockEntity.class,seen,dead);
        check.accept(dead.isEmpty(),"No gameplay method only looks like a vanilla override: "+dead);
        ticks(level,pos,check);neighbors(level,pos,check);sync(level,pos,check);
        assertions.accept(failed.isEmpty(),"Vanilla hooks: "+String.join(" | ",failed));
        System.out.println("FOUNDATIONS_HOOKS_PASSED");
    }
    private static void scan(Class<?> type,Set<Class<?>> seen,Set<String> dead){
        for(Class<?> c=type;c!=null&&c.getName().startsWith(ROOT)&&seen.add(c);c=c.getSuperclass()){
            var parents=new LinkedHashSet<Class<?>>();parents(c.getSuperclass(),parents);for(var i:c.getInterfaces())parents(i,parents);
            parents.removeIf(p->p==Object.class||p.getName().startsWith(ROOT));
            for(Method own:c.getDeclaredMethods()){
                if(own.isSynthetic()||Modifier.isStatic(own.getModifiers())||Modifier.isPrivate(own.getModifiers()))continue;
                boolean named=false,overrides=false;
                for(var p:parents)for(Method other:p.getDeclaredMethods()){
                    if(other.isSynthetic()||!other.getName().equals(own.getName())||Modifier.isStatic(other.getModifiers())||Modifier.isPrivate(other.getModifiers()))continue;
                    named=true;overrides|=Arrays.equals(other.getParameterTypes(),own.getParameterTypes());
                }
                if(named&&!overrides)dead.add(c.getSimpleName()+"."+own.getName());
            }
        }
    }
    private static void parents(Class<?> c,Set<Class<?>> into){if(c==null||!into.add(c))return;parents(c.getSuperclass(),into);for(var i:c.getInterfaces())parents(i,into);}
    private static void ticks(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.fromString("5f0e8f1c-6a64-4c6b-8f0e-1fd3f1a2c9b7"),"HookRegression"));
        player.setPos(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        var smelter=new ItemStack(Content.item("smelting_module"));((CalculatorItem)smelter.getItem()).longStorage(smelter).receive(5000,false);
        smelter.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.RAW_IRON),ItemStack.EMPTY,ItemStack.EMPTY)));
        smelter.inventoryTick(level,player,null);
        check.accept(CircuitData.tag(smelter).getIntOr("SmeltProgress",0)==1,"A carried smelting module works in the background");
        var carrier=new ItemStack(Content.item("flawless_calculator"));((CalculatorItem)carrier.getItem()).longStorage(carrier).receive(5000,false);
        var installed=new ItemStack(Content.item("smelting_module"));installed.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.RAW_IRON),ItemStack.EMPTY,ItemStack.EMPTY)));
        carrier.set(Content.MODULES.get(),ItemContainerContents.fromItems(List.of(installed)));carrier.inventoryTick(level,player,null);
        var modules=NonNullList.withSize(16,ItemStack.EMPTY);carrier.get(Content.MODULES.get()).copyInto(modules);
        check.accept(CircuitData.tag(modules.get(0)).getIntOr("SmeltProgress",0)==1,"An installed smelting module works in the background");
        Rc1Assertions.setting("nutrition.restoreInterval",1,()->{
            var module=new ItemStack(Content.item("nutrition_module"));NutritionData.set(module,"hunger",50);
            player.getFoodData().setFoodLevel(10);module.inventoryTick(level,player,null);
            check.accept(player.getFoodData().getFoodLevel()>10&&NutritionData.get(module,"hunger")<50,"A carried nutrition module feeds its owner");
        });
    }
    private static void neighbors(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        var east=ConnectedDecorBlock.SIDES.get(Direction.EAST);
        for(String[] pair:new String[][]{{"amethyst_piping","amethyst_piping"},{"amethyst_piping","hunger_processor"},{"tanzanite_piping","health_processor"}}){
            level.setBlockAndUpdate(pos,Content.block(pair[0]).defaultBlockState());
            level.setBlockAndUpdate(pos.east(),Content.block(pair[1]).defaultBlockState());
            check.accept(level.getBlockState(pos).getValue(east),pair[0]+" connects when "+pair[1]+" is placed beside it");
            level.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState());
            check.accept(!level.getBlockState(pos).getValue(east),pair[0]+" disconnects when "+pair[1]+" is removed");
        }
        var decor=BuiltInRegistries.BLOCK.stream().filter(b->b.getClass()==ConnectedDecorBlock.class).findFirst().orElseThrow().defaultBlockState();
        level.setBlockAndUpdate(pos,decor);level.setBlockAndUpdate(pos.east(),decor);
        check.accept(level.getBlockState(pos).getValue(east),"Connected glass and stone join a later neighbor");
        level.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
    }
    private static void sync(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        var state=Content.block("precision_chamber").defaultBlockState();level.setBlockAndUpdate(pos,state);
        var server=(MachineBlockEntity)level.getBlockEntity(pos);
        server.energy.receive(1234,false);server.progress=7;server.totalTicks=321;server.lastCrankTick=99;server.program.putBoolean("LidOpen",true);
        server.inventory.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
        var client=new MachineBlockEntity(pos,state);client.inventory.setStackInSlot(14,new ItemStack(Items.EMERALD,2));
        var tag=((net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket)server.getUpdatePacket()).getTag();
        client.onDataPacket(null,TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),tag));
        check.accept(client.energy.stored()==1234&&client.progress==7&&client.totalTicks==321,"Machine updates carry energy and progress to clients");
        check.accept(client.lastCrankTick==99&&client.program.getBooleanOr("LidOpen",false),"Machine updates carry crank and lid animation state");
        check.accept(ItemStack.matches(client.inventory.getStackInSlot(0),new ItemStack(Items.DIAMOND,3)),"Machine updates carry the displayed item");
        check.accept(client.inventory.getStackInSlot(14).getCount()==2,"Machine updates do not blank an open menu's other slots");
        var chunk=new MachineBlockEntity(pos,state);chunk.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),server.getUpdateTag(level.registryAccess())));
        check.accept(chunk.energy.stored()==1234&&chunk.totalTicks==321,"Chunk loading carries machine state to clients");
        server.suppressDrops=true;level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
    }
    private HookAssertions(){}
}
