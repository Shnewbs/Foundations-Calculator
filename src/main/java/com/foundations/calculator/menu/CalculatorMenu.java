package com.foundations.calculator.menu;

import java.util.*;
import com.foundations.calculator.content.*;
import com.foundations.calculator.core.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.foundations.calculator.core.*;

public final class CalculatorMenu extends AbstractContainerMenu {
    public final BasicInventory handler;
    public final MachineBlockEntity machine;
    public final int inputs;
    public final String kind;
    private final Inventory playerInventory;
    private final ItemStack held;
    private final InteractionHand hand;
    private final int heldSlot;
    private final ContainerData data;
    private int outputRow;
    private long diagnosticTick=Long.MIN_VALUE;
    private MachineDiagnostics.Snapshot diagnostic;
    private MachineDiagnostics.Snapshot diagnostic(){
        long tick=playerInventory.player.level().getGameTime();
        if(diagnostic==null||diagnosticTick!=tick){diagnosticTick=tick;diagnostic=machine==null?MachineDiagnostics.portable(playerInventory.player.level(),handler,inputs,kind,held,playerInventory.player.getUUID()):MachineDiagnostics.machine(machine);}
        return diagnostic;
    }
    public static CalculatorMenu fromNetwork(int id,Inventory inv,FriendlyByteBuf buf){
        if(buf.readBoolean())return forMachine(id,inv,(MachineBlockEntity)inv.player.level().getBlockEntity(buf.readBlockPos()));
        return forModuleItem(id,inv,buf.readEnum(InteractionHand.class),buf.readUtf(128));
    }
    public static CalculatorMenu forMachine(int id,Inventory inv,MachineBlockEntity machine){return new CalculatorMenu(id,inv,machine,null,null);}
    public static CalculatorMenu forItem(int id,Inventory inv,InteractionHand hand){return new CalculatorMenu(id,inv,null,hand,null);}
    public static CalculatorMenu forModuleItem(int id,Inventory inv,InteractionHand hand,String kind){return new CalculatorMenu(id,inv,null,hand,kind);}
    private CalculatorMenu(int id,Inventory inv,MachineBlockEntity machine,InteractionHand hand,String selectedKind){
        super(Content.MENU.get(),id);this.machine=machine;this.hand=hand;playerInventory=inv;
        held=machine==null?inv.player.getItemInHand(hand):ItemStack.EMPTY;heldSlot=hand==InteractionHand.MAIN_HAND?inv.getSelectedSlot():40;
        handler=machine==null?new BasicInventory(25):machine.inventory;
        kind=machine==null?(selectedKind==null?Content.path(held):selectedKind):machine.kind();
        inputs=machine!=null?machine.inputCount():(kind.equals("dynamic_module")?7:kind.equals("flawless_calculator")?4:kind.equals("atomic_calculator")?3:2);
        BasicInventory outputView=scrollableOutputs()?(inv.player.level().isClientSide()?new BasicInventory(6):new PagedOutputHandler(machine.outputBuffer,this::outputRow)):handler;
        for(int i=0;i<25;i++){
            final int slot=i;
            int x,y;
            if(kind.equals("module_workstation")&&i<16){x=16+(i%8)*18;y=45+(i/8)*18;}
            else if(i<14){x=16+(i%7)*18;y=45+(i/7)*18;}
            else if(i<20){x=160+(i-14)%3*18;y=45+(i-14)/3*18;}
            else if(i==20){x=16;y=99;}
            else{x=88+(i-21)*18;y=99;}
            addSlot(new InventorySlot(scrollableOutputs()&&i>=14&&i<20?outputView:handler,scrollableOutputs()&&i>=14&&i<20?i-14:i,x,y,section(i)){
                public boolean isActive(){if(scrollableOutputs()&&slot>=14&&slot<20)return outputRow()*3+slot-14<outputSlots();return kind.equals("module_workstation")?slot<16||slot==20:slot<14?slot<inputs:slot<20?(machine==null||machine.hasOutputs()):slot==20?machine!=null&&machine.hasBatterySlot():machine!=null&&machine.supportsUpgrades();}
                public void setChanged(){super.setChanged();diagnosticTick=Long.MIN_VALUE;if(machine!=null){machine.setChanged();if(kind.equals("module_workstation"))ModuleWorkstation.changed(machine,slot);}}
                public boolean mayPickup(Player player){return isActive()&&super.mayPickup(player);}
                public boolean mayPlace(ItemStack s){
                    return isActive()&&handler.isItemValid(slot,s)&&((slot<inputs&&(slot<14||kind.equals("module_workstation")))||(slot>=20&&machine!=null))&&(!kind.equals("module_workstation")||slot==20||!handler.getStackInSlot(20).isEmpty());
                }
            });
        }
        for(int r=0;r<3;r++)for(int col=0;col<9;col++)addSlot(new Slot(inv,col+r*9+9,35+col*18,157+r*18,Slot.Section.INVENTORY));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,35+col*18,215,Slot.Section.HOTBAR));
        if(machine==null)HeldItemLock.install(this,inv,heldSlot);
        if(inv.player.level().isClientSide())data=new SimpleContainerData(42);
        else data=new ContainerData(){
            public int get(int i){
                if(i==40)return scrollableOutputs()?machine.outputBuffer.visible():6;
                if(i==41)return outputRow();
                if(i==27)return machine==null?0:machine.redstoneMode();
                if(i==24)return diagnostic().status().ordinal();
                if(i>=36&&i<40)return (int)((diagnostic().requiredEnergy()>>>((i-36)*16))&65535L);
                if(i==25)return (int)Math.min(Integer.MAX_VALUE,diagnostic().requiredEnergy())&65535;
                if(i==26)return (int)Math.min(Integer.MAX_VALUE,diagnostic().requiredEnergy())>>>16;
                if(i<4||i>=28&&i<36){
                    boolean stored=i<2||i>=28&&i<32;
                    long value=stored?storedEnergy():storedCapacity();
                    if(i>=28)return (int)((value>>>((i-(stored?28:32))*16))&65535L);
                    int bounded=(int)Math.min(Integer.MAX_VALUE,value);return (i&1)==0?bounded&65535:bounded>>>16;
                }
                int progress=machine==null?0:machine.progress,time=machine==null?1:machine.totalTicks,points=machine==null?0:machine.nutrient;
                if(i>=18&&machine!=null)return machine.program.getIntOr("Side"+(i-18),0);
                if(i>=10&&machine!=null){var s=machine.program;return switch(i){case 10->s.getIntOr("HouseState",0);case 11->s.getIntOr("Carbon",0)&65535;case 12->s.getIntOr("Carbon",0)>>>16;case 13->s.getIntOr("Mode",0);case 14->s.getBooleanOr("Target",false)?1:0;case 15->s.getBooleanOr("Paused",false)?1:0;case 16->s.getBooleanOr("Whitelist",false)?1:0;default->s.getBooleanOr("MatchTags",false)?1:0;};}
                return switch(i){case 4->progress&65535;case 5->progress>>>16;case 6->time&65535;case 7->time>>>16;case 8->points&65535;default->points>>>16;};
            }
            public void set(int i,int v){} public int getCount(){return 42;}
        };
        addDataSlots(data);
    }
    /** Groups slots for keyboard navigation and narration only; insertion rules stay in the slots themselves. */
    private Slot.Section section(int slot){return kind.equals("module_workstation")&&slot<16?Slot.Section.CONTAINER:slot<14?Slot.Section.INPUT:slot<20?Slot.Section.RESULT:slot==20?Slot.Section.FUEL:Slot.Section.EQUIPMENT;}
    private long storedEnergy(){return machine!=null&&kind.equals("calculator_screen_block")?machine.program.getLongOr("ScreenEnergy",0L):machine==null&&held.getItem() instanceof CalculatorItem c?c.energyLong(held):machine==null?0:machine.energy.stored();}
    private long storedCapacity(){return machine!=null&&kind.equals("calculator_screen_block")?machine.program.getLongOr("ScreenCapacity",0L):machine==null&&held.getItem() instanceof CalculatorItem c?c.maxEnergyLong(held):machine==null?0:machine.energy.capacity();}
    public boolean scrollableOutputs(){return machine!=null&&machine.outputBuffer!=null;}
    public int outputSlots(){return !scrollableOutputs()?6:playerInventory.player.level().isClientSide()?(data==null?6:Math.max(6,data.get(40))):machine.outputBuffer.visible();}
    public int maxOutputRow(){return Math.max(0,(outputSlots()+2)/3-2);}
    public int outputRow(){return playerInventory.player.level().isClientSide()?Math.clamp(data==null?0:data.get(41),0,maxOutputRow()):outputRow;}
    @Override public void broadcastChanges(){if(scrollableOutputs()&&!playerInventory.player.level().isClientSide())outputRow=Math.clamp(outputRow,0,maxOutputRow());super.broadcastChanges();}
    public MachineStatus status(){return MachineStatus.decode(data.get(24));}
    public long requiredEnergy(){return longWords(36);}
    public int state(int index){return data.get(index);}
    private long longWords(int start){long value=0;for(int i=0;i<4;i++)value|=((long)data.get(start+i)&65535L)<<(i*16);return value;}
    public long energyLong(){return longWords(28);}
    public long capacityLong(){return longWords(32);}
    public int energy(){return (int)Math.min(Integer.MAX_VALUE,energyLong());}
    public int capacity(){return (int)Math.min(Integer.MAX_VALUE,capacityLong());}
    public int points(){return (data.get(8)&65535)|((data.get(9)&65535)<<16);}
    public double progress(){int progress=(data.get(4)&65535)|((data.get(5)&65535)<<16),time=(data.get(6)&65535)|((data.get(7)&65535)<<16);return time<=0?0:(double)progress/time;}
    public boolean stillValid(Player player){
        if(machine!=null)return !machine.isRemoved()&&player.level()==machine.getLevel()&&player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()))<=64;
        return player.getItemInHand(hand)==held && (hand!=InteractionHand.MAIN_HAND||playerInventory.getSelectedSlot()==heldSlot);
    }
    private boolean locked(int slot){return machine==null&&slot>=25&&slot<slots.size()&&slots.get(slot).container==playerInventory&&slots.get(slot).getContainerSlot()==heldSlot;}
    public void clicked(int slot,int button,ContainerInput type,Player player){
        if(locked(slot)||machine==null&&type==ContainerInput.SWAP&&button==heldSlot)return;
        super.clicked(slot,button,type,player);
    }
    public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||locked(index))return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;
        ItemStack original=slot.getItem(),copy=original.copy();
        if(index<25){if(!moveItemStackTo(original,25,slots.size(),true))return ItemStack.EMPTY;}
        else if(!moveIntoMachine(original))return ItemStack.EMPTY;
        if(original.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();
        slot.onTake(player,original);return copy;
    }
    private boolean moveIntoMachine(ItemStack stack){
        if(machine==null)return moveItemStackTo(stack,0,inputs,false);
        if(kind.equals("module_workstation"))return Content.path(stack).equals("flawless_calculator")?moveItemStackTo(stack,20,21,false):moveItemStackTo(stack,0,inputs,false);
        if(Content.path(stack).endsWith("_upgrade")&&machine.supportsUpgrades())return moveItemStackTo(stack,21,25,false);
        if(MachineProfiles.storage(kind)){
            if(EnergyItems.fuelValue(stack)>0)return moveItemStackTo(stack,0,1,false);
            if(EnergyItems.canCharge(stack))return moveItemStackTo(stack,20,21,false);
            return EnergyItems.canDischarge(stack)&&moveItemStackTo(stack,0,1,false);
        }
        if(kind.endsWith("extractor")){
            if(MachineDiagnostics.recipeIngredient(playerInventory.player.level(),kind,stack))return moveItemStackTo(stack,1,2,false);
            if(PlatformFuel.isFuel(stack))return moveItemStackTo(stack,0,1,false);
        }
        if(machine.hasBatterySlot()&&(NutritionData.capacity(stack,"health")>0||NutritionData.capacity(stack,"hunger")>0))return moveItemStackTo(stack,20,21,false);
        if(MachineDiagnostics.recipeIngredient(playerInventory.player.level(),MachineDiagnostics.family(machine),stack))return moveItemStackTo(stack,0,inputs,false);
        if(machine.hasBatterySlot()&&handler.isItemValid(20,stack)&&moveItemStackTo(stack,20,21,false))return true;
        return moveItemStackTo(stack,0,inputs,false);
    }
    public boolean clickMenuButton(Player player,int button){
        if(player.level().isClientSide()||!stillValid(player)||!CalculatorConfig.machineEnabled(kind)||machine==null&&!CalculatorConfig.enabled(Content.path(held)))return false;
        if(button>=1000){
            if(!scrollableOutputs()||button>1016||!player.level().mayInteract(player,machine.getBlockPos()))return false;
            outputRow=Math.clamp(button-1000,0,maxOutputRow());
            broadcastFullState();return true;
        }
        if(machine!=null)return machine.action(player,button);
        if(kind.equals("dynamic_module"))return dynamicCalculation(player,button);
        if(button!=0)return false;
        if(!(held.getItem() instanceof CalculatorItem item))return false;
        String recipeKind=switch(kind){case "calculator"->"calculator";case "scientific_calculator"->"scientific";case "flawless_calculator"->"flawless";case "atomic_calculator"->"atomic";default->"none";};
        Level level=player.level();ProcessInput input=ProcessTransactions.input(handler,inputs);
        var match=RecipeIndex.firstMatch(level,recipeKind,player.getUUID(),input);
        if(match.isEmpty())return false;
        long cost=CalculatorConfig.energyLong(kind,RecipePolicies.energy(match.get(),1));
        if(item.energyLong(held)<cost)return false;
        ProcessRecipe recipe=match.get().value();int[] used=recipe.allocation(input);if(used==null)return false;
        BasicInventory copy=new BasicInventory(25);
        for(int i=0;i<25;i++)copy.setStackInSlot(i,handler.getStackInSlot(i).copy());
        List<ItemStack> results=ProcessTransactions.consume(copy,used,recipe,level);
        ProcessTransactions.flush(results,copy);if(!results.isEmpty())return false;
        item.longStorage(held).extract(cost,false);
        for(int i=0;i<25;i++)handler.setStackInSlot(i,copy.getStackInSlot(i));
        ResearchData.completed(level,player.getUUID(),recipeKind);
        broadcastChanges();return true;
    }
    private boolean dynamicCalculation(Player player,int lane){
        if(lane<0||lane>2||!(held.getItem() instanceof CalculatorItem item))return false;
        int start=lane==2?4:lane*2,count=lane==2?3:2;String family=new String[]{"calculator","scientific","atomic"}[lane];
        BasicInventory temp=new BasicInventory(25);for(int i=0;i<count;i++)temp.setStackInSlot(i,handler.getStackInSlot(start+i).copy());for(int i=14;i<20;i++)temp.setStackInSlot(i,handler.getStackInSlot(i).copy());
        var input=ProcessTransactions.input(temp,count);var found=RecipeIndex.firstMatch(player.level(),family,player.getUUID(),input);if(found.isEmpty())return false;
        var recipe=found.get().value();long cost=CalculatorConfig.energyLong(kind,RecipePolicies.energy(found.get(),1));if(item.energyLong(held)<cost)return false;
        var results=ProcessTransactions.consume(temp,recipe.allocation(input),recipe,player.level());ProcessTransactions.flush(results,temp);if(!results.isEmpty())return false;
        item.longStorage(held).extract(cost,false);for(int i=0;i<count;i++)handler.setStackInSlot(start+i,temp.getStackInSlot(i));for(int i=14;i<20;i++)handler.setStackInSlot(i,temp.getStackInSlot(i));ResearchData.completed(player.level(),player.getUUID(),family);broadcastChanges();return true;
    }
    public void removed(Player player){
        super.removed(player);
        if(machine==null&&!player.level().isClientSide()){
            for(int i=0;i<25;i++){
                ItemStack stack=handler.extractItem(i,Integer.MAX_VALUE,false);
                if(!stack.isEmpty()){if(!player.isAlive()||(player instanceof net.minecraft.server.level.ServerPlayer sp && sp.hasDisconnected()))player.drop(stack,false,net.minecraft.util.Prediction.SERVER_ONLY);else player.getInventory().placeItemBackInInventory(stack,net.minecraft.util.Prediction.SERVER_ONLY);}
            }
        }
    }
}
