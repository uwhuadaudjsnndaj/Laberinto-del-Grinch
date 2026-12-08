package com.ikorex.laberinto;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/** Mas lento que el duende: si te toca, te congela unos segundos. */
public class Muneco extends Duende {
    public Muneco(EntityType<? extends PathfinderMob> tipo, Level level) {
        super(tipo, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SNOW_GOLEM_AMBIENT;
    }

    @Override
    public boolean doHurtTarget(Entity objetivo) {
        if (objetivo instanceof ServerPlayer p && tickCount >= listo) {
            listo = tickCount + 160;
            Juego.congelado(p);
        }
        setTarget(null);
        return true;
    }

    private int listo;
}
