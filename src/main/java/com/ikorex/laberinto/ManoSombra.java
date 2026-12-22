package com.ikorex.laberinto;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** La mano que sale del suelo, agarra y arrastra hacia abajo. */
public class ManoSombra extends Entity {
    private static final EntityDataAccessor<Integer> VICTIMA =
            SynchedEntityData.defineId(ManoSombra.class, EntityDataSerializers.INT);

    // tiempos de la animacion en ticks (20 = 1 segundo)
    public static final int AVISO = 24, FUERA = 44, AGARRE = 56, CERRADA = 60,
            TIRON = 76, TRAGADO = 97, DURACION = 108;
    public static final float PROFUNDIDAD = 2.8F;

    public ManoSombra(EntityType<?> tipo, Level level) {
        super(tipo, level);
        noPhysics = true;
    }

    public void setVictima(int id) {
        entityData.set(VICTIMA, id);
    }

    public int victima() {
        return entityData.get(VICTIMA);
    }

    private static float tramo(float t, float de, float a) {
        return Mth.clamp((t - de) / (a - de), 0F, 1F);
    }

    private static float suave(float x) {
        return x * x * (3F - 2F * x);
    }

    /** 0 = bajo tierra, 1 = fuera. Trepa despacio en tres sacudidas, como algo vivo. */
    public static float subida(float t) {
        float paso = tramo(t, AVISO, FUERA) * 3F;
        float hechos = Math.min(2F, (float) Math.floor(paso));
        return (hechos + suave(Math.min(1F, (paso - hechos) * 2.2F))) / 3F;
    }

    /** Apertura de los ojos rojos de la sombra (parpadean una vez). */
    public static float ojos(float t) {
        if (t > 19 && t < 22) return 0.1F;
        return suave(tramo(t, 8, 14)) * (1F - suave(tramo(t, FUERA - 8, FUERA - 4)));
    }

    /** 0 = dedos abiertos, 1 = cerrados (se cierran de golpe). */
    public static float cierre(float t) {
        float a = tramo(t, AGARRE, CERRADA);
        return a * a * a;
    }

    /** Altura de la mano y del jugador: primero lo levanta y luego lo hunde en 3 tirones. */
    public static float altura(float t) {
        float alzado = suave(tramo(t, CERRADA, CERRADA + 8)) * 0.35F;
        if (t <= TIRON) return alzado;
        float paso = tramo(t, TIRON, TRAGADO) * 3F;
        float hechos = Math.min(2F, (float) Math.floor(paso));
        float resto = paso - hechos;
        float avance = (hechos + suave(Math.min(1F, resto * 1.8F))) / 3F;
        return 0.35F - avance * (PROFUNDIDAD + 0.35F);
    }

    /** Fuerza del temblor mientras el jugador intenta soltarse. */
    public static float forcejeo(float t) {
        if (t < CERRADA || t > TRAGADO) return 0F;
        return 1F - tramo(t, TIRON, TRAGADO) * 0.7F;
    }

    /** Tamano del charco de sombra del suelo. */
    public static float charco(float t) {
        return suave(tramo(t, 0, AVISO)) * (1F - suave(tramo(t, TRAGADO, DURACION)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > DURACION + 5) discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        datos.define(VICTIMA, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
