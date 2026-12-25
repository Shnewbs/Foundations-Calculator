package com.foundations.calculator.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EnergyOperationsTest {
    @Test void scalingCrossesIntegerLimit(){assertEquals(10_000_000_000L,EnergyOperations.scale(1_000_000L,100,100));}
    @Test void ordinaryDefaultsKeepTheirExactValues(){assertEquals(500,EnergyOperations.scale(500,1,1));assertEquals(375,EnergyOperations.upgraded(500,0,4,.0625,.0625));assertEquals(625,EnergyOperations.upgraded(500,4,0,.0625,.0625));assertEquals(500,EnergyOperations.upgraded(500,16,16,.0625,.0625));assertEquals(0,EnergyOperations.upgraded(500,0,16,.0625,.0625));}
    @Test void largeUnchangedCostsKeepLowBits(){assertEquals(Long.MAX_VALUE-13,EnergyOperations.scale(Long.MAX_VALUE-13,1));assertEquals(Long.MAX_VALUE-13,EnergyOperations.upgraded(Long.MAX_VALUE-13,0,0,.0625,.0625));}
    @Test void decimalMultipliersDoNotLoseWholeFe(){assertEquals(9_007_199_254_740_993L,EnergyOperations.scale(90_071_992_547_409_930L,.1));}
    @Test void zeroFactorsDisableEvenOversizedOperations(){assertEquals(0,EnergyOperations.scale(Long.MAX_VALUE,100,0));assertEquals(0,EnergyOperations.scale(0,100));}
    @Test void overflowSaturatesAfterAllFactors(){assertEquals(Long.MAX_VALUE,EnergyOperations.scale(Long.MAX_VALUE,2));assertEquals(Long.MAX_VALUE/2,EnergyOperations.scale(Long.MAX_VALUE,2,.25));}
    @Test void upgradesDiscountLongCostsWithoutAnIntegerCap(){assertEquals(7_500_000_000L,EnergyOperations.upgraded(10_000_000_000L,0,4,.0625,.0625));}
    @Test void invalidMultipliersCannotCreateEnergy(){assertThrows(IllegalArgumentException.class,()->EnergyOperations.scale(1,Double.NaN));assertThrows(IllegalArgumentException.class,()->EnergyOperations.upgraded(1,0,1,.0625,-.1));}
    @Test void cachedUpgradeCostMatchesExactArithmeticAndLiveInputs(){
        var cache=new EnergyOperations.UpgradeCache();var random=new java.util.Random(1734096);double[] shares={0,.0625,.1,1,100};
        for(int i=0;i<20000;i++){
            long base=i%7==0?Long.MAX_VALUE:random.nextLong()>>>1;int speed=random.nextInt(65),energy=random.nextInt(65);double a=shares[i%5],b=shares[(i/5)%5];
            long expected=EnergyOperations.upgraded(base,speed,energy,a,b);
            assertEquals(expected,cache.apply(base,speed,energy,a,b));assertEquals(expected,cache.apply(base,speed,energy,a,b));
        }
        assertEquals(375,cache.apply(500,0,4,.0625,.0625));assertEquals(250,cache.apply(500,0,8,.0625,.0625));assertEquals(750,cache.apply(500,8,0,.0625,.0625));
    }
    @Test void cachedUpgradeCostPreservesValidationAndCannotPoisonNextCall(){
        var cache=new EnergyOperations.UpgradeCache();assertEquals(375,cache.apply(500,0,4,.0625,.0625));
        assertThrows(IllegalArgumentException.class,()->cache.apply(500,0,4,.0625,Double.NaN));
        assertThrows(IllegalArgumentException.class,()->cache.apply(500,0,0,-.1,.0625));
        assertEquals(0,cache.apply(0,0,4,Double.NaN,.0625));assertEquals(500,cache.apply(500,0,0,.0625,.0625));assertEquals(375,cache.apply(500,0,4,.0625,.0625));
    }
}
