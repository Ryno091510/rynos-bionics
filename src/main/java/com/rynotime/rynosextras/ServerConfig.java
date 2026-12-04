package com.rynotime.rynosextras;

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
            private final ModConfigSpec.DoubleValue minDirectDamage;
            private final ModConfigSpec.DoubleValue maxDirectDamage;
            private final ModConfigSpec.DoubleValue minExplosionDamage;
            private final ModConfigSpec.DoubleValue maxExplosionDamage;
            private final ModConfigSpec.BooleanValue setFire;
            private final ModConfigSpec.IntValue fullChargeTicks;
            private final ModConfigSpec.IntValue cooldownTicks;

            // Runtime variables
            public double cannonMinDirectDamage;
            public double cannonMaxDirectDamage;
            public double cannonMinExplosionDamage;
            public double cannonMaxExplosionDamage;
            public boolean cannonSetFire;
            public int cannonFullChargeTicks;
            public int cannonCooldownTicks;

            private Cannon(ModConfigSpec.Builder builder) {
                builder.push("Cannon");

                this.minDirectDamage = builder
                        .comment("Minimum direct damage dealt by the cannon's fireball")
                        .defineInRange("cannonMinDirectDamage", 6.0, 0.0, 1000.0);
                this.maxDirectDamage = builder
                        .comment("Maximum direct damage dealt by the cannon's fireball")
                        .defineInRange("cannonMaxDirectDamage", 18.0, 0.0, 1000.0);

                this.minExplosionDamage = builder
                        .comment("Minimum explosion damage dealt by the cannon's fireball")
                        .defineInRange("cannonMinExplosionDamage", 1.5, 0.0, 1000.0);
                this.maxExplosionDamage = builder
                        .comment("Maximum explosion damage dealt by the cannon's fireball")
                        .defineInRange("cannonMaxExplosionDamage", 4.0, 0.0, 1000.0);

                this.setFire = builder
                        .comment("Should the cannon's fireball set fire to terrain?")
                        .define("cannonSetFire", true);

                this.fullChargeTicks = builder
                        .comment("Time to fully charge a shot in ticks")
                        .defineInRange("cannonFullChargeTicks", 40, 0, 72000);
                this.cooldownTicks = builder
                        .comment("Cooldown between cannon launches in ticks")
                        .defineInRange("cannonCooldownTicks", 10, 0, 72000);

                builder.pop();
            }

            private void bake() {
                this.cannonMinDirectDamage = this.minDirectDamage.get();
                this.cannonMaxDirectDamage = this.maxDirectDamage.get();
                this.cannonMinExplosionDamage = this.minExplosionDamage.get();
                this.cannonMaxExplosionDamage = this.maxExplosionDamage.get();
                this.cannonSetFire = this.setFire.get();
                this.cannonFullChargeTicks = this.fullChargeTicks.get();
                this.cannonCooldownTicks = this.cooldownTicks.get();
            }
        }
    }
}
