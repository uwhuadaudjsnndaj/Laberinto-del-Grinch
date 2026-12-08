package com.ikorex.laberinto;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class Prisionero extends PathfinderMob {
    public Prisionero(EntityType<? extends PathfinderMob> tipo, Level level) {
        super(tipo, level);
        setPersistenceRequired();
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
