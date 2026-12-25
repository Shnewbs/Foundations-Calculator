package com.foundations.calculator;

import com.foundations.calculator.api.FoundationsPlants;
import com.foundations.calculator.content.*;
import com.foundations.calculator.core.*;
import com.foundations.calculator.menu.CalculatorMenu;
import com.mojang.authlib.GameProfile;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Behaviour restored from the 1.12.2 mod, driven through vanilla entry points. */
public final class PortedFeatureAssertions {
    /** Worlds are random: hills may bury the usual height, which blocks lines of sight and starves crops of light. */
    private static BlockPos openSky(ServerLevel level,BlockPos origin){
        int y=origin.getY();
        for(var column:BlockPos.betweenClosed(origin.offset(-5,0,-5),origin.offset(5,0,11))){level.getChunkAt(column);y=Math.max(y,level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,column.getX(),column.getZ())+3);}
        return origin.atY(y);
    }
    public static void run(ServerLevel level,BlockPos origin,BiConsumer<Boolean,String> assertions){
        var pos=openSky(level,origin);
        var failed=new ArrayList<String>();BiConsumer<Boolean,String> check=(passed,message)->{if(passed)assertions.accept(true,message);else failed.add(message);};
        wood(level,pos,check);terrain(check);leaves(level,pos,check);balance(level,pos,check);jump(level,pos,check);dispensers(level,pos,check);shapes(level,pos,check);lantern(level,pos,check);sides(level,pos,check);held(level,check);tall(level,pos,check);screens(level,pos,check);charged(level,pos,check);automated(level,pos,check);plug(level,pos,check);extractor(level,pos,check);plants(level,pos,check);transactions(level,pos,check);snapshots(level,check);
        assertions.accept(failed.isEmpty(),"Ported features: "+String.join(" | ",failed));
        System.out.println("FOUNDATIONS_PORTED_FEATURES_PASSED");
    }
    private static boolean has(List<ItemStack> stacks,String id){return stacks.stream().anyMatch(s->s.is(Content.item(id)));}
    private static void wood(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        level.setBlockAndUpdate(pos,Content.block("basic_greenhouse").defaultBlockState());var house=(MachineBlockEntity)level.getBlockEntity(pos);
        for(String tree:new String[]{"amethyst","tanzanite","pear","diamond"})
            check.accept(GreenhouseProgram.acceptsInput(house,0,new ItemStack(Content.item(tree+"_log")))&&GreenhouseProgram.acceptsInput(house,1,new ItemStack(Content.item(tree+"_stairs")))&&GreenhouseProgram.acceptsInput(house,3,new ItemStack(Content.item(tree+"_planks"))),"Greenhouses can be built from "+tree+" wood");
        check.accept(GreenhouseProgram.acceptsInput(house,1,new ItemStack(Items.QUARTZ_STAIRS))&&!GreenhouseProgram.acceptsInput(house,1,new ItemStack(Items.STONE)),"Greenhouses accept stairs of any material");
        house.suppressDrops=true;clear(level,pos);
        level.setBlockAndUpdate(pos,Blocks.OAK_FENCE.defaultBlockState());level.setBlockAndUpdate(pos.east(),Content.block("pear_fence").defaultBlockState());
        check.accept(level.getBlockState(pos).getValue(FenceBlock.EAST),"Wooden fences connect to vanilla wooden fences");
        clear(level,pos.east());clear(level,pos);
        check.accept(new ItemStack(Content.item("rotten_pear")).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,net.minecraft.resources.Identifier.fromNamespaceAndPath("c","slime_balls"))),"Rotten pears count as slime balls");
    }
    private static void terrain(BiConsumer<Boolean,String> check){
        var slab=Blocks.STONE_SLAB.defaultBlockState();var type=net.minecraft.world.level.block.state.properties.BlockStateProperties.SLAB_TYPE;
        var DOUBLE=net.minecraft.world.level.block.state.properties.SlabType.DOUBLE;var TOP=net.minecraft.world.level.block.state.properties.SlabType.TOP;
        check.accept(AtomicTerrainModule.placed(slab.setValue(type,DOUBLE)).getValue(type)!=DOUBLE&&AtomicTerrainModule.placed(slab.setValue(type,TOP)).getValue(type)==TOP
            &&AtomicTerrainModule.placed(Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES,4)).getValue(CandleBlock.CANDLES)==1
            &&AtomicTerrainModule.placed(Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7)).getValue(CropBlock.AGE)==0
            &&AtomicTerrainModule.placed(Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X)).getValue(RotatedPillarBlock.AXIS)==Direction.Axis.X,"The Atomic Terrain Module places only what one item pays for");
    }
    private static void leaves(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        for(String[] tree:new String[][]{{"pear_leaves","pear","rotten_pear"},{"diamond_leaves","weakened_diamond","flawless_diamond"}}){
            var state=Content.block(tree[0]).defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
            for(int age=2;age<=4;age++){var drops=MachinePrograms.harvestDrops(state.setValue(HarvestLeaves.AGE,age));
                check.accept(has(drops,tree[1])&&has(drops,tree[2])==(age>=3),tree[0]+" stage "+age+" gives its main product, and the second from stage 3");}
            Rc1Assertions.setting(tree[0].startsWith("pear")?"plants.pearLeafGrowthChance":"plants.diamondLeafGrowthChance",1,()->{
                level.setBlockAndUpdate(pos,state);for(int i=0;i<12;i++)level.getBlockState(pos).randomTick(level,pos,level.getRandom());
                check.accept(level.getBlockState(pos).is(state.getBlock())&&level.getBlockState(pos).getValue(HarvestLeaves.AGE)==3,tree[0]+" stop growing at the stage that gives both products");
            });
        }
        level.setBlockAndUpdate(pos.west(),Content.block("algorithm_assimilator").defaultBlockState());var machine=(MachineBlockEntity)level.getBlockEntity(pos.west());
        UuidTags.put(machine.program,"Owner",UUID.randomUUID());int bonus=0;
        for(int i=0;i<200;i++){level.setBlockAndUpdate(pos,Content.block("pear_leaves").defaultBlockState().setValue(LeavesBlock.PERSISTENT,true).setValue(HarvestLeaves.AGE,2));if(has(MachinePrograms.harvestLeaves(machine,pos),"rotten_pear"))bonus++;}
        check.accept(bonus>55&&bonus<145,"The Algorithm Assimilator gets the second product from about half its harvests, got "+bonus+"/200");
        clear(level,pos.west());clear(level,pos);
    }
    /** Numbers and rules taken from the 1.12.2 source. */
    private static void balance(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        BlockPos at=pos.above();var player=FakePlayerFactory.get(level,new GameProfile(UUID.nameUUIDFromBytes("balance".getBytes(java.nio.charset.StandardCharsets.UTF_8)),"balance"));
        Rc1Assertions.setting("plants.leafGrowthChance",1,()->{
            var leaf=Content.block("amethyst_leaves").defaultBlockState().setValue(LeavesBlock.DISTANCE,7);level.setBlockAndUpdate(at,leaf);
            for(Direction d:Direction.values())level.setBlockAndUpdate(at.relative(d),Blocks.STONE.defaultBlockState());
            for(int i=0;i<8;i++)level.getBlockState(at).randomTick(level,at,level.getRandom());
            check.accept(level.getBlockState(at).is(leaf.getBlock())&&level.getBlockState(at).getValue(HarvestLeaves.AGE)==0,"Enclosed leaves neither grow nor decay");
            clear(level,at.above());for(int i=0;i<8;i++)level.getBlockState(at).randomTick(level,at,level.getRandom());
            check.accept(level.getBlockState(at).is(leaf.getBlock())&&level.getBlockState(at).getValue(HarvestLeaves.AGE)==3,"Leaves with an open side ripen and do not decay");
            for(Direction d:Direction.values())clear(level,at.relative(d));clear(level,at);
        });
        level.setBlockAndUpdate(at,Content.block("pear_leaves").defaultBlockState().setValue(HarvestLeaves.AGE,3));
        level.getBlockState(at).useWithoutItem(level,player,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
        check.accept(level.getBlockState(at).getValue(HarvestLeaves.AGE)==3,"Fruit cannot be picked by hand");clear(level,at);
        level.setBlockAndUpdate(at,Content.block("reinforced_furnace").defaultBlockState());var furnace=(MachineBlockEntity)level.getBlockEntity(at);
        int[][] speeds={{0,200,1600},{1,188,1700},{8,105,2400},{15,23,3100},{16,8,3200}};
        for(int[] row:speeds){furnace.inventory.setStackInSlot(21,row[0]==0?ItemStack.EMPTY:new ItemStack(Content.item("speed_upgrade"),row[0]));
            check.accept(furnace.upgradeProcessTicks(200)==row[1]&&furnace.upgradeEnergyCost(1600)==row[2],row[0]+" Speed Upgrades: "+furnace.upgradeProcessTicks(200)+" ticks, "+furnace.upgradeEnergyCost(1600)+" FE");}
        furnace.inventory.setStackInSlot(22,new ItemStack(Content.item("energy_upgrade"),16));check.accept(furnace.upgradeEnergyCost(1600)==1600,"Full Speed and Energy Upgrades cancel out");
        furnace.inventory.setStackInSlot(21,ItemStack.EMPTY);check.accept(furnace.upgradeEnergyCost(1600)==0&&furnace.upgradeProcessTicks(3)==3,"Sixteen Energy Upgrades make processing free");furnace.inventory.setStackInSlot(22,ItemStack.EMPTY);
        for(boolean skip:new boolean[]{false,true}){
            clear(level,at);level.setBlockAndUpdate(at,Content.block("analysing_chamber").defaultBlockState());var chamber=(MachineBlockEntity)level.getBlockEntity(at);
            var circuit=new ItemStack(Content.item("circuit_board_1"));var rolls=new net.minecraft.nbt.CompoundTag();rolls.putInt("Stable",1);rolls.putInt("Energy",-1);for(int i=1;i<=6;i++)rolls.putInt("Item"+i,i<=3?1:-1);
            circuit.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(rolls));chamber.inventory.setStackInSlot(0,circuit);
            if(skip)chamber.inventory.setStackInSlot(21,new ItemStack(Content.item("void_upgrade")));
            for(int i=0;i<5;i++)MachineBlockEntity.tick(level,at,level.getBlockState(at),chamber);
            var found=new ArrayList<ItemStack>();for(int i=14;i<20;i++)found.add(chamber.inventory.getStackInSlot(i));
            check.accept(has(found,"calculator")==!skip&&has(found,"enriched_gold")==!skip&&has(found,"energy_module")&&has(found,"circuit_board_1"),"Analysing Chamber "+(skip?"with":"without")+" a Void Upgrade gave "+found);
            if(skip){for(int i=14;i<20;i++)chamber.inventory.setStackInSlot(i,new ItemStack(Items.COBBLESTONE,64));chamber.pending.add(new ItemStack(Items.DIAMOND));MachineBlockEntity.tick(level,at,level.getBlockState(at),chamber);
                check.accept(chamber.pending.size()==1,"The Void Upgrade never deletes an Analysing Chamber's blocked rewards");chamber.pending.clear();for(int i=0;i<25;i++)chamber.inventory.setStackInSlot(i,ItemStack.EMPTY);}
            for(int i=0;i<25;i++)chamber.inventory.setStackInSlot(i,ItemStack.EMPTY);
        }
        clear(level,at);level.setBlockAndUpdate(at,Content.block("hand_cranked_generator").defaultBlockState());level.setBlockAndUpdate(at.above(),Content.block("crank_handle").defaultBlockState());
        var generator=(MachineBlockEntity)level.getBlockEntity(at);player.setPos(Vec3.atCenterOf(at.east(2)));var hit=new BlockHitResult(Vec3.atCenterOf(at.above()),Direction.UP,at.above(),false);
        Rc1Assertions.setting("generation.crankHandleBreakChance",0.0,()->{
            level.getBlockState(at.above()).useWithoutItem(level,player,hit);var handle=(MachineBlockEntity)level.getBlockEntity(at.above());
            check.accept(handle!=null&&handle.lastCrankTick==level.getGameTime()&&generator.energy.stored()==0,"Turning the handle starts one turn");
            for(int i=1;i<=30;i++){handle.lastCrankTick=level.getGameTime()-i;MachineBlockEntity.tick(level,at,level.getBlockState(at),generator);}
            check.accept(generator.energy.stored()==72,"One turn gives 72 FE, got "+generator.energy.stored());handle.lastCrankTick=Long.MIN_VALUE;
        });
        sweep(level,new AABB(at).inflate(4));Rc1Assertions.setting("generation.crankHandleBreakChance",1.0,()->level.getBlockState(at.above()).useWithoutItem(level,player,hit));
        check.accept(level.getBlockState(at.above()).isAir()&&level.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(4)).stream().allMatch(e->e.getItem().is(Items.STICK)&&e.getItem().getCount()==2)&&!level.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(4)).isEmpty(),"A handle breaks into two sticks");
        generator.energy.load(0);sweep(level,new AABB(at).inflate(4));clear(level,at.above());clear(level,at);
        var hunger=new ItemStack(Content.item("hunger_module"));NutritionData.set(hunger,"hunger",100);player.setShiftKeyDown(false);player.getFoodData().setFoodLevel(17);player.getFoodData().setSaturation(0);
        UtilityItems.use("hunger_module",hunger,hunger,level,player);check.accept(NutritionData.get(hunger,"hunger")==100&&player.getFoodData().getFoodLevel()==17,"A plain use only shows the points");
        player.setShiftKeyDown(true);UtilityItems.use("hunger_module",hunger,hunger,level,player);
        check.accept(NutritionData.get(hunger,"hunger")==97&&player.getFoodData().getFoodLevel()==20&&player.getFoodData().getSaturationLevel()==20,"Sneak-use fills hunger and saturation");
        var both=new ItemStack(Content.item("nutrition_module"));NutritionData.set(both,"hunger",100);player.getFoodData().setFoodLevel(10);player.getFoodData().setSaturation(0);
        UtilityItems.use("nutrition_module",both,both,level,player);check.accept(NutritionData.get(both,"hunger")==100,"A Nutrition Module only works by itself");
        NutritionData.restore(player,both,2);check.accept(NutritionData.get(both,"hunger")==98&&player.getFoodData().getFoodLevel()==12&&player.getFoodData().getSaturationLevel()<1,"Automatic feeding keeps its small saturation");
        player.setShiftKeyDown(false);player.getFoodData().setFoodLevel(20);
        var axe=new ItemStack(Content.item("flawless_diamond_axe")).get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        check.accept(axe!=null&&axe.modifiers().stream().map(e->e.modifier().amount()).sorted().toList().equals(List.of(-3.5,5.0)),"Axes add only their material damage and swing at -3.5: "+axe);
        var stone=new ItemStack(Content.item("stable_stone_normal"));var red=new ItemStack(Content.item("redstone_ingot"));
        var grid=net.minecraft.world.item.crafting.CraftingInput.of(3,3,List.of(ItemStack.EMPTY,new ItemStack(Content.item("fire_diamond")),ItemStack.EMPTY,red,new ItemStack(Content.item("atomic_module")),red.copy(),stone,stone.copy(),stone.copy()));
        check.accept(level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,grid,level).map(r->r.value().assemble(grid)).filter(s->s.is(Content.item("magnetic_flux"))).isPresent(),"Magnetic Flux can be crafted");
    }
    private static void jump(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"[Jump]"));var wall=pos.offset(0,0,6);
        level.setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());
        player.setPos(pos.getX()+.5,wall.getY()+.5-player.getEyeHeight(),pos.getZ()+.5);player.setYRot(0);player.setXRot(0);player.setYHeadRot(0);
        check.accept(wall.equals(JumpProgram.target(level,player)),"A jump lands on the block in view, got "+JumpProgram.target(level,player));
        level.setBlockAndUpdate(wall.above(),Blocks.STONE.defaultBlockState());
        check.accept(wall.north().equals(JumpProgram.target(level,player)),"A covered block puts the player beside the face in view, got "+JumpProgram.target(level,player));
        level.setBlockAndUpdate(wall.north().above(2),Blocks.STONE.defaultBlockState());
        var battery=new ItemStack(Content.item("jump_module"));var item=(CalculatorItem)battery.getItem();
        check.accept(!JumpProgram.use(battery,level,player),"An empty module cannot jump");
        item.storage(battery).receiveEnergy(5000,false);int stored=item.energy(battery);
        check.accept(JumpProgram.target(level,player)==null&&!JumpProgram.use(battery,level,player)&&item.energy(battery)==stored,"A blocked jump costs nothing");
        clear(level,wall.north().above(2));clear(level,wall.above());
        check.accept(JumpProgram.use(battery,level,player)&&item.energy(battery)==stored-CalculatorConfig.integer("module.jump_module.teleportCost",1000),"A jump spends its energy once");
        check.accept(!JumpProgram.use(battery,level,player),"Jumps have a cooldown");
        clear(level,wall);
    }
    private static void dispensers(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        var area=new AABB(pos).inflate(3);
        for(String id:MaterialDispensing.ITEMS){
            check.accept(dispense(level,pos,id)==0&&!(id.endsWith("grenade")?found(level,area,GrenadeEntity.class).isEmpty():found(level,area,ThrownMaterialEntity.class).isEmpty()),"A dispenser throws "+id);sweep(level,area);
        }
        boolean allowed=CalculatorConfig.GRENADES.get();
        try{CalculatorConfig.GRENADES.set(false);
            check.accept(dispense(level,pos,"grenade")==0&&found(level,area,GrenadeEntity.class).isEmpty()&&!found(level,area,ItemEntity.class).isEmpty(),"Dispensers drop grenades when the server disables them");
        }finally{CalculatorConfig.GRENADES.set(allowed);}
        sweep(level,area);clear(level,pos);
    }
    private static int dispense(ServerLevel level,BlockPos pos,String id){
        level.setBlockAndUpdate(pos,Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING,Direction.UP));
        var dispenser=(DispenserBlockEntity)level.getBlockEntity(pos);dispenser.setItem(0,new ItemStack(Content.item(id)));
        level.getBlockState(pos).tick(level,pos,level.getRandom());return dispenser.getItem(0).getCount();
    }
    private static <T extends Entity> List<T> found(ServerLevel level,AABB area,Class<T> type){return level.getEntitiesOfClass(type,area);}
    private static void sweep(ServerLevel level,AABB area){for(Entity e:found(level,area,Entity.class))if(e instanceof GrenadeEntity||e instanceof ThrownMaterialEntity||e instanceof ItemEntity)e.discard();}
    private static void shapes(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        Map.of("calculator_plug",9,"rain_sensor",6,"calculator_locator",12,"crank_handle",10,"algorithm_assimilator",14,"power_cube",16).forEach((id,height)->
            check.accept(Math.abs(Content.block(id).defaultBlockState().getShape(level,pos).max(Direction.Axis.Y)*16-height)<.01,id+" outline is "+height+"/16 tall"));
        level.setBlockAndUpdate(pos,Content.block("power_cube").defaultBlockState());var at=pos.east();
        level.setBlockAndUpdate(at,Content.block("calculator_screen_block").defaultBlockState().setValue(MachineBlock.FACING,Direction.EAST));
        var state=level.getBlockState(at);
        check.accept(state.getCollisionShape(level,at).isEmpty()&&state.getShape(level,at).max(Direction.Axis.X)<.2,"A Calculator Screen is thin and has no collision");
        check.accept(has(Block.getDrops(state,level,at,level.getBlockEntity(at),null,ItemStack.EMPTY),"calculator_screen"),"A Calculator Screen drops the item that places it");
        clear(level,pos);check.accept(level.isEmptyBlock(at),"A Calculator Screen falls off with its wall");
        sweep(level,new AABB(at).inflate(3));
    }
    private static void lantern(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        level.setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());var at=pos.east();var player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"[Lantern]"));
        player.setPos(at.getX()+2.5,at.getY(),at.getZ()+.5);var stack=new ItemStack(Content.item("gas_lantern_off"));player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos).add(.5,0,0),Direction.EAST,pos,false)));
        var state=level.getBlockState(at);
        check.accept(state.getBlock() instanceof GasLanternBlock&&state.getValue(GasLanternBlock.WALL)&&state.getValue(MachineBlock.FACING)==Direction.EAST&&state.getShape(level,at).max(Direction.Axis.X)<.4,"A Gas Lantern placed on a wall hangs from it");
        clear(level,pos);state=level.getBlockState(at);
        check.accept(state.getBlock() instanceof GasLanternBlock&&!state.getValue(GasLanternBlock.WALL),"A Gas Lantern stands on its own once the wall is gone");
        clear(level,at);level.setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());stack=new ItemStack(Content.item("lantern"));player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos).add(.5,0,0),Direction.EAST,pos,false)));
        state=level.getBlockState(at);check.accept(state.is(Content.block("lantern"))&&state.getValue(GasLanternBlock.WALL)&&state.getShape(level,at).max(Direction.Axis.X)<.4,"A Lantern placed on a wall hangs from it");
        clear(level,pos);check.accept(level.isEmptyBlock(at),"A Lantern falls with its wall");
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);clear(level,at);sweep(level,new AABB(at).inflate(3));
    }
    private static void screens(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        BlockPos at=pos.above();clear(level,at);var player=FakePlayerFactory.get(level,new GameProfile(UUID.nameUUIDFromBytes("screens".getBytes(java.nio.charset.StandardCharsets.UTF_8)),"screens"));
        level.setBlockAndUpdate(at,Content.block("calculator_plug").defaultBlockState());var plug=(MachineBlockEntity)level.getBlockEntity(at);
        check.accept(MachineDiagnostics.machine(plug).status()==MachineStatus.NEED_STABLE,"An empty plug asks for a stable circuit");
        plug.inventory.setStackInSlot(0,new ItemStack(Content.item("soil")));check.accept(MachineDiagnostics.machine(plug).status()==MachineStatus.STABILISING,"A filled plug reports that it works");
        clear(level,at);level.setBlockAndUpdate(at.west(),Content.block("power_cube").defaultBlockState());level.setBlockAndUpdate(at,Content.block("calculator_screen_block").defaultBlockState().setValue(MachineBlock.FACING,Direction.EAST));
        check.accept(level.getBlockState(at).useWithoutItem(level,player,new BlockHitResult(Vec3.atCenterOf(at),Direction.EAST,at,false))==net.minecraft.world.InteractionResult.PASS,"Calculator Screens open no menu");
        clear(level,at);clear(level,at.west());sweep(level,new AABB(at).inflate(4));
    }
    private static void automated(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        BlockPos at=pos.above();
        String[][] cases={{"reinforced_furnace","0","minecraft:iron_ore","soil"},{"co2_generator","0","minecraft:coal","soil"},{"starch_extractor","0","minecraft:coal","minecraft:dirt"},{"starch_extractor","1","minecraft:potato","minecraft:dirt"},{"hunger_processor","0","minecraft:apple","minecraft:dirt"},{"analysing_chamber","0","circuit_board_0","minecraft:dirt"},{"atomic_multiplier","0","minecraft:dirt","minecraft:iron_pickaxe"}};
        for(var c:cases){
            clear(level,at);level.setBlockAndUpdate(at,Content.block(c[0]).defaultBlockState());var machine=(MachineBlockEntity)level.getBlockEntity(at);int slot=Integer.parseInt(c[1]);var port=machine.automation(Direction.UP);
            for(int k=2;k<4;k++){
                var item=c[k].startsWith("minecraft:")?net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(named(c[k])).findFirst().orElseThrow():Content.item(c[k]);
                check.accept(port.insertItem(slot,new ItemStack(item),true).isEmpty()==(k==2),"Pipes "+(k==2?"can":"cannot")+" insert "+c[k]+" into "+c[0]);
            }
        }
        clear(level,at);level.setBlockAndUpdate(at,Content.block("stone_separator").defaultBlockState());var separator=(MachineBlockEntity)level.getBlockEntity(at);
        check.accept(!separator.automation(Direction.UP).insertItem(0,new ItemStack(Items.APPLE),true).isEmpty()&&separator.inventory.isItemValid(0,new ItemStack(Items.APPLE)),"Pipes cannot jam a separator; players are not restricted");
        clear(level,at);
    }
    private static java.util.function.Predicate<net.minecraft.world.item.Item> named(String id){return i->net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).toString().equals(id);}
    private static void charged(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        BlockPos at=pos.above();clear(level,at);sweep(level,new AABB(at).inflate(4));var player=FakePlayerFactory.get(level,new GameProfile(UUID.nameUUIDFromBytes("charged".getBytes(java.nio.charset.StandardCharsets.UTF_8)),"charged"));
        level.setBlockAndUpdate(at,Content.block("power_cube").defaultBlockState());((MachineBlockEntity)level.getBlockEntity(at)).energy.load(4321);level.destroyBlock(at,true);
        var dropped=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(4)).stream().map(net.minecraft.world.entity.item.ItemEntity::getItem).filter(s->s.is(Content.item("power_cube"))).findFirst().orElse(ItemStack.EMPTY).copy();
        check.accept(Long.valueOf(4321).equals(dropped.get(Content.ENERGY_LONG.get())),"A broken machine keeps its energy on the item");
        level.setBlockAndUpdate(at,Content.block("power_cube").defaultBlockState());Content.block("power_cube").setPlacedBy(level,at,level.getBlockState(at),player,dropped);
        check.accept(((MachineBlockEntity)level.getBlockEntity(at)).energy.stored()==4321,"A placed machine takes its energy back");
        ((MachineBlockEntity)level.getBlockEntity(at)).energy.load(0);sweep(level,new AABB(at).inflate(4));level.destroyBlock(at,true);
        check.accept(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(4)).stream().noneMatch(e->e.getItem().has(Content.ENERGY_LONG.get())),"Empty machines still stack");
        for(String kind:new String[]{"basic_greenhouse","stone_assimilator"}){
            clear(level,at);sweep(level,new AABB(at).inflate(4));level.setBlockAndUpdate(at,Content.block(kind).defaultBlockState());var used=(MachineBlockEntity)level.getBlockEntity(at);used.program.putInt("Carbon",777);used.program.putInt("health",55);used.program.putInt("hunger",66);level.destroyBlock(at,true);
            var kept=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(4)).stream().map(net.minecraft.world.entity.item.ItemEntity::getItem).filter(s->s.is(Content.item(kind))).findFirst().orElse(ItemStack.EMPTY).copy();
            level.setBlockAndUpdate(at,Content.block(kind).defaultBlockState());Content.block(kind).setPlacedBy(level,at,level.getBlockState(at),player,kept);var placed=(MachineBlockEntity)level.getBlockEntity(at);
            check.accept(kind.equals("basic_greenhouse")?placed.program.getIntOr("Carbon",0)==777:placed.program.getIntOr("health",0)==55&&placed.program.getIntOr("hunger",0)==66,kind+" keeps its stored carbon or points");
            if(kind.equals("basic_greenhouse")){
                clear(level,at);level.setBlockAndUpdate(at,Content.block(kind).defaultBlockState());var full=(MachineBlockEntity)level.getBlockEntity(at);full.program.putInt("Carbon",888);full.energy.load(4000);
                player.setPos(Vec3.atCenterOf(at.east(2)));player.getInventory().clearContent();player.setShiftKeyDown(true);
                WrenchActions.use(new net.minecraft.world.item.context.UseOnContext(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Content.item("wrench")),new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));player.setShiftKeyDown(false);
                ItemStack packed=ItemStack.EMPTY;for(int i=0;i<36;i++)if(player.getInventory().getItem(i).is(Content.item(kind)))packed=player.getInventory().getItem(i).copy();
                level.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
                ((net.minecraft.world.item.BlockItem)packed.getItem()).place(new net.minecraft.world.item.context.BlockPlaceContext(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,packed,new BlockHitResult(Vec3.atBottomCenterOf(at),Direction.UP,at.below(),false)));
                check.accept(level.getBlockEntity(at) instanceof MachineBlockEntity again&&again.program.getIntOr("Carbon",0)==888&&again.energy.stored()==4000,"A wrench-packed greenhouse keeps its carbon and energy");clear(level,at.below());player.getInventory().clearContent();
            }
        }
        clear(level,at);sweep(level,new AABB(at).inflate(4));
    }
    private static void tall(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        BlockPos at=pos.above();for(int i=0;i<4;i++)clear(level,at.above(i));sweep(level,new AABB(at).inflate(4));
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.nameUUIDFromBytes("tall".getBytes(java.nio.charset.StandardCharsets.UTF_8)),"tall"));player.setPos(Vec3.atCenterOf(at.east(2)));
        level.setBlockAndUpdate(at,Content.block("conductor_mast").defaultBlockState());Content.block("conductor_mast").setPlacedBy(level,at,level.getBlockState(at),player,new ItemStack(Content.item("conductor_mast")));
        var tall=level.getBlockState(at.above());check.accept(tall.getBlock() instanceof MachineExtensionBlock&&tall.getCloneItemStack(level,at.above(),false).is(Content.item("conductor_mast")),"Picking the upper part of a tall machine gives the machine");
        var mode=player.gameMode.getGameModeForPlayer();player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.gameMode.destroyBlock(at.above());
        check.accept(level.isEmptyBlock(at)&&level.isEmptyBlock(at.above())&&level.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(4)).isEmpty(),"Breaking the upper part in Creative removes the machine without drops");
        player.setGameMode(mode);for(int i=0;i<4;i++)clear(level,at.above(i));
        ItemStack warp=new ItemStack(Content.item("warp_module"));player.setItemInHand(InteractionHand.MAIN_HAND,warp);player.setShiftKeyDown(true);level.setBlockAndUpdate(at,Blocks.DIRT.defaultBlockState());
        var result=warp.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));
        check.accept(result==net.minecraft.world.InteractionResult.FAIL&&!CircuitData.tag(warp).contains("WarpPos"),"Sneak-using a Warp Module on ordinary blocks neither binds nor warps");
        player.setShiftKeyDown(false);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);clear(level,at);
    }
    private static void held(ServerLevel level,BiConsumer<Boolean,String> check){
        ItemStack circuit=new ItemStack(Content.item("circuit_board_0"));String plain=circuit.getHoverName().getString();
        net.minecraft.nbt.CompoundTag data=new net.minecraft.nbt.CompoundTag();data.putBoolean("Analysed",true);data.putInt("Stable",1);UtilityItems.put(circuit,data);check.accept(circuit.getHoverName().getString().equals(plain+"A"),"A stable analysed circuit is labelled A");
        data=new net.minecraft.nbt.CompoundTag();data.putBoolean("Analysed",true);UtilityItems.put(circuit,data);check.accept(circuit.getHoverName().getString().equals(plain+"B"),"An unstable analysed circuit is labelled B");
        ItemStack before=new ItemStack(Content.item("calculator")),after=before.copy();((CalculatorItem)after.getItem()).storage(after).receiveEnergy(100,false);
        check.accept(!after.getItem().shouldCauseReequipAnimation(before,after,false)&&after.getItem().shouldCauseReequipAnimation(before,after,true),"Charging a held calculator does not replay the equip animation");
        check.accept(level.getServer().getAdvancements().get(Content.id("flawless"))!=null,"The Flawless Calculator advancement loads");
    }
    private static void sides(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        level.setBlockAndUpdate(pos,Content.block("reinforced_furnace").defaultBlockState());var m=(MachineBlockEntity)level.getBlockEntity(pos);
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"[Sides]"));player.setPos(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        Runnable tick=()->MachineBlockEntity.tick(level,pos,level.getBlockState(pos),m);
        int east=20+Direction.EAST.get3DDataValue();m.action(player,east);m.action(player,east);tick.run();
        var state=level.getBlockState(pos);
        check.accept(state.getValue(SidedMachineBlock.output(Direction.EAST))&&!state.getValue(SidedMachineBlock.output(Direction.WEST))&&!state.getValue(MachineBlock.ACTIVE),"A side set to output shows on the block");
        check.accept(state.rotate(level,pos,Rotation.CLOCKWISE_90).getValue(SidedMachineBlock.output(Direction.SOUTH)),"Shown outputs turn with the block");
        m.action(player,east);m.energy.receiveEnergy(5000,false);m.inventory.setStackInSlot(0,new ItemStack(Items.RAW_IRON));tick.run();tick.run();
        check.accept(level.getBlockState(pos).getValue(MachineBlock.ACTIVE)&&!level.getBlockState(pos).getValue(SidedMachineBlock.output(Direction.EAST))&&level.getBlockEntity(pos)==m,"A running furnace shows it and keeps its contents");
        m.inventory.setStackInSlot(0,ItemStack.EMPTY);tick.run();tick.run();
        check.accept(!level.getBlockState(pos).getValue(MachineBlock.ACTIVE),"An idle furnace stops showing it");
        m.suppressDrops=true;clear(level,pos);
    }
    private static void plug(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        level.setBlockAndUpdate(pos,Content.block("calculator_plug").defaultBlockState());var player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"[Plug]"));
        player.setPos(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        var held=new ItemStack(Content.item("circuit_board_0"),2);player.setItemInHand(InteractionHand.MAIN_HAND,held);var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        for(int i=0;i<2;i++)level.getBlockState(pos).useItemOn(held,level,player,InteractionHand.MAIN_HAND,hit);
        var machine=(MachineBlockEntity)level.getBlockEntity(pos);
        check.accept(machine.inventory.getStackInSlot(0).getCount()==1&&held.getCount()==1,"Using a circuit on a Calculator Plug inserts exactly one");
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);machine.suppressDrops=true;clear(level,pos);
    }
    private static void extractor(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        level.setBlockAndUpdate(pos,Content.block("starch_extractor").defaultBlockState());var player=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"[Fill]"));player.setPos(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        var menu=CalculatorMenu.forMachine(1,player.getInventory(),(MachineBlockEntity)level.getBlockEntity(pos));
        check.accept(Arrays.equals(RecipeTransfer.range(menu,"starch_extractor"),new int[]{1,1}),"Recipe fill leaves an extractor's fuel slot alone");
        clear(level,pos);
    }
    private static void plants(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        level.setBlockAndUpdate(pos.below(),Blocks.FARMLAND.defaultBlockState());
        level.setBlockAndUpdate(pos,Blocks.TORCHFLOWER.defaultBlockState());
        check.accept(FoundationsPlants.canHarvest(level,pos)&&FoundationsPlants.harvest(level,pos).stream().anyMatch(s->s.is(Items.TORCHFLOWER))&&level.isEmptyBlock(pos),"Greenhouses harvest grown torchflowers");
        var pitcher=Blocks.PITCHER_CROP.defaultBlockState().setValue(PitcherCropBlock.AGE,4);level.setBlock(pos,pitcher,2);level.setBlock(pos.above(),pitcher.setValue(PitcherCropBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),2);
        check.accept(FoundationsPlants.canHarvest(level,pos)&&!FoundationsPlants.canHarvest(level,pos.above())&&FoundationsPlants.harvest(level,pos).stream().anyMatch(s->s.is(Items.PITCHER_PLANT))&&level.isEmptyBlock(pos)&&level.isEmptyBlock(pos.above()),"Greenhouses harvest both halves of a pitcher plant");
        level.setBlockAndUpdate(pos.below(),Blocks.DIRT.defaultBlockState());level.setBlockAndUpdate(pos,Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE,3));
        check.accept(FoundationsPlants.harvest(level,pos).stream().anyMatch(s->s.is(Items.SWEET_BERRIES))&&level.getBlockState(pos).is(Blocks.SWEET_BERRY_BUSH)&&!FoundationsPlants.canHarvest(level,pos),"Greenhouses pick berry bushes without removing them");
        clear(level,pos);clear(level,pos.below());
    }
    private static void transactions(ServerLevel level,BlockPos pos,BiConsumer<Boolean,String> check){
        level.setBlockAndUpdate(pos,Content.block("reinforced_chest").defaultBlockState());var machine=(MachineBlockEntity)level.getBlockEntity(pos);var board=new ItemStack(Items.DIAMOND);
        var up=level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK,pos,Direction.UP);var north=level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK,pos,Direction.NORTH);
        var item=net.neoforged.neoforge.transfer.item.ItemResource.of(board);int a,b;
        try(var tx=net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()){a=up.insert(item,1,tx);b=north.insert(item,1,tx);}
        long left=0;for(int i=0;i<up.size();i++)left+=up.getAmountAsLong(i);
        check.accept(a==1&&b==1&&left==0,"An aborted transaction through two faces leaves nothing behind, got "+a+","+b+","+left);
        try(var tx=net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()){up.insert(item,1,tx);try(var inner=net.neoforged.neoforge.transfer.transaction.Transaction.open(tx)){north.insert(item,1,inner);}tx.commit();}
        left=0;for(int i=0;i<up.size();i++)left+=up.getAmountAsLong(i);check.accept(left==1,"A committed transaction keeps only its committed part, got "+left);
        machine.suppressDrops=true;clear(level,pos);
    }
    private static void snapshots(ServerLevel level,BiConsumer<Boolean,String> check){
        var recipes=List.copyOf(level.getServer().getRecipeManager().getRecipes()).subList(0,64);var access=level.registryAccess();
        var sent=com.foundations.calculator.network.RecipeSnapshotPayload.of(access,1,0,1,recipes);var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),access,net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        com.foundations.calculator.network.RecipeSnapshotPayload.CODEC.encode(buf,sent);var got=com.foundations.calculator.network.RecipeSnapshotPayload.CODEC.decode(buf).recipes(access);
        check.accept(got.stream().map(r->r.id()).toList().equals(recipes.stream().map(r->r.id()).toList()),"Recipe snapshots survive the network");
        var unread=new com.foundations.calculator.network.RecipeSnapshotPayload(1,0,1,1,new byte[]{1,2,3});buf.clear();com.foundations.calculator.network.RecipeSnapshotPayload.CODEC.encode(buf,unread);
        com.foundations.calculator.network.RecipeSnapshotPayload.CODEC.decode(buf);check.accept(true,"Reading a snapshot off the network never decodes its recipes");
    }
    private static void clear(ServerLevel level,BlockPos pos){level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());}
    private PortedFeatureAssertions(){}
}
