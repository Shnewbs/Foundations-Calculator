package com.foundations.calculator.menu;

import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.*;

/** 26.4 asks the provider for the client's opening data instead of accepting it as an openMenu argument. */
public final class SyncedMenuProvider extends SimpleMenuProvider {
    private final Consumer<RegistryFriendlyByteBuf> openingData;
    public SyncedMenuProvider(MenuConstructor constructor,Component title,Consumer<RegistryFriendlyByteBuf> openingData){super(constructor,title);this.openingData=openingData;}
    @Override public void writeClientSideData(AbstractContainerMenu menu,RegistryFriendlyByteBuf buffer){openingData.accept(buffer);}
}
