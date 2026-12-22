package com.ikorex.laberinto;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Llave grande de exhibicion sobre el trono. */
public class LlaveFlotante extends Entity {
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(LlaveFlotante.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> PREMIO =
            SynchedEntityData.defineId(LlaveFlotante.class, EntityDataSerializers.BOOLEAN);
    public static final int DURACION = 45;
    private Player dueno;

    public LlaveFlotante(EntityType<?> tipo, Level level) {
        super(tipo, level);
        noPhysics = true;
    }

    public void setColor(int color) {
        entityData.set(COLOR, color);
    }

    /** Modo premio: sigue la vista del jugador y desaparece sola. */
    public void premiar(Player jugador) {
        dueno = jugador;
        entityData.set(PREMIO, true);
        seguir();
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public boolean esPremio() {
        return entityData.get(PREMIO);
    }

    private void seguir() {
        Vec3 p = dueno.getEyePosition().add(dueno.getLookAngle().scale(1.6));
        setPos(p.x, p.y - 0.4, p.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !esPremio()) return;
        if (dueno == null || dueno.isRemoved() || tickCount > DURACION) {
            discard();
            return;
        }
        seguir();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    public Item llave() {
        return switch (entityData.get(COLOR)) {
            case 0 -> LaberintoMod.LLAVE_ROJA;
            case 1 -> LaberintoMod.LLAVE_VERDE;
            default -> LaberintoMod.LLAVE_DORADA;
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        datos.define(COLOR, 0);
        datos.define(PREMIO, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setColor(tag.getInt("color"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("color", entityData.get(COLOR));
    }
}
