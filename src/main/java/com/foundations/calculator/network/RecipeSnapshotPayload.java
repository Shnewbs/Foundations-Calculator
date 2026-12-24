package com.foundations.calculator.network;
import java.util.*;
import com.foundations.calculator.content.Content;
import com.foundations.calculator.core.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.handling.IPayloadContext;
/** Bounded recipe chunks become visible together when their snapshot is complete. Recipes stay encoded until the client's main thread has applied the tags they refer to. */
public record RecipeSnapshotPayload(long epoch,int index,int chunks,int size,byte[] data) implements CustomPacketPayload {
    private static final int MAX_BYTES=1<<20;
    public static final Type<RecipeSnapshotPayload> TYPE=new Type<>(Content.id("recipe_snapshot"));
    private static final SnapshotAssembly<RecipeHolder<?>> CLIENT=new SnapshotAssembly<>();
    public static final StreamCodec<RegistryFriendlyByteBuf,RecipeSnapshotPayload> CODEC=StreamCodec.of((buf,p)->{
        SnapshotAssembly.validate(p.epoch,p.index,p.chunks,p.size);buf.writeVarLong(p.epoch);buf.writeVarInt(p.index);buf.writeVarInt(p.chunks);buf.writeVarInt(p.size);buf.writeByteArray(p.data);
    },buf->{long epoch=buf.readVarLong();int index=buf.readVarInt(),chunks=buf.readVarInt(),size=buf.readVarInt();SnapshotAssembly.validate(epoch,index,chunks,size);return new RecipeSnapshotPayload(epoch,index,chunks,size,buf.readByteArray(MAX_BYTES));});
    public static RecipeSnapshotPayload of(RegistryAccess registries,long epoch,int index,int chunks,List<RecipeHolder<?>> recipes){
        var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),registries,ConnectionType.NEOFORGE);
        try{for(var recipe:recipes)RecipeHolder.STREAM_CODEC.encode(buf,recipe);byte[] data=new byte[buf.readableBytes()];buf.readBytes(data);return new RecipeSnapshotPayload(epoch,index,chunks,recipes.size(),data);}finally{buf.release();}
    }
    public List<RecipeHolder<?>> recipes(RegistryAccess registries){
        var buf=new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data),registries,ConnectionType.NEOFORGE);
        try{List<RecipeHolder<?>> recipes=new ArrayList<>(size);for(int i=0;i<size;i++)recipes.add(RecipeHolder.STREAM_CODEC.decode(buf));return List.copyOf(recipes);}finally{buf.release();}
    }
    public Type<RecipeSnapshotPayload> type(){return TYPE;}
    public static void clear(){CLIENT.clear();NativeRecipes.clearClient();}
    public static void handle(RecipeSnapshotPayload payload,IPayloadContext context){context.enqueueWork(()->CLIENT.accept(payload.epoch,payload.index,payload.chunks,payload.recipes(context.player().registryAccess())).ifPresent(NativeRecipes::replaceClient));}
}
