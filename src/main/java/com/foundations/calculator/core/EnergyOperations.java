package com.foundations.calculator.core;

import java.math.BigDecimal;

/** Exact decimal configuration arithmetic, bounded only by the native long store. */
public final class EnergyOperations {
    private static final BigDecimal MAX = BigDecimal.valueOf(Long.MAX_VALUE);
    private EnergyOperations() {}

    public static long scale(long base, double... factors) {
        if (base <= 0) return 0;
        boolean unchanged = true;
        for (double factor : factors) {
            if (!Double.isFinite(factor) || factor < 0) throw new IllegalArgumentException("energy factor");
            if (factor == 0) return 0;
            unchanged &= factor == 1;
        }
        if (unchanged) return base;
        BigDecimal result = BigDecimal.valueOf(base);
        for (double factor : factors) {
            if (!Double.isFinite(factor) || factor < 0) throw new IllegalArgumentException("energy factor");
            if (factor == 0) return 0;
            result = result.multiply(BigDecimal.valueOf(factor));
        }
        return bounded(result);
    }

    /** Speed Upgrades raise the cost and Energy Upgrades lower it, each by a share of the base cost. */
    public static long upgraded(long base, int speed, int energy, double speedIncrease, double energyReduction) {
        if (base <= 0) return 0;
        if (!Double.isFinite(speedIncrease) || speedIncrease < 0 || !Double.isFinite(energyReduction) || energyReduction < 0) throw new IllegalArgumentException("upgrade energy share");
        BigDecimal factor = BigDecimal.ONE.add(BigDecimal.valueOf(speedIncrease).multiply(BigDecimal.valueOf(Math.max(0, speed))))
            .subtract(BigDecimal.valueOf(energyReduction).multiply(BigDecimal.valueOf(Math.max(0, energy))));
        return factor.signum() <= 0 ? 0 : bounded(BigDecimal.valueOf(base).multiply(factor));
    }

    /** One entry per consumer: no global key growth and no stale live settings. */
    public static final class UpgradeCache {
        private boolean initialized;
        private long base,result,speedBits,energyBits;
        private int speed,energy;
        public long apply(long base,int speed,int energy,double speedIncrease,double energyReduction){
            if(base<=0)return 0;
            long a=Double.doubleToLongBits(speedIncrease),b=Double.doubleToLongBits(energyReduction);
            if(initialized&&this.base==base&&this.speed==speed&&this.energy==energy&&speedBits==a&&energyBits==b)return result;
            long computed=upgraded(base,speed,energy,speedIncrease,energyReduction);
            this.base=base;this.speed=speed;this.energy=energy;speedBits=a;energyBits=b;result=computed;initialized=true;
            return computed;
        }
    }

    private static long bounded(BigDecimal result) {
        return result.compareTo(MAX) >= 0 ? Long.MAX_VALUE : result.longValue();
    }
}
