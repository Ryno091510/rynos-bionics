package com.rynotime.rynosbionics.config;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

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
        public final Shield shield;
        public final Thruster thruster;

        private final ModConfigSpec.IntValue modeSwitchSpeedTicksConfig;

        public int modeSwitchSpeed;

        private Arm(ModConfigSpec.Builder builder) {
            builder.push("Arm");
            this.cannon = new Cannon(builder);
            this.shield = new Shield(builder);
            this.thruster = new Thruster(builder);

            this.modeSwitchSpeedTicksConfig = builder
                        .comment("Delay between switching arm modes")
                        .translation("rynosbionics.configuration.armModeSwitchSpeed")
                        .defineInRange("armModeSwitchSpeed", 20, 0, 200);
            builder.pop();
        }

        private void bake() {
            this.cannon.bake();
            this.shield.bake();
            this.thruster.bake();

            this.modeSwitchSpeed = modeSwitchSpeedTicksConfig.get();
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
                        .defineInRange("cannonFullChargeTicks", 40, 1, 72000);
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

        public static class Shield {

            public enum StunBehaviors implements TranslatableEnum {
                NO_STUN("rynosbionics.configuration.shieldStunBehavior.noStun"),
                STUN_SHIELD_ONLY("rynosbionics.configuration.shieldStunBehavior.stunShieldOnly"),
                STUN_FULL_ARM("rynosbionics.configuration.shieldStunBehavior.stunFullArm");

                private final String translationKey;

                StunBehaviors(String translationKey) {
                    this.translationKey = translationKey;
                }

                @Override
                public Component getTranslatedName() {
                    return Component.translatable(this.translationKey);
                }
            }

            private final ModConfigSpec.EnumValue<StunBehaviors> stunBehaviorConfig;

            private final ModConfigSpec.IntValue stunCooldownTicksConfig;

            private final ModConfigSpec.IntValue damageReflectPctConfig;

            // Runtime variables
            public StunBehaviors stunBehavior;

            public int stunCooldownTicks;

            public int damageReflectPct;

            private Shield(ModConfigSpec.Builder builder) {
                builder.push("Shield");

                this.stunBehaviorConfig = builder
                        .comment("The arm's behavior when the shield is stunned (such as when an axe hits it)")
                        .translation("rynosbionics.configuration.shieldStunBehavior")
                        .defineEnum("shieldStunBehavior", StunBehaviors.STUN_SHIELD_ONLY);

                this.stunCooldownTicksConfig = builder
                        .comment(
                                "Cooldown when the shield is stunned (use 0 to take the default stun cooldown for the weapon,only used when the stun behavior is set to 'Stun Shield Only')")
                        .translation("rynosbionics.configuration.shieldStunCooldownTicks")
                        .defineInRange("shieldStunCooldownTicks", 0, 0, 72000);
                
                this.damageReflectPctConfig = builder
                        .comment(
                                "Percentage of damage reflected by the shield (An input of X results in X% of damage getting reflected)")
                        .translation("rynosbionics.configuration.shieldReflectPct")
                        .defineInRange("shieldReflectPct", 50, 0, 400);

                builder.pop();
            }

            private void bake() {
                this.stunBehavior = this.stunBehaviorConfig.get();

                this.stunCooldownTicks = this.stunCooldownTicksConfig.get();

                this.damageReflectPct = this.damageReflectPctConfig.get();
            }
        }
    
        public static class Thruster {
            private final ModConfigSpec.IntValue maxChargesConfig;
            
            private final ModConfigSpec.IntValue reloadTicksConfig;

            private final ModConfigSpec.IntValue cooldownTicksConfig;
            
            private final ModConfigSpec.BooleanValue setFireConfig;


            public int maxCharges;
            public int reloadTicks;
            public int cooldownTicks;
            public boolean setFire;

            private Thruster(ModConfigSpec.Builder builder) {
                builder.push("Thruster");

                this.maxChargesConfig = builder
                        .comment("Maximum charges the arm can store")
                        .translation("rynosbionics.configuration.thrusterMaxCharges")
                        .defineInRange("thrusterMaxCharges", 2, 0, 32);

                this.reloadTicksConfig = builder
                        .comment("Thruster charge reload in ticks")
                        .translation("rynosbionics.configuration.thrusterReloadTicks")
                        .defineInRange("thrusterReloadTicks", 300, 0, 72000);
                
                this.cooldownTicksConfig = builder
                        .comment("Thruster cooldown in ticks")
                        .translation("rynosbionics.configuration.thrusterCooldownTicks")
                        .defineInRange("thrusterCooldownTicks", 10, 0, 72000);
                
                this.setFireConfig = builder
                        .comment("Should the thruster set fire to entities in it's blast area?")
                        .translation("rynosbionics.configuration.thrusterSetFire")
                        .define("thrusterSetFire", true);

                builder.pop();
            }
            
            private void bake() {
                this.maxCharges = this.maxChargesConfig.get();
                this.reloadTicks = this.reloadTicksConfig.get();
                this.cooldownTicks = this.cooldownTicksConfig.get();

                this.setFire = this.setFireConfig.get();
            }
        }
    }
}
