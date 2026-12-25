package com.foundations.calculator.core;

import java.util.*;
import com.foundations.calculator.FoundationsCalculator;
import com.foundations.calculator.content.Content;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Sorted, policy-applied families; values deliberately do not retain their weak RecipeManager key. */
@EventBusSubscriber(modid=FoundationsCalculator.ID)
public final class RecipeIndex {
    private record Index(Map<String,List<RecipeHolder<ProcessRecipe>>> families,
                         List<RecipeHolder<ProcessRecipe>> all,
                         Map<String,Map<net.minecraft.world.item.Item,Boolean>> ingredients) {}
    private static final Map<RecipeManager,Index> CACHE = new WeakHashMap<>();
    private static volatile long revision;
    public static long revision() { return revision; }
    public static List<RecipeHolder<ProcessRecipe>> forMachine(Level level,String machine) {
        return forMachine(level,machine,null);
    }
    public static List<RecipeHolder<ProcessRecipe>> forMachine(Level level,String machine,UUID player) {
        return allForMachine(level,machine).stream().filter(r -> ResearchData.allowed(level,player,r.value())).toList();
    }
    /** First permitted match in the same deterministic order, without building a filtered family. */
    public static Optional<RecipeHolder<ProcessRecipe>> firstMatch(Level level,String machine,UUID player,ProcessInput input) {
        return firstMatch(level,machine,player,input,recipe -> true);
    }
    public static Optional<RecipeHolder<ProcessRecipe>> firstMatch(Level level,String machine,UUID player,ProcessInput input,
            java.util.function.Predicate<ProcessRecipe> eligible) {
        if(input.isEmpty())return Optional.empty();
        for(var holder:allForMachine(level,machine)) {
            var recipe=holder.value();
            if(eligible.test(recipe)&&ResearchData.allowed(level,player,recipe)&&recipe.matches(input,level))return Optional.of(holder);
        }
        return Optional.empty();
    }
    /** An exact ingredient outranks a tag that also accepts it, or the exact recipe could never be made.
     * Research and analysis choose among deliberately overlapping recipes and keep their id order. */
    private static long breadth(ProcessRecipe recipe) {
        if(recipe.machine().equals("research")||recipe.machine().startsWith("analysis_"))return 0;
        return recipe.inputs().stream().mapToLong(i -> i.ingredient().getItems().length).sum();
    }
    private static Index index(Level level) {
        return CACHE.computeIfAbsent(level.getRecipeManager(),manager -> {
            List<RecipeHolder<ProcessRecipe>> all = manager.getAllRecipesFor(Content.PROCESS_TYPE.get()).stream()
                .filter(r -> RecipePolicies.enabled(r,level)).map(RecipePolicies::apply)
                .sorted(Comparator.<RecipeHolder<ProcessRecipe>>comparingLong(r -> breadth(r.value()))
                    .thenComparing(r -> r.id().toString())).toList();
            Map<String,List<RecipeHolder<ProcessRecipe>>> families = new HashMap<>();
            for (var recipe : all) families.computeIfAbsent(recipe.value().machine(), k -> new ArrayList<>()).add(recipe);
            families.replaceAll((key,recipes) -> List.copyOf(recipes));
            return new Index(Map.copyOf(families),all,new HashMap<>());
        });
    }
    public static synchronized List<RecipeHolder<ProcessRecipe>> allForMachine(Level level,String machine) {
        return index(level).families().getOrDefault(machine,List.of());
    }
    /** Pipes may ask this for every item they carry, so plain items are answered once per recipe load. */
    public static synchronized boolean ingredient(Level level,String machine,net.minecraft.world.item.ItemStack stack) {
        var index=index(level);var recipes=index.families().getOrDefault(machine,List.of());
        if(recipes.isEmpty())return false;
        if(!stack.isComponentsPatchEmpty())return accepts(recipes,stack);
        return index.ingredients().computeIfAbsent(machine,k->new IdentityHashMap<>()).computeIfAbsent(stack.getItem(),k->accepts(recipes,stack));
    }
    private static boolean accepts(List<RecipeHolder<ProcessRecipe>> recipes,net.minecraft.world.item.ItemStack stack) {
        for(var recipe:recipes)for(var input:recipe.value().inputs())if(input.test(stack))return true;
        return false;
    }
    public static synchronized List<RecipeHolder<ProcessRecipe>> all(Level level) { return index(level).all(); }
    public static synchronized void clear() { CACHE.clear(); revision++; }
    @SubscribeEvent public static void reload(OnDatapackSyncEvent event) { clear(); }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { clear(); }
    private RecipeIndex() {}
}
