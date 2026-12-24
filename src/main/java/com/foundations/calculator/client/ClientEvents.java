package com.foundations.calculator.client;

import com.foundations.calculator.FoundationsCalculator;
import com.foundations.calculator.content.Content;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid=FoundationsCalculator.ID,value=Dist.CLIENT)
public final class ClientEvents{
    @SubscribeEvent public static void guideResources(net.neoforged.neoforge.client.event.AddClientReloadListenersEvent e){e.addListener(Content.id("guide_resources"),new com.foundations.calculator.client.guide.GuideResources());}
    @SubscribeEvent public static void guides(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e){e.enqueueWork(com.foundations.calculator.client.guide.GuideValues::register);}
    @SubscribeEvent public static void config(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e){net.neoforged.fml.ModList.get().getModContainerById(FoundationsCalculator.ID).orElseThrow().registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,(container,parent)->new net.neoforged.neoforge.client.gui.ConfigurationScreen(container,parent));}
}
