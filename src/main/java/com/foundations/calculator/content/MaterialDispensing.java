package com.foundations.calculator.content;

import com.foundations.calculator.core.CalculatorConfig;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.dispenser.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

/** Dispensers throw grenades, small stone and soil. Items select it through data/.../dispense_behavior/throw_material.json. */
public final class MaterialDispensing implements DispenseBehavior {
    public static final java.util.List<String> ITEMS=java.util.List.of("grenade","baby_grenade","small_stone","soil");
    public static final MaterialDispensing INSTANCE=new MaterialDispensing();
    public static final MapCodec<MaterialDispensing> MAP_CODEC=MapCodec.unit(INSTANCE);
    @Override public DispenseResult execute(BlockSource source,ItemStack stack){
        if(!launch(source,stack))return DispenseResult.failure();
        stack.shrink(1);return DispenseResult.success(stack);
    }
    @Override public MapCodec<MaterialDispensing> codec(){return MAP_CODEC;}
    private static boolean launch(BlockSource source,ItemStack stack){
        String id=Content.path(stack);ServerLevel level=source.level();
        if(!CalculatorConfig.enabled(id)||id.endsWith("grenade")&&!CalculatorConfig.GRENADES.get())return false;
        ThrowableItemProjectile thrown=switch(id){
            case "grenade"->new GrenadeEntity(Content.GRENADE.get(),level);
            case "baby_grenade"->new GrenadeEntity(Content.BABY_GRENADE.get(),level);
            case "small_stone"->new ThrownMaterialEntity(Content.STONE_PROJECTILE.get(),level);
            case "soil"->new ThrownMaterialEntity(Content.SOIL_PROJECTILE.get(),level);
            default->null;
        };
        if(thrown==null)return false;
        Position at=DispenserBlock.getDispensePosition(source,.7,new Vec3(0,.1,0));Direction side=source.state().getValue(DispenserBlock.FACING);
        thrown.setPos(at.x(),at.y(),at.z());thrown.shoot(side.getStepX(),side.getStepY(),side.getStepZ(),1.1f,6);
        return level.addFreshEntity(thrown);
    }
}
