package com.foundations.calculator.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Gives off portal particles, as in the original. */
public final class EndDiamondBlock extends Block {
    public EndDiamondBlock(Properties p){super(p);}
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource random){
        for(int i=0;i<3;i++){
            int x=random.nextInt(2)*2-1,z=random.nextInt(2)*2-1;
            l.addParticle(ParticleTypes.PORTAL,p.getX()+.5+.25*x,p.getY()+random.nextFloat(),p.getZ()+.5+.25*z,random.nextFloat()*x,(random.nextFloat()-.5)*.125,random.nextFloat()*z);
        }
    }
}
