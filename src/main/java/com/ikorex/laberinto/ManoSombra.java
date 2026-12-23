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
    public static final int AVISO = 32, FUERA = 60, AGARRE = 72, CERRADA = 76,
            ARRIBA = 100, GOLPE = 108, TIRON = 116, TRAGADO = 146, DURACION = 160;
    public static final float PROFUNDIDAD = 2.8F, ALZADA = 1.5F;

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
        if (t > 27 && t < 30) return 0.1F;
        return suave(tramo(t, 10, 18)) * (1F - suave(tramo(t, FUERA - 8, FUERA - 4)));
    }

    /** 0 = dedos abiertos, 1 = cerrados (se cierran de golpe). */
    public static float cierre(float t) {
        float a = tramo(t, AGARRE, CERRADA);
        return a * a * a;
    }

    /** Altura de la mano y del jugador: lo alza, lo estrella y lo hunde en 3 tirones. */
    public static float altura(float t) {
        if (t <= GOLPE) {
            float sube = suave(tramo(t, CERRADA, ARRIBA - 4)) * ALZADA;
            float cae = tramo(t, ARRIBA + 2, GOLPE);
            return sube * (1F - cae * cae * cae);
        }
        if (t <= TIRON) return 0F;
        float paso = tramo(t, TIRON, TRAGADO) * 3F;
        float hechos = Math.min(2F, (float) Math.floor(paso));
        float resto = paso - hechos;
        float avance = (hechos + suave(Math.min(1F, resto * 1.8F))) / 3F;
        return -avance * PROFUNDIDAD;
    }

    /** Vueltas del jugador mientras esta en el aire (grados). */
    public static float giro(float t) {
        return suave(tramo(t, CERRADA + 4, GOLPE)) * 720F;
    }

    /** 1 justo en el momento dado y baja a 0 en 'ancho' ticks. */
    public static float impacto(float t, float momento, float ancho) {
        return Math.max(0F, 1F - Math.abs(t - momento) / ancho);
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
