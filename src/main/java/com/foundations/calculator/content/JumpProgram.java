package com.foundations.calculator.content;

import com.foundations.calculator.core.CalculatorConfig;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;

/** Teleports the player onto the block they are looking at. The server traces the view itself and never loads chunks. */
public final class JumpProgram {
    /** Block to stand on, or null when nothing in loaded range has two clear blocks above it. */
    @Nullable public static BlockPos target(ServerLevel level,Player player){
        Vec3 eye=player.getEyePosition(),look=player.getViewVector(1);double reach=0,range=CalculatorConfig.integer("module.jump_module.range",500);
        while(reach<range){
            double next=Math.min(range,reach+1);var at=BlockPos.containing(eye.add(look.scale(next)));
            if(!level.hasChunkAt(at)||!level.getWorldBorder().isWithinBounds(at))break;reach=next;
        }
        var hit=level.clip(new ClipContext(eye,eye.add(look.scale(reach)),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
        if(hit.getType()!=HitResult.Type.BLOCK)return null;
        if(clear(level,hit.getBlockPos()))return hit.getBlockPos();
        BlockPos beside=hit.getBlockPos().relative(hit.getDirection());return clear(level,beside)?beside:null;
    }
    private static boolean clear(ServerLevel level,BlockPos pos){
        return level.hasChunkAt(pos)&&level.getWorldBorder().isWithinBounds(pos)&&!level.isOutsideBuildHeight(pos)&&!level.isOutsideBuildHeight(pos.above(2))
            &&level.isEmptyBlock(pos.above())&&level.isEmptyBlock(pos.above(2));
    }
    public static boolean use(ItemStack battery,Level world,Player player){
        if(!(world instanceof ServerLevel level)||player.getCooldowns().isOnCooldown(battery.getItem()))return false;
        int cost=CalculatorConfig.integer("module.jump_module.teleportCost",1000);
        if(!player.isCreative()&&(!(battery.getItem() instanceof CalculatorItem item)||item.storage(battery).extractEnergy(cost,true)!=cost)){
            player.displayClientMessage(Component.literal("Not enough energy to jump: "+cost+" FE needed."),true);return false;
        }
        BlockPos target=target(level,player);
        if(target==null){player.displayClientMessage(Component.literal("No clear block in sight."),true);return false;}
        if(!player.isCreative())((CalculatorItem)battery.getItem()).storage(battery).extractEnergy(cost,false);
        player.stopRiding();player.teleportTo(target.getX()+.5,target.getY()+1,target.getZ()+.5);player.fallDistance=0;
        player.getCooldowns().addCooldown(battery.getItem(),CalculatorConfig.integer("module.jump_module.teleportCooldown",50));
        level.playSound(null,target.above(),SoundEvents.ENDER_EYE_LAUNCH,SoundSource.PLAYERS,.5f,.8f);
        level.sendParticles(ParticleTypes.PORTAL,target.getX()+.5,target.getY()+2,target.getZ()+.5,32,.3,.6,.3,.2);
        return true;
    }
    private JumpProgram(){}
}
