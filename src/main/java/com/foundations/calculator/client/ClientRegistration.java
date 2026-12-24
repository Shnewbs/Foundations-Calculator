package com.foundations.calculator.client;

import com.foundations.calculator.FoundationsCalculator;
import com.foundations.calculator.content.Content;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 26.4 replaces the renderer/screen/model-property events with client registries keyed by the common object's id. */
@Mod(value=FoundationsCalculator.ID,dist=Dist.CLIENT)
public final class ClientRegistration {
    public ClientRegistration(IEventBus bus) {
        var blockEntities=DependentDeferredRegister.createBlockEntityRenderers(FoundationsCalculator.ID);
        blockEntities.registerRenderer(Content.MACHINE_ENTITY,MachineRenderer::new);
        blockEntities.register(bus);

        var entities=DependentDeferredRegister.createEntityRenderers(FoundationsCalculator.ID);
        entities.registerRenderer(Content.SOIL_PROJECTILE,ThrownItemRenderer::new);
        entities.registerRenderer(Content.STONE_PROJECTILE,ThrownItemRenderer::new);
        entities.registerRenderer(Content.GRENADE,ThrownItemRenderer::new);
        entities.registerRenderer(Content.BABY_GRENADE,ThrownItemRenderer::new);
        entities.register(bus);

        var screens=DependentDeferredRegister.createMenuScreens(FoundationsCalculator.ID);
        screens.registerScreen(Content.MENU,CalculatorScreen::new);
        screens.registerScreen(Content.SMELTING_MENU,SmeltingModuleScreen::new);
        screens.registerScreen(Content.BULK_MENU,BulkStorageScreen::new);
        screens.register(bus);

        var specialModels=DeferredRegister.create(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,FoundationsCalculator.ID);
        specialModels.register("machine",()->MachineItemRenderer.Unbaked.CODEC);
        specialModels.register(bus);

        var itemProperties=DeferredRegister.create(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE,FoundationsCalculator.ID);
        itemProperties.register("tool_models",()->ToolModels.Enabled.CODEC);
        itemProperties.register(bus);
    }
}
