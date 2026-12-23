package com.ikorex.laberinto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Perseguidor: recorre todo el mapa, te ve, grita y corre; si te atrapa sale la mano. */
public class Duende extends PathfinderMob {
    private Entity visto;
    private Vec3 anterior;

    public Duende(EntityType<? extends PathfinderMob> tipo, Level level) {
        super(tipo, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder atributos() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.ATTACK_DAMAGE, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.35, false));
        goalSelector.addGoal(2, new Patrullar());
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false,
                e -> e instanceof ServerPlayer p && Juego.cazable(p) && p.distanceToSqr(this) < 324));
    }

    private class Patrullar extends Goal {
        Patrullar() {
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && getNavigation().isDone() && random.nextInt(8) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && !getNavigation().isDone();
        }

        @Override
        public void start() {
            BlockPos p = Juego.puntoPatrulla(Duende.this);
            if (p != null) getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.85);
        }
    }

    @Override
    public void aiStep() {
        updateSwingTime(); // sin esto el golpe no se anima
        super.aiStep();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        animar();
        if (getTarget() instanceof ServerPlayer p) {
            if (!Juego.cazable(p) || p.distanceToSqr(this) > 784) {
                setTarget(null);
            } else if (visto != p) {
                // aviso al verte
                visto = p;
                getJumpControl().jump(); // salto de sorpresa al verte
                swing(InteractionHand.MAIN_HAND);
                playSound(SoundEvents.VEX_CHARGE, 1.4F, 0.6F);
                Red.aviso(p, Red.PELIGRO, 2, "§c§l¡Te vieron! ¡Corre!");
                if (level() instanceof ServerLevel s)
                    s.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 2.1, getZ(), 5, 0.3, 0.2, 0.3, 0);
            }
        } else {
            visto = null;
        }
        // si se queda atascado y nadie lo mira de cerca, cambia de zona
        if (tickCount % 120 == 0) {
            if (anterior != null && getTarget() == null && anterior.distanceToSqr(position()) < 1
                    && level().getNearestPlayer(this, 12) == null) {
                BlockPos p = Juego.puntoPatrulla(this);
                if (p != null) teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            }
            anterior = position();
        }
    }

    /** Gestos: huellas en la nieve, rabia al perseguir y chispas cuando esta tranquilo. */
    protected void animar() {
        if (!(level() instanceof ServerLevel s)) return;
        boolean camina = getDeltaMovement().horizontalDistanceSqr() > 0.001;
        if (camina && tickCount % 10 == 0)
            s.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 2, 0.2, 0.02, 0.2, 0.01);
        if (getTarget() != null) {
            if (tickCount % 8 == 0) swing(InteractionHand.MAIN_HAND);
            if (tickCount % 15 == 0)
                s.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 2.1, getZ(), 1, 0.3, 0.1, 0.3, 0);
        } else if (tickCount % 40 == 0) {
            s.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.4, getZ(), 4, 0.4, 0.4, 0.4, 0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    public boolean doHurtTarget(Entity objetivo) {
        if (objetivo instanceof ServerPlayer p) {
            Juego.atrapado(p);
            setTarget(null);
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
