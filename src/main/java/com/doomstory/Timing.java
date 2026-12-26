package com.doomstory;

import net.minecraftforge.common.ForgeConfigSpec;

/** Seconds each line stays on screen. Edit config/doomstory-common.toml to fit your recordings. */
public class Timing {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue[] LINES = new ForgeConfigSpec.DoubleValue[4];

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("scene1");
        double[] defaults = {7.0, 4.5, 3.0, 5.0};
        for (int i = 0; i < defaults.length; i++) {
            LINES[i] = b.defineInRange("line" + (i + 1) + "_seconds", defaults[i], 1.0, 30.0);
        }
        b.pop();
        SPEC = b.build();
    }

    public static int ticks(int line) {
        return (int) Math.round(LINES[line - 1].get() * 20);
    }
}
