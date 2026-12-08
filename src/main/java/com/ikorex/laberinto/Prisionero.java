package com.ikorex.laberinto;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;

public class Prisionero extends PathfinderMob {
    public Prisionero(EntityType<? extends PathfinderMob> tipo, Level level) {
        super(tipo, level);
        setPersistenceRequired();
    }

    private Vec3 desde, hasta;
    private int salto;

    /** Convierte a este prisionero en guia: salta en arco y desaparece. */
    public void saltar(Vec3 desde, Vec3 hasta) {
        this.desde = desde;
        this.hasta = hasta;
        noPhysics = true;
        setNoGravity(true);
        setPos(desde.x, desde.y, desde.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || desde == null) return;
        if (++salto > 60) {
            discard();
            return;
        }
        // espera 1 s para que lo vean y luego salta durante 2 s
        float t = Math.max(0, salto - 20) / 40F;
        Vec3 v = desde.lerp(hasta, t);
        setPos(v.x, v.y + Math.sin(t * Math.PI) * 1.2, v.z);
        float yaw = (float) Math.toDegrees(Math.atan2(hasta.z - desde.z, hasta.x - desde.x)) - 90F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        if (level() instanceof ServerLevel s) s.sendParticles(ParticleTypes.END_ROD, v.x, v.y + 1, v.z, 3, 0.2, 0.3, 0.2, 0);
    }

    @Override
    public boolean shouldBeSaved() {
        return desde == null;
    }

    public static AttributeSupplier.Builder atributos() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public void aiStep() {
        updateSwingTime(); // necesario para que se vea el gesto al liberarlo
        super.aiStep();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
