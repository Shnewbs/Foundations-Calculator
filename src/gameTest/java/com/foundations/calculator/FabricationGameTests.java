package com.foundations.calculator;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(FoundationsCalculator.ID)
@PrefixGameTestTemplate(false)
public final class FabricationGameTests {
    @GameTest(template="large",timeoutTicks=100)
    public static void fabricationSelectsOutputsAndUsesConnectedStorage(GameTestHelper h){
        FabricationAssertions.run(h.getLevel(),h.absolutePos(new BlockPos(2,4,2)),(passed,message)->h.assertTrue(passed,message));h.succeed();
    }
    @GameTest(template="large",timeoutTicks=100,batch="ported")
    public static void originalInteractionsAreRestored(GameTestHelper h){
        PortedFeatureAssertions.run(h.getLevel(),h.absolutePos(new BlockPos(8,5,4)),(passed,message)->h.assertTrue(passed,message));h.succeed();
    }
    private FabricationGameTests(){}
}
