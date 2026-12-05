package com.rynotime.rynosbionics.entity;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.config.ServerConfig;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.ItemSupplier; // Crucial import for 1.21.1 renderers
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

// 1. Add 'implements ItemSupplier' to satisfy the ThrownItemRenderer bounds
public class BionicFireballEntity extends AbstractHurtingProjectile implements ItemSupplier {
    private float damage = 6.0F;
    private float explosionPower = 2.0F;

    public BionicFireballEntity(EntityType<? extends BionicFireballEntity> type, Level level) {
        super(type, level);
    }

    public BionicFireballEntity(Level level, LivingEntity shooter, Vec3 initialDirection, float damage, float explosionPower) {
        super(RynosBionics.BIONIC_FIREBALL_TYPE.get(), shooter, initialDirection, level);
        this.damage = damage;
        this.explosionPower = explosionPower;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) {
            // Pulse a Warden sonic boom ring every 4 ticks
            if (this.tickCount % 4 == 0) {
                this.level().addParticle(
                    ParticleTypes.SONIC_BOOM,
                    this.getX(), this.getY(), this.getZ(),
                    0.0D, 0.0D, 0.0D
                );
            }

            // Emit smaller sculk energy sparks every tick around the projectile
            for (int i = 0; i < 2; i++) {
                double offsetX = (this.random.nextDouble() - 0.5D) * 0.3D;
                double offsetY = (this.random.nextDouble() - 0.5D) * 0.3D;
                double offsetZ = (this.random.nextDouble() - 0.5D) * 0.3D;

                this.level().addParticle(
                    ParticleTypes.SCULK_CHARGE_POP,
                    this.getX() + offsetX,
                    this.getY() + offsetY,
                    this.getZ() + offsetZ,
                    0.0D, 0.0D, 0.0D
                );
            }
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        // Replaces AbstractHurtingProjectile's default black smoke with soul particles
        return ParticleTypes.SCULK_SOUL;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            var cannonConfig = ServerConfig.INSTANCE.arm.cannon;

            ExplosionDamageCalculator calculator = new ExplosionDamageCalculator() {
                @Override
                public float getEntityDamageAmount(Explosion explosion, Entity entity) {
                    float base = super.getEntityDamageAmount(explosion, entity);
                    // Reduce self-damage to 25% (or return 0.0F for full self-immunity)
                    return entity == BionicFireballEntity.this.getOwner() ? base * 0.0F : base;
                }
            };

            this.level().explode(
                this,
                this.damageSources().explosion(this, this.getOwner()),
                calculator,
                this.getX(), this.getY(), this.getZ(),
                this.explosionPower,
                cannonConfig.setFire,
                Level.ExplosionInteraction.MOB
            );
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide) {
            result.getEntity().hurt(this.damageSources().thrown(this, this.getOwner()), this.damage);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("Damage", this.damage);
        compound.putFloat("ExplosionPower", this.explosionPower);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("Damage")) this.damage = compound.getFloat("Damage");
        if (compound.contains("ExplosionPower")) this.explosionPower = compound.getFloat("ExplosionPower");
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        // Ensures no fire overlay renders even if the projectile flies through lava or fire
        return false;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(RynosBionics.BIONIC_FIREBALL_ITEM.get());
    }
}
