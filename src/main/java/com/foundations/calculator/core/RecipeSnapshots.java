package com.foundations.calculator.core;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import com.foundations.calculator.FoundationsCalculator;
import com.foundations.calculator.network.RecipeSnapshotPayload;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
@EventBusSubscriber(modid=FoundationsCalculator.ID)
public final class RecipeSnapshots {
    private static final AtomicLong EPOCH=new AtomicLong();private static boolean reloaded;
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOW) public static void sync(OnDatapackSyncEvent event){
        // On /reload this event runs before the new tags are sent. Clients need those tags to read tag ingredients.
        if(event.getPlayer()==null)reloaded=true;else send(event.getPlayerList().getServer(),List.of(event.getPlayer()));
    }
    @SubscribeEvent public static void afterReload(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){if(reloaded){reloaded=false;send(event.getServer(),event.getServer().getPlayerList().getPlayers());}}
    private static void send(net.minecraft.server.MinecraftServer server,List<net.minecraft.server.level.ServerPlayer> players){
        if(players.isEmpty())return;
        List<RecipeHolder<?>> recipes=List.copyOf(server.getRecipeManager().getRecipes());int chunks=Math.max(1,(recipes.size()+SnapshotAssembly.CHUNK_SIZE-1)/SnapshotAssembly.CHUNK_SIZE);
        if(chunks>SnapshotAssembly.MAX_CHUNKS)throw new IllegalStateException("Recipe snapshot exceeds supported recipe count");
        long epoch=EPOCH.incrementAndGet();
        for(int i=0;i<chunks;i++){int from=i*SnapshotAssembly.CHUNK_SIZE,to=Math.min(recipes.size(),from+SnapshotAssembly.CHUNK_SIZE);var payload=RecipeSnapshotPayload.of(server.registryAccess(),epoch,i,chunks,recipes.subList(from,to));for(var player:players)PacketDistributor.sendToPlayer(player,payload);}
    }
    private RecipeSnapshots() {}
}
