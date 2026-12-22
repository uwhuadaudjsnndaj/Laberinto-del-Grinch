package com.ikorex.laberinto;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Solo se mueve cuando nadie lo esta mirando. Si te toca, te congela. */
public class Muneco extends Duende {
    private static final EntityDataAccessor<Boolean> MIRADO =
            SynchedEntityData.defineId(Muneco.class, EntityDataSerializers.BOOLEAN);
    private int listo;

    public Muneco(EntityType<? extends PathfinderMob> tipo, Level level) {
        super(tipo, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(MIRADO, false);
    }

    public boolean mirado() {
        return entityData.get(MIRADO);
    }

    private boolean alguienMira() {
        for (Player p : level().players()) {
            if (!(p instanceof ServerPlayer sp) || !Juego.cazable(sp) || p.distanceToSqr(this) > 324) continue;
            Vec3 hacia = position().add(0, 1.2, 0).subtract(p.getEyePosition()).normalize();
            if (p.getViewVector(1F).dot(hacia) > 0.8 && p.hasLineOfSight(this)) return true;
        }
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 3 != 0) return;
        boolean antes = mirado(), ahora = alguienMira();
        if (antes == ahora) return;
        entityData.set(MIRADO, ahora);
        playSound(ahora ? SoundEvents.GLASS_PLACE : SoundEvents.SNOW_STEP, 1F, 0.7F);
    }

    @Override
    public void travel(Vec3 movimiento) {
        if (mirado()) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            super.travel(Vec3.ZERO);
            return;
        }
        super.travel(movimiento);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return mirado() ? null : SoundEvents.SNOW_GOLEM_AMBIENT;
    }

    @Override
    public boolean doHurtTarget(Entity objetivo) {
        if (!mirado() && objetivo instanceof ServerPlayer p && tickCount >= listo) {
            listo = tickCount + 160;
            Juego.congelado(p);
            setTarget(null);
        }
        return true;
    }
}
