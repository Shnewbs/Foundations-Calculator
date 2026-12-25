package com.foundations.calculator.client;

import com.foundations.calculator.content.FabricationProgram;
import com.foundations.calculator.menu.CalculatorMenu;
import com.foundations.calculator.core.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.foundations.calculator.core.ClientConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class CalculatorScreen extends AbstractContainerScreen<CalculatorMenu>{
    private boolean sidesOpen;
    private boolean draggingOutputs;
    private final java.util.Map<Integer,Button> controls=new java.util.HashMap<>();
    public CalculatorScreen(CalculatorMenu menu,Inventory inv,Component title){super(menu,inv,title,232,238);inventoryLabelX=35;inventoryLabelY=145;titleLabelX=12;titleLabelY=22;}
    protected void init(){super.init();controls.clear();
        if(menu.machine==null){if(menu.kind.equals("dynamic_module")){button(0,"Basic",12,126,66);button(1,"Scientific",82,126,66);button(2,"Atomic",152,126,68);}else button(0,"Calculate",142,97,76);return;}
        if(menu.machine.usesEnergy() && CalculatorConfig.flag("power.diagnostics.enabled",true)){
            int width=font.width("Power")+12;
            Button power=Button.builder(Component.literal("Power"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,27))
                    .bounds(leftPos+imageWidth-12-width,topPos+4,width,13).build();
            controls.put(27,power);addRenderableWidget(power);
        }
        button(26,"R: A",185,99,35);
        if(menu.kind.equals(FabricationProgram.KIND)){
            button(FabricationProgram.PREVIOUS,"<",120,19,11,12);button(FabricationProgram.AUTOMATIC,"Automatic",132,19,76,12);button(FabricationProgram.NEXT,">",209,19,11,12);
            button(FabricationProgram.MAKE,"Make",54,32,46,11);button(FabricationProgram.TOGGLE_REPEAT,"Repeat",101,32,54,11);updateFabrication();
        }
        if(menu.kind.endsWith("greenhouse")){
            button(10,"Pause / Resume",12,126,84);
            if(!menu.kind.equals("flawless_greenhouse")){button(11,"Build",100,126,52);button(12,"Demolish",156,126,64);}
        }else if(menu.kind.equals("weather_controller")){button(10,"Mode",12,126,100);button(11,"Target",116,126,104);}
        else if(menu.kind.equals("magnetic_flux")){button(10,"Blacklist",12,126,100);button(11,"Components",116,126,104);}
        else if(menu.machine.usesEnergy()){
            for(int side=0;side<6;side++)button(20+side,"",12+side*29,126,27);
            Button toggle=Button.builder(Component.literal("Sides"),b->{sidesOpen=!sidesOpen;updateSides();}).bounds(leftPos+185,topPos+126,35,16).build();
            controls.put(100,toggle);addRenderableWidget(toggle);updateSides();
        }
    }
    private void updateSides(){for(int i=20;i<26;i++)if(controls.containsKey(i))controls.get(i).setVisible(sidesOpen);if(controls.containsKey(100))controls.get(100).setMessage(Component.literal(sidesOpen?"Back":"Sides"));}
    private void updateFabrication(){
        var machine=menu.machine;var choice=FabricationProgram.selected(machine);boolean chosen=choice.isPresent();
        String name=chosen?choice.get().value().outputs().getFirst().stack().getHoverName().getString():FabricationProgram.selection(machine).isEmpty()?"Automatic":"Unavailable";
        controls.get(FabricationProgram.AUTOMATIC).setMessage(Component.literal(font.width(name)<=70?name:font.plainSubstrByWidth(name,64)+"…"));
        int queued=FabricationProgram.queued(machine);boolean repeat=FabricationProgram.repeating(machine);
        controls.get(FabricationProgram.MAKE).setMessage(Component.literal(queued>0?"Make "+queued:"Make"));controls.get(FabricationProgram.MAKE).active=chosen&&!repeat;
        controls.get(FabricationProgram.TOGGLE_REPEAT).setMessage(Component.literal(repeat?"Repeat ✔":"Repeat"));controls.get(FabricationProgram.TOGGLE_REPEAT).active=chosen;
    }
    private void fabricationTooltip(GuiGraphicsExtractor g,int x,int y){
        String text="";
        if(controls.get(FabricationProgram.AUTOMATIC).isMouseOver(x,y)){
            var choice=FabricationProgram.selected(menu.machine);
            if(choice.isEmpty())text="Automatic: builds whatever the circuits in these slots match first. Use the arrows to choose an output instead.";
            else{
                var need=new StringBuilder(choice.get().value().outputs().getFirst().stack().getHoverName().getString()).append(" needs:");
                for(var i:choice.get().value().inputs())if(i.ingredient().items().findFirst().isPresent())need.append("\n").append(i.count()).append("× ").append(new net.minecraft.world.item.ItemStack(i.ingredient().items().findFirst().orElseThrow()).getHoverName().getString()).append(i.circuitState()==2?" (stable)":i.circuitState()==1?" (analysed)":"");
                text=need.append("\nClick for automatic.").toString();
            }
        }else if(controls.get(FabricationProgram.MAKE).isMouseOver(x,y))text="Build one, using these slots and every Storage Chamber connected to this machine.";
        else if(controls.get(FabricationProgram.TOGGLE_REPEAT).isMouseOver(x,y))text="Keep building while circuits, power and output space last.";
        if(text.isEmpty())return;
        var lines=new java.util.ArrayList<net.minecraft.util.FormattedCharSequence>();for(String line:text.split("\n"))lines.addAll(font.split(Component.literal(line),210));
        g.setTooltipForNextFrame(font,lines,x,y);
    }
    private void button(int id,String label,int x,int y,int w,int h){Button b=Button.builder(Component.literal(label),v->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id)).bounds(leftPos+x,topPos+y,w,h).build();controls.put(id,b);addRenderableWidget(b);}
    private void button(int id,String label,int x,int y,int w){Button b=Button.builder(Component.literal(label),v->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id)).bounds(leftPos+x,topPos+y,w,id==0?20:16).build();controls.put(id,b);addRenderableWidget(b);}
    protected void containerTick(){super.containerTick();
        if(menu.kind.equals("weather_controller")){controls.get(10).setMessage(Component.literal(new String[]{"Time","Rain","Thunder"}[Math.floorMod(menu.state(13),3)]));controls.get(11).setMessage(Component.literal(menu.state(13)==0?(menu.state(14)==0?"Day":"Night"):(menu.state(14)==0?"Off":"On")));}
        if(menu.kind.equals("magnetic_flux")){controls.get(10).setMessage(Component.literal(menu.state(16)==0?"Blacklist":"Whitelist"));controls.get(11).setMessage(Component.literal(menu.state(17)==0?"Components":"Item / tags"));}
        if(controls.containsKey(26))controls.get(26).setMessage(Component.literal(new String[]{"R: A","R: +","R: −","R: ×"}[Math.floorMod(menu.state(27),4)]));
        for(int side=0;side<6;side++)if(controls.containsKey(20+side))controls.get(20+side).setMessage(Component.literal(new String[]{"D","U","N","S","W","E"}[side]+new String[]{"A","←","→","×"}[Math.floorMod(menu.state(18+side),4)]));
        if(controls.containsKey(FabricationProgram.MAKE))updateFabrication();
        if(menu.kind.endsWith("greenhouse"))controls.get(10).setMessage(Component.literal(menu.state(15)==0?"Pause":"Resume"));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){
        g.fill(leftPos-1,topPos-1,leftPos+imageWidth+1,topPos+imageHeight+1,ClientConfig.color(ClientConfig.ACCENT,0x47acb9));
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,ClientConfig.color(ClientConfig.BACKGROUND,0x18242d));
        g.fill(leftPos+4,topPos+4,leftPos+imageWidth-4,topPos+17,ClientConfig.color(ClientConfig.PANEL,0x30424e));
        g.text(font,"FOUNDATIONS CALCULATOR",leftPos+12,topPos+7,ClientConfig.color(ClientConfig.TEXT,0xa5e6ec),false);
        for(var slot:menu.slots)if(slot.isActive()){
            int sx=leftPos+slot.x,sy=topPos+slot.y;g.fill(sx-1,sy-1,sx+17,sy+17,0xff728896);g.fill(sx,sy,sx+16,sy+16,ClientConfig.color(ClientConfig.SLOT,0x101820));
        }
        if(menu.maxOutputRow()>0){
            int track=topPos+45,thumb=track+(int)Math.round(28.0*menu.outputRow()/menu.maxOutputRow());
            g.fill(leftPos+217,track,leftPos+224,track+36,ClientConfig.color(ClientConfig.SLOT,0x101820));
            g.fill(leftPos+217,thumb,leftPos+224,thumb+8,ClientConfig.color(ClientConfig.ACCENT,0x47acb9));
        }
        String inputLabel=menu.kind.equals("module_workstation")?"Modules":MachineProfiles.storage(menu.kind)?"Discharge":"Inputs";
        if(menu.inputs>0)g.text(font,inputLabel,leftPos+16,topPos+34,ClientConfig.color(ClientConfig.MUTED,0xa9bbc8),false);
        if(menu.machine==null||menu.machine.hasOutputs())g.text(font,"Outputs",leftPos+160,topPos+34,ClientConfig.color(ClientConfig.MUTED,0xa9bbc8),false);
        if(menu.machine!=null&&menu.machine.hasBatterySlot()&&!menu.kind.endsWith("greenhouse")){
            String label=menu.kind.equals("module_workstation")||menu.kind.equals("docking_station")?"Calculator":menu.kind.endsWith("_processor")||menu.kind.equals("stone_assimilator")?"Module":menu.machine.chargesItems()?"Charge":"Power";
            g.text(font,label,leftPos+12,topPos+87,ClientConfig.color(ClientConfig.MUTED,0xa9bbc8),false);
            if(menu.machine.supportsUpgrades())g.text(font,"Upgrades",leftPos+88,topPos+87,ClientConfig.color(ClientConfig.MUTED,0xa9bbc8),false);
        }
        g.fill(leftPos+16,topPos+82,leftPos+214,topPos+84,ClientConfig.color(ClientConfig.SLOT,0x101820));
        g.fill(leftPos+16,topPos+82,leftPos+16+(int)(198*Math.min(1,menu.progress())),topPos+84,ClientConfig.color(ClientConfig.PROGRESS,0x45cbd3));
        if(menu.machine==null||menu.machine.usesEnergy()||menu.kind.endsWith("_processor"))g.text(font,menu.kind.endsWith("_processor")?String.format("Stored: %,d points",menu.points()):EnergyDisplay.formatPreferred(menu.energyLong(),menu.capacityLong()),leftPos+16,topPos+118,ClientConfig.color(ClientConfig.TEXT,0x7ee3ce),false);
        if(!menu.kind.endsWith("greenhouse")&&!sidesOpen){
            int statusY=statusY();
            String status=statusText();
            int maxWidth=controls.containsKey(100)?168:208;
            g.text(font,font.plainSubstrByWidth(status,maxWidth),leftPos+12,topPos+statusY,statusColor(),false);
        }
    }
    private int statusY(){return menu.kind.endsWith("greenhouse")?85:menu.kind.equals("weather_controller")?64:menu.kind.equals("dynamic_module")||menu.kind.equals("magnetic_flux")?88:130;}
    private String statusText(){
        if(menu.status()==MachineStatus.NEED_POWER&&menu.requiredEnergy()>0)return String.format("Needs %,d FE",menu.requiredEnergy());
        if(menu.status()==MachineStatus.RUNNING&&menu.progress()>0)return "Processing · "+(int)(Math.clamp(menu.progress(),0,1)*100)+"%";
        return menu.status().label;
    }
    private int statusColor(){return switch(menu.status()){case NEED_POWER,NO_RECIPE,OUTPUT_BLOCKED,INCOMPLETE,NEED_FUEL,NEED_INPUT,NEED_CIRCUITS,NEED_FEED,NEED_REDSTONE->0xffffc66b;default->ClientConfig.color(ClientConfig.MUTED,0xa9bbc8);};}
    @Override protected void extractLabels(GuiGraphicsExtractor g){
        g.text(font,title,titleLabelX,titleLabelY,ClientConfig.color(ClientConfig.TEXT,0xedf4f8),false);
        if(menu.kind.endsWith("greenhouse")){
            String text=statusText()+" · CO₂ "+(((menu.state(11)&65535)|((menu.state(12)&65535)<<16))/1000)+"%";
            g.text(font,font.plainSubstrByWidth(text,208),12,85,statusColor(),false);
        }
        g.text(font,playerInventoryTitle,inventoryLabelX,inventoryLabelY,ClientConfig.color(ClientConfig.MUTED,0xb4c6cf),false);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        int x=g.mouseX(),y=g.mouseY();super.extractRenderState(g);
        if(!sidesOpen&&x>=leftPos+12&&x<=leftPos+220&&y>=topPos+statusY()&&y<=topPos+statusY()+10){
            String detail=menu.status().label+(menu.requiredEnergy()>0?String.format(" — requires %,d FE",menu.requiredEnergy()):"");
            if(!isOverControl(x,y))g.setTooltipForNextFrame(font,font.split(Component.literal(detail),210),x,y);
        }
        if(controls.containsKey(FabricationProgram.MAKE))fabricationTooltip(g,x,y);
        if(controls.containsKey(27)&&controls.get(27).isMouseOver(x,y))g.setTooltipForNextFrame(font,font.split(Component.literal("Server power report in chat: sides, limits and blocked transfers. Closes this screen."),210),x,y);
        if(controls.containsKey(26)&&controls.get(26).isMouseOver(x,y))g.setTooltipForNextFrame(font,Component.literal(new String[]{"Redstone: always active","Redstone: signal required","Redstone: signal disables","Redstone: paused"}[Math.floorMod(menu.state(27),4)]),x,y);
        if(sidesOpen&&x>=leftPos+12&&x<leftPos+186&&y>=topPos+126&&y<topPos+142)g.setTooltipForNextFrame(font,font.split(Component.literal("A: automatic machine role; ←: input; →: output; ×: disabled"),210),x,y);
        var hovered=getHoveredSlot();
        if(ClientConfig.flag(ClientConfig.SLOT_HINTS)&&hovered!=null&&hovered.slot().isActive()&&hovered.slot().getItem().isEmpty()&&hovered.slot().index<25){
            String help=slotHint(hovered.slot().index);if(!help.isEmpty())g.setTooltipForNextFrame(font,font.split(Component.literal(help),210),x,y);
        }
    }
    private boolean outputTrack(double x,double y){return menu.maxOutputRow()>0&&x>=leftPos+216&&x<leftPos+226&&y>=topPos+44&&y<topPos+82;}
    private void outputRow(int row){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1000+Math.clamp(row,0,menu.maxOutputRow()));}
    private void dragOutputs(double y){outputRow((int)Math.round((y-topPos-49)*menu.maxOutputRow()/28.0));}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(menu.maxOutputRow()>0&&x>=leftPos+159&&x<leftPos+226&&y>=topPos+44&&y<topPos+82){if(dy!=0)outputRow(menu.outputRow()-(dy>0?1:-1));return true;}
        return super.mouseScrolled(x,y,dx,dy);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){if(event.button()==0&&outputTrack(event.x(),event.y())){draggingOutputs=true;dragOutputs(event.y());return true;}return super.mouseClicked(event,doubleClick);}
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){if(draggingOutputs&&event.button()==0){dragOutputs(event.y());return true;}return super.mouseDragged(event,dx,dy);}
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){if(event.button()==0)draggingOutputs=false;return super.mouseReleased(event);}
    private boolean isOverControl(int x,int y){for(Button b:controls.values())if(b.isVisible()&&b.isMouseOver(x,y))return true;return false;}
    private String slotHint(int slot){
        if(slot==0){String circuit=switch(menu.kind){
            case "processing_chamber"->"Dirty or damaged circuits. Default cycle: 1,000 FE, 25 seconds.";
            case "restoration_chamber"->"Dirty circuits. Default cycle: 1,000 FE, 50 seconds.";
            case "reassembly_chamber"->"Damaged circuits. Default cycle: 1,000 FE, 50 seconds.";
            case "analysing_chamber"->"Clean circuit boards that have not been analysed yet.";
            case "extraction_chamber"->"Dirt or cobblestone; this chamber produces raw circuits.";
            default->"";
        };if(!circuit.isEmpty())return circuit;}
        if(slot==20&&menu.machine!=null){
            if(menu.kind.equals("module_workstation"))return "Insert a Flawless Calculator; shift-click also works.";
            if(menu.kind.equals("docking_station"))return "Install a calculator to select its recipes. Use its stored FE or connect an external power source.";
            if(menu.kind.endsWith("_processor")||menu.kind.equals("stone_assimilator"))return "Insert a health, hunger or nutrition module.";
            return menu.machine.chargesItems()?"Charge a calculator or energy item here.":"Power: redstone (1,000 FE), coal/charcoal (500 FE), their blocks, or a charged energy item.";
        }
        if(MachineProfiles.storage(menu.kind)&&slot==0)return "Discharge: redstone (1,000 FE), coal/charcoal (500 FE), their blocks, or a charged energy item.";
        if(slot>=21&&slot<25&&menu.machine!=null&&menu.machine.supportsUpgrades())return "Upgrade slot: Speed shortens processing time but uses more FE; Energy lowers FE per cycle; Transfer exports output items; Void discards blocked output, or the two common rewards in an Analysing Chamber.";
        if(menu.kind.endsWith("greenhouse")&&slot<14){if(!menu.kind.equals("flawless_greenhouse")&&slot<4)return new String[]{"Building material: logs","Building material: wooden stairs","Building material: glass","Building material: planks"}[slot];return "Seeds supported by this greenhouse tier.";}
        if(menu.kind.endsWith("extractor")&&slot<2)return slot==0?"Furnace fuel, such as coal.":"Extractor ingredient: starch food, redstone, or glowstone for this machine.";
        return "";
    }
}
