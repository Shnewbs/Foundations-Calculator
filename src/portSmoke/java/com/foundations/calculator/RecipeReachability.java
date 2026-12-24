package com.foundations.calculator;

import com.foundations.calculator.content.Content;
import com.foundations.calculator.core.*;
import java.util.*;
import java.util.stream.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** Offers every machine recipe exactly its own ingredients and reports those another recipe always claims first. */
public final class RecipeReachability {
    /** The 1.12.2 source itself declares two results for identical inputs here; the first declaration keeps winning. */
    private static final Set<String> UPSTREAM=Set.of("calculator/0244","calculator/0341","calculator/0486","calculator/0475");
    public static List<String> shadowed(ServerLevel level){
        var result=new ArrayList<String>();
        for(String family:RecipeIndex.all(level).stream().map(r->r.value().machine()).collect(Collectors.toCollection(TreeSet::new))){
            // Research and analysis rewards deliberately choose among several recipes with one ingredient.
            if(family.equals("research")||family.startsWith("analysis_"))continue;
            for(var holder:RecipeIndex.allForMachine(level,family)){
                if(UPSTREAM.contains(holder.id().identifier().getPath()))continue;
                var recipe=holder.value();var stacks=new ArrayList<ItemStack>();
                for(var need:recipe.inputs()){
                    ItemStack stack=need.ingredient().items().findFirst().map(item->new ItemStack(item,need.count())).orElse(ItemStack.EMPTY);
                    if(need.circuitState()>0){var tag=CircuitData.tag(stack);tag.putInt("Stable",need.circuitState()==2?1:0);tag.putBoolean("Analysed",true);com.foundations.calculator.content.UtilityItems.put(stack,tag);}
                    stacks.add(stack);
                }
                var input=new ProcessInput(stacks);
                if(!recipe.matches(input,level)){result.add(family+" "+holder.id().identifier().getPath()+" rejects its own ingredients");continue;}
                // A fully researched player: locked recipes legitimately fall through to a broader one.
                var chosen=RecipeIndex.allForMachine(level,family).stream().filter(r->r.value().matches(input,level)).findFirst();
                if(chosen.get()!=holder&&!same(chosen.get().value(),recipe))result.add(family+" "+holder.id().identifier().getPath()+" ("+name(recipe)+") yields "+name(chosen.get().value())+" from "+chosen.get().id().identifier().getPath());
            }
        }
        return result;
    }
    private static String name(ProcessRecipe r){return r.outputs().isEmpty()?"value "+r.value():r.outputs().stream().map(o->o.stack().getCount()+"x"+Content.path(o.stack())).collect(Collectors.joining("+"));}
    private static boolean same(ProcessRecipe a,ProcessRecipe b){return name(a).equals(name(b))&&a.value()==b.value();}
    private RecipeReachability(){}
}
