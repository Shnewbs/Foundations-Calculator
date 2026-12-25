package com.foundations.calculator.client;

import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import com.foundations.calculator.FoundationsCalculator;
import com.foundations.calculator.content.*;
import com.foundations.calculator.menu.CalculatorMenu;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Opt-in native client regressions, excluded from release JARs. */
@EventBusSubscriber(modid=FoundationsCalculator.ID,value=Dist.CLIENT)
public final class PortClientSmoke {
    private static boolean started;private static int ticks;private static final AtomicInteger captures=new AtomicInteger();
    private static final BlockPos ORIGIN=new BlockPos(0,64,0);
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static void capture(Minecraft mc,String file){Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image->{
        try{Path path=Path.of("../validation/port-client/screenshots",file);Files.createDirectories(path.getParent());image.writeToFile(path);captures.incrementAndGet();}
        catch(Exception e){throw new IllegalStateException(e);}finally{image.close();}
    });}
    private static void overlays(Minecraft mc){
        var machine=(MachineBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(-3,0,-3));
        require(machine!=null,"World chamber must exist before render checks");
        var renderer=(MachineRenderer)(Object)mc.getBlockEntityRenderDispatcher().getRenderer(machine);
        var calls=new AtomicInteger();var expectedOutline=new AtomicInteger();
        var collector=(net.minecraft.client.renderer.SubmitNodeCollector)java.lang.reflect.Proxy.newProxyInstance(PortClientSmoke.class.getClassLoader(),new Class<?>[]{net.minecraft.client.renderer.SubmitNodeCollector.class},(proxy,method,args)->{
            if(method.getName().equals("order"))return proxy;
            if(method.getName().equals("submitModelPart")||method.getName().equals("submitModel")){
                int overlay=(Integer)args[method.getName().equals("submitModelPart")?4:5];
                require(overlay==net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,"World model must use NO_OVERLAY rather than the red hurt texture");if(method.getName().equals("submitModelPart")){require((Integer)args[6]==-1,"Model parts retain neutral white vertex color, never zero/black");require((Integer)args[7]==expectedOutline.get(),"Model part outline matches the actual request");}
                else require((Integer)args[6]==expectedOutline.get(),"Chest outline matches the actual request");calls.incrementAndGet();
            }return null;
        });
        var state=new MachineRenderer.State();state.kind="extraction_chamber";state.blockPos=machine.getBlockPos();state.lightCoords=15728880;
        renderer.submit(state,new com.mojang.blaze3d.vertex.PoseStack(),collector,new net.minecraft.client.renderer.state.level.CameraRenderState());
        state.kind="reinforced_chest";renderer.submit(state,new com.mojang.blaze3d.vertex.PoseStack(),collector,new net.minecraft.client.renderer.state.level.CameraRenderState());
        require(calls.get()>=3,"Both chamber frame and mechanism must be checked");
        expectedOutline.set(0xff123456);state.kind="extraction_chamber";
        renderer.submitGeometry(state,new com.mojang.blaze3d.vertex.PoseStack(),collector,15728880,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,expectedOutline.get());
        state.kind="reinforced_chest";renderer.submitGeometry(state,new com.mojang.blaze3d.vertex.PoseStack(),collector,15728880,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,expectedOutline.get());
        System.out.println("FOUNDATIONS_PORT_RENDER_OVERLAYS_PASSED");
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("foundations.portClientSmoke"))return;var mc=Minecraft.getInstance();var screen=mc.gui.screen();
        if(!started&&screen!=null&&screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen")){mc.gui.setScreen(new TitleScreen());return;}
        if(!started&&screen instanceof TitleScreen){started=true;mc.createWorldOpenFlows().openWorld("FoundationsPortClient",()->{throw new IllegalStateException("Native smoke world refused to open");});return;}
        if(mc.level==null||mc.player==null)return;ticks++;
        if(ticks==20)mc.getSingleplayerServer().execute(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var level=player.level();player.setGameMode(GameType.CREATIVE);com.foundations.calculator.core.PlatformWorld.setDayTime(level,6000);
            for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)level.setBlockAndUpdate(ORIGIN.offset(x,-1,z),Blocks.STONE.defaultBlockState());
            int i=0;for(String kind:java.util.List.of("extraction_chamber","precision_chamber","research_chamber","reinforced_chest"))level.setBlockAndUpdate(ORIGIN.offset(-3+2*i++,0,-3),Content.block(kind).defaultBlockState());
            var m=(MachineBlockEntity)level.getBlockEntity(ORIGIN.offset(-3,0,-3));m.outputBuffer.set(6,new ItemStack(Items.DIAMOND,7));
            player.teleportTo(.5,66,4.5);player.setYRot(180);player.setXRot(15);
        });
        if(ticks==100){
            mc.player.setYRot(180);mc.player.setXRot(15);mc.gui.setScreen(null);
            for(var entry:Content.ITEMS_BY_ID.entrySet()){
                String name=new ItemStack(entry.getValue().get()).getHoverName().getString();
                require(!name.startsWith("item.foundations_calculator.")&&!name.startsWith("block.foundations_calculator."),"Untranslated registered item "+entry.getKey()+": "+name);
            }
            require(new ItemStack(Content.item("research_chamber")).getHoverName().getString().equals("Research Chamber"),"Research Chamber must use its translated block name");
            System.out.println("FOUNDATIONS_PORT_ITEM_NAMES_PASSED items="+Content.ITEMS_BY_ID.size());overlays(mc);
        }
        if(ticks==120)capture(mc,"01-native-chamber-colors.png");
        if(ticks==140)mc.getSingleplayerServer().execute(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var m=(MachineBlockEntity)player.level().getBlockEntity(ORIGIN.offset(-3,0,-3));player.teleportTo(-2.5,64,-1.5);
            player.openMenu(m,buf->{buf.writeBoolean(true);buf.writeBlockPos(m.getBlockPos());});
        });
        if(ticks==180){require(mc.player.containerMenu instanceof CalculatorMenu,"Native machine menu opens");var menu=(CalculatorMenu)mc.player.containerMenu;mc.gameMode.handleInventoryButtonClick(menu.containerId,1001);}
        if(ticks==210){var menu=(CalculatorMenu)mc.player.containerMenu;require(menu.outputRow()==1&&menu.slots.get(17).getItem().is(Items.DIAMOND),"Native overflow page synchronizes its actual item");capture(mc,"02-native-output-page.png");System.out.println("FOUNDATIONS_PORT_OUTPUT_MENU_PASSED");}
        // Every remaining screen class: each has its own extraction and synchronization code.
        if(ticks==230){mc.player.closeContainer();mc.gui.setScreen(new GuideScreen());}
        if(ticks==260){require(mc.gui.screen() instanceof GuideScreen,"Field Guide stays open");capture(mc,"03-field-guide.png");}
        if(ticks==270)mc.gui.setScreen(new ResearchScreen(null));
        if(ticks==290){require(mc.gui.screen() instanceof ResearchScreen,"Research screen stays open");capture(mc,"04-research.png");}
        if(ticks==300){mc.gui.setScreen(null);mc.getSingleplayerServer().execute(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var chest=(MachineBlockEntity)player.level().getBlockEntity(ORIGIN.offset(3,0,-3));
            chest.bulk.insertItem(0,new ItemStack(Items.DIAMOND,64),false);player.teleportTo(3.5,64,-1.5);player.openMenu(chest,buf->{buf.writeBoolean(true);buf.writeBlockPos(chest.getBlockPos());});
        });}
        if(ticks==330){require(mc.gui.screen() instanceof BulkStorageScreen&&mc.player.containerMenu.slots.get(0).getItem().is(Items.DIAMOND),"Bulk storage opens with its contents");
            require(((MachineBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(3,0,-3))).lid>0,"The chest lid opens for clients");capture(mc,"05-bulk-storage.png");}
        if(ticks==340){mc.player.closeContainer();hold(mc,"smelting_module");}
        if(ticks==360)mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND);
        if(ticks==385){require(mc.gui.screen() instanceof SmeltingModuleScreen,"Held smelting module opens through the use packet");capture(mc,"06-smelting-module.png");}
        if(ticks==395){mc.player.closeContainer();hold(mc,"scientific_calculator");}
        if(ticks==415)mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND);
        if(ticks==440){require(mc.gui.screen() instanceof CalculatorScreen&&((CalculatorMenu)mc.player.containerMenu).kind.equals("scientific_calculator"),"Held calculator opens with its synchronized mode");capture(mc,"07-portable-calculator.png");}
        if(ticks==450){mc.player.closeContainer();mc.getSingleplayerServer().execute(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var level=player.level();BlockPos at=ORIGIN.offset(5,0,-3);
            level.setBlockAndUpdate(at,Content.block("fabrication_chamber").defaultBlockState());level.setBlockAndUpdate(at.east(),Content.block("storage_chamber").defaultBlockState());
            var m=(MachineBlockEntity)level.getBlockEntity(at);var storage=(MachineBlockEntity)level.getBlockEntity(at.east());
            for(int variant=0;variant<3;variant++){var board=new ItemStack(Content.item("circuit_board_"+variant),32);var tag=com.foundations.calculator.core.CircuitData.tag(board);tag.putBoolean("Analysed",true);tag.putInt("Stable",0);UtilityItems.put(board,tag);storage.bulk.insertItem(variant,board,false);}
            m.energy.receive(50000,false);m.inventory.setStackInSlot(19,new ItemStack(Items.EMERALD,5));player.teleportTo(5.5,64,-1.5);
            for(int i=0;i<20&&!FabricationProgram.selected(m).map(r->r.value().outputs().getFirst().stack().is(Content.item("calculator"))).orElse(false);i++)m.action(player,FabricationProgram.NEXT);
        });}
        if(ticks==465)mc.getSingleplayerServer().execute(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var m=(MachineBlockEntity)player.level().getBlockEntity(ORIGIN.offset(5,0,-3));player.openMenu(m,buf->{buf.writeBoolean(true);buf.writeBlockPos(m.getBlockPos());});
        });
        if(ticks==480)mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,FabricationProgram.TOGGLE_REPEAT);
        if(ticks==520){
            require(mc.gui.screen() instanceof CalculatorScreen,"Fabrication Chamber opens");var menu=(CalculatorMenu)mc.player.containerMenu;
            require(FabricationProgram.selected(menu.machine).isPresent()&&FabricationProgram.repeating(menu.machine),"Fabrication choice and repeat reach the client");
            require(menu.progress()>0&&menu.machine.progress>0,"Fabrication runs from the connected Storage Chamber");
            require(menu.slots.get(19).getItem().is(Items.EMERALD),"Live machine updates keep an open menu's slots");
            capture(mc,"08-fabrication.png");System.out.println("FOUNDATIONS_PORT_SCREENS_PASSED");
        }
        // Facing, active and wall-mounted world models, seen from the front.
        if(ticks==530){mc.player.closeContainer();mc.getSingleplayerServer().execute(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var level=player.level();var south=net.minecraft.core.Direction.SOUTH;
            for(int x=-4;x<=4;x++)for(int y=0;y<=2;y++)level.setBlockAndUpdate(ORIGIN.offset(x,y,2),Blocks.STONE.defaultBlockState());
            int x=-4;for(String kind:java.util.List.of("dynamic_calculator","module_workstation","basic_greenhouse","co2_generator","atomic_multiplier","stone_assimilator","power_cube","calculator_plug","calculator_plug"))
                level.setBlockAndUpdate(ORIGIN.offset(x++,0,3),Content.block(kind).defaultBlockState().setValue(MachineBlock.FACING,south));
            ((MachineBlockEntity)level.getBlockEntity(ORIGIN.offset(4,0,3))).inventory.setStackInSlot(0,new ItemStack(Content.item("soil")));
            level.setBlockAndUpdate(ORIGIN.offset(-2,2,2),Content.block("power_cube").defaultBlockState());((MachineBlockEntity)level.getBlockEntity(ORIGIN.offset(-2,2,2))).energy.receive(20000,false);
            level.setBlockAndUpdate(ORIGIN.offset(-2,2,3),Content.block("calculator_screen_block").defaultBlockState().setValue(MachineBlock.FACING,south));
            for(int i=0;i<2;i++){var lamp=ORIGIN.offset(i*2,2,3);level.setBlockAndUpdate(lamp,Content.block("gas_lantern_off").defaultBlockState().setValue(MachineBlock.FACING,south).setValue(GasLanternBlock.WALL,true));if(i==1)((MachineBlockEntity)level.getBlockEntity(lamp)).burnTime=2000;}
            level.setBlockAndUpdate(ORIGIN.offset(-4,3,2),Content.block("lantern").defaultBlockState());level.setBlockAndUpdate(ORIGIN.offset(4,4,2),Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(ORIGIN.offset(4,3,2),Content.block("lantern").defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING,true));
            level.setBlockAndUpdate(ORIGIN.offset(4,2,3),Content.block("lantern").defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,south).setValue(GasLanternBlock.WALL,true));
            // The smallest working locator, with its beam switched on.
            com.foundations.calculator.core.ClientConfig.LOCATOR_BEAM.set(true);var core=ORIGIN.offset(-1,0,-7);
            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){if(dx!=0||dz!=0)level.setBlockAndUpdate(core.offset(dx,-1,dz),Content.block("stable_stone_normal").defaultBlockState());
                if(dx!=0||dz!=0)level.setBlockAndUpdate(core.offset(dx,0,dz),Content.block(Math.max(Math.abs(dx),Math.abs(dz))==2?"stable_stone_normal":"calculator_plug").defaultBlockState());
                if((dx!=0||dz!=0)&&level.getBlockEntity(core.offset(dx,0,dz)) instanceof MachineBlockEntity plug)plug.inventory.setStackInSlot(0,new ItemStack(Content.item("soil")));}
            level.setBlockAndUpdate(core,Content.block("calculator_locator").defaultBlockState());var module=new ItemStack(Content.item("locator_module"));var bound=new net.minecraft.nbt.CompoundTag();com.foundations.calculator.core.UuidTags.put(bound,"Owner",player.getUUID());UtilityItems.put(module,bound);
            ((MachineBlockEntity)level.getBlockEntity(core)).inventory.setStackInSlot(0,module);
            x=-4;for(String kind:java.util.List.of("stone_separator","algorithm_separator","reinforced_furnace","analysing_chamber","health_processor","hunger_processor","advanced_power_cube","stone_separator","reinforced_furnace")){
                var at=ORIGIN.offset(x++,1,3);level.setBlockAndUpdate(at,Content.block(kind).defaultBlockState().setValue(MachineBlock.FACING,south));var m=(MachineBlockEntity)level.getBlockEntity(at);
                if(x>4){m.energy.receiveEnergy(50000,false);m.inventory.setStackInSlot(0,new ItemStack(kind.equals("stone_separator")?Items.IRON_ORE:Items.RAW_IRON,64));m.program.putInt("Side"+net.minecraft.core.Direction.UP.get3DDataValue(),2);}
            }
            player.teleportTo(.5,64.5,8.5);
        });}
        if(ticks==540){mc.player.setYRot(180);mc.player.setXRot(8);mc.gui.setScreen(null);}
        if(ticks==600){
            require(mc.level.getBlockState(ORIGIN.offset(2,2,3)).getValue(MachineBlock.ACTIVE)&&mc.level.getBlockState(ORIGIN.offset(4,0,3)).getValue(MachineBlock.ACTIVE),"Lit lantern and stable plug reach the client");
            require(mc.level.getBlockState(ORIGIN.offset(-1,0,-7)).getValue(MachineBlock.ACTIVE),"The locator runs and shows its beam");
            capture(mc,"09-world-models.png");
        }
        if(ticks>=620&&captures.get()==9){System.out.println("FOUNDATIONS_PORT_CLIENT_PASSED");mc.stop();}
    }
    private static void hold(Minecraft mc,String item){mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Content.item(item))));}
    private PortClientSmoke(){}
}
