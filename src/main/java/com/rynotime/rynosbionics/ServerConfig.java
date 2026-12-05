package com.rynotime.rynosbionics;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ServerConfig {
    public static final ServerConfig INSTANCE;
    public static final ModConfigSpec SPEC;

    static {
        Pair<ServerConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(ServerConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
    }

    public final Arm arm;

    private ServerConfig(ModConfigSpec.Builder builder) {
        this.arm = new Arm(builder);
    }

    public static void bake() {
        INSTANCE.arm.bake();
    }

    public static class Arm {
        public final Cannon cannon;

        private Arm(ModConfigSpec.Builder builder) {
            builder.push("Arm");
            this.cannon = new Cannon(builder);
            builder.pop();
        }

        private void bake() {
            this.cannon.bake();
        }

        public static class Cannon {
            private final ModConfigSpec.DoubleValue minDirectDamageConfig;
            private final ModConfigSpec.DoubleValue maxDirectDamageConfig;
            private final ModConfigSpec.DoubleValue minExplosionDamageConfig;
            private final ModConfigSpec.DoubleValue maxExplosionDamageConfig;
            private final ModConfigSpec.BooleanValue setFireConfig;
            private final ModConfigSpec.IntValue fullChargeTicksConfig;
            private final ModConfigSpec.IntValue cooldownTicksConfig;

            // Runtime variables
            public float minDirectDamage;
            public float maxDirectDamage;
            public float minExplosionDamage;
            public float maxExplosionDamage;
            public boolean setFire;
            public int fullChargeTicks;
            public int cooldownTicks;

            private Cannon(ModConfigSpec.Builder builder) {
                builder.push("Cannon");

                this.minDirectDamageConfig = builder
                        .comment("Minimum direct damage dealt by the cannon's fireball")
                        .translation("rynosbionics.configuration.cannonMinDirectDamage")
                        .defineInRange("cannonMinDirectDamage", 6.0, 0.0, 1000.0);
                this.maxDirectDamageConfig = builder
                        .comment("Maximum direct damage dealt by the cannon's fireball")
                        .translation("rynosbionics.configuration.cannonMaxDirectDamage")
                        .defineInRange("cannonMaxDirectDamage", 18.0, 0.0, 1000.0);

                this.minExplosionDamageConfig = builder
                        .comment("Minimum explosion damage dealt by the cannon's fireball")
                        .translation("rynosbionics.configuration.cannonMinExplosionDamage")
                        .defineInRange("cannonMinExplosionDamage", 1.5, 0.0, 1000.0);
                this.maxExplosionDamageConfig = builder
                        .comment("Maximum explosion damage dealt by the cannon's fireball")
                        .translation("rynosbionics.configuration.cannonMaxExplosionDamage")
                        .defineInRange("cannonMaxExplosionDamage", 4.0, 0.0, 1000.0);

                this.setFireConfig = builder
                        .comment("Should the cannon's fireball set fire to terrain?")
                        .translation("rynosbionics.configuration.cannonSetFire")
                        .define("cannonSetFire", true);

                this.fullChargeTicksConfig = builder
                        .comment("Time to fully charge a shot in ticks")
                        .translation("rynosbionics.configuration.cannonFullChargeTicks")
                        .defineInRange("cannonFullChargeTicks", 40, 0, 72000);
                this.cooldownTicksConfig = builder
                        .comment("Cooldown between cannon launches in ticks")
                        .translation("rynosbionics.configuration.cannonCooldownTicks")
                        .defineInRange("cannonCooldownTicks", 10, 0, 72000);

                builder.pop();
            }

            private void bake() {
                float rawMinDirect = this.minDirectDamageConfig.get().floatValue();
                float rawMaxDirect = this.maxDirectDamageConfig.get().floatValue();
                this.minDirectDamage = Math.min(rawMinDirect, rawMaxDirect);
                this.maxDirectDamage = Math.max(rawMinDirect, rawMaxDirect);

                float rawMinExplosion = this.minExplosionDamageConfig.get().floatValue();
                float rawMaxExplosion = this.maxExplosionDamageConfig.get().floatValue();
                this.minExplosionDamage = Math.min(rawMinExplosion, rawMaxExplosion);
                this.maxExplosionDamage = Math.max(rawMinExplosion, rawMaxExplosion);

                this.setFire = this.setFireConfig.get();
                this.fullChargeTicks = this.fullChargeTicksConfig.get();
                this.cooldownTicks = this.cooldownTicksConfig.get();
            }
        }
    }
}
