package com.foundations.calculator;

import java.util.List;
import java.util.function.BiConsumer;
import com.foundations.calculator.content.Content;
import com.foundations.calculator.content.HarvestLeaves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Loot conditions and commands fail quietly or only at server start when the platform changes their format:
 * an unknown loot field is ignored, which makes a conditional drop unconditional.
 */
public final class LootCommandAssertions {
    private static List<ItemStack> drops(ServerLevel level,BlockPos pos,BlockState state,ItemStack tool){return Block.getDrops(state,level,pos,null,null,tool);}
    private static boolean has(List<ItemStack> drops,String id){return drops.stream().anyMatch(s->s.is(Content.item(id)));}

    private static int execute(ServerLevel level,String command){
        int[] result={0};var source=level.getServer().createCommandSourceStack().withCallback((success,value)->result[0]=success?value:-1);
        level.getServer().getCommands().performPrefixedCommand(source,command);return result[0];
    }
    private static int suggestions(ServerLevel level,String text){
        // Same path as ServerCommandSuggestionsProvider, with an operator's permissions.
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var context=new net.minecraft.commands.ServerPlayerSuggestionContext(player){@Override public net.minecraft.server.permissions.PermissionSet permissions(){return net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS;}};
        return level.getServer().getCommands().suggestionBox().parse(text,context).computeSuggestions().join().getList().size();
    }

    public static void run(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        for(String[] crop:new String[][]{{"crop_broccoli","broccoli_seeds","broccoli"},{"crop_prunae","prunae_seeds","coal_dust"}}){
            var block=(CropBlock)Content.block(crop[0]);
            var young=drops(level,pos,block.getStateForAge(0),ItemStack.EMPTY);var ripe=drops(level,pos,block.getStateForAge(block.getMaxAge()),ItemStack.EMPTY);
            check.accept(has(young,crop[1])&&!has(young,crop[2]),crop[0]+" returns only its seed before maturity");
            check.accept(has(ripe,crop[1])&&has(ripe,crop[2]),crop[0]+" yields produce when mature");
        }
        var fruit=(CropBlock)Content.block("crop_fiddledew");
        check.accept(drops(level,pos,fruit.getStateForAge(0),ItemStack.EMPTY).stream().mapToInt(ItemStack::getCount).sum()==1,"Immature fiddledew only returns what was planted");
        check.accept(drops(level,pos,fruit.getStateForAge(fruit.getMaxAge()),ItemStack.EMPTY).stream().mapToInt(ItemStack::getCount).sum()==2,"Mature fiddledew yields one extra fruit");
        for(String wood:List.of("amethyst","tanzanite","pear","diamond")){
            var state=((HarvestLeaves)Content.block(wood+"_leaves")).defaultBlockState();int saplings=0,leaves=0;
            for(int i=0;i<2000;i++){var drop=drops(level,pos,state,ItemStack.EMPTY);if(has(drop,wood+"_sapling"))saplings++;if(has(drop,wood+"_leaves"))leaves++;}
            check.accept(leaves==0,wood+" leaves do not drop themselves without shears or silk touch");
            // 5% of 2,000 is 100; the bounds are more than five standard deviations away.
            check.accept(saplings>40&&saplings<160,wood+" leaves drop saplings at their 5% rate, got "+saplings);
            check.accept(has(drops(level,pos,state,new ItemStack(Items.SHEARS)),wood+"_leaves"),wood+" leaves can be sheared");
        }
        check.accept(execute(level,"foundations config find outputSlots")==1,"Operator config search executes");
        check.accept(execute(level,"foundations config get machine.extraction_chamber.outputSlots")==1,"Operator config lookup executes");
        check.accept(suggestions(level,"foundations config machine ")>0,"Machine names are suggested");
        check.accept(suggestions(level,"foundations config get machine.extraction")>0,"Setting names are suggested");
        check.accept(suggestions(level,"foundations research grant @p ")>0,"Research groups are suggested");
        org.slf4j.LoggerFactory.getLogger("FoundationsCalculator").info("FOUNDATIONS_LOOT_COMMANDS_PASSED");
    }
    private LootCommandAssertions(){}
}
