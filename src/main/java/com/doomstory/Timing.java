package com.doomstory;

import net.minecraftforge.common.ForgeConfigSpec;

/** Seconds each line stays on screen. Edit config/doomstory-common.toml to fit your recordings. */
public class Timing {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.DoubleValue[][] LINES = new ForgeConfigSpec.DoubleValue[Script.SCENES.length][];

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        double[] hook = {7.0, 4.5, 3.0, 5.0};
        for (int s = 0; s < Script.SCENES.length; s++) {
            b.push("scene" + (s + 1));
            LINES[s] = new ForgeConfigSpec.DoubleValue[Script.SCENES[s].length];
            for (int i = 0; i < LINES[s].length; i++) {
                double seconds = s == 0 ? hook[i]
                        : Math.round((1.8 + Script.SCENES[s][i][1].length() * 0.06) * 10) / 10.0;
                LINES[s][i] = b.defineInRange("line" + (i + 1) + "_seconds", seconds, 1.0, 30.0);
            }
            b.pop();
        }
        SPEC = b.build();
    }

    public static int ticks(int scene, int line) {
        return (int) Math.round(LINES[scene - 1][line - 1].get() * 20);
    }
}
