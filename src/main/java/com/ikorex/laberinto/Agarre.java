package com.ikorex.laberinto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

import java.util.*;

/** Secuencia en el servidor mientras la mano arrastra a alguien. */
final class Agarre {
    private static final class Dato {
        ManoSombra mano;
        Vec3 pos;
        float yaw;
        int t;
        boolean eliminar;
        boolean escapable;
    }

    private static final Map<UUID, Dato> activos = new HashMap<>();
    private static final Map<UUID, Integer> veces = new HashMap<>();
    private static final Map<UUID, Integer> protegidos = new HashMap<>();

    /** Solo las capturas de duendes y muñecos dan la oportunidad de soltarse. */
    static void permitirEscape(ServerPlayer p) {
        Dato d = activos.get(p.getUUID());
        if (d == null) return;
        d.escapable = true;
        int antes = veces.merge(p.getUUID(), 1, Integer::sum) - 1;
        Red.enviar(p, Red.FORCEJEO, List.of(), List.of(antes));
    }

    static boolean soltar(ServerPlayer p) {
        Dato d = activos.get(p.getUUID());
        // ni instantaneo (trampa) ni despues de que la mano ya lo estrello
        if (d == null || !d.escapable || d.t < 15 || d.t > ManoSombra.TIRON) return false;
        ServerLevel level = p.serverLevel();
        escombros(level, d, 90, 0.5);
        anillo(level, d, 1.5);
        anillo(level, d, 2.5);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, d.pos.x, d.pos.y + 1, d.pos.z, 60, 0.4, 0.6, 0.4, 0.4);
        level.playSound(null, d.pos.x, d.pos.y, d.pos.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
        cancelar(p.getUUID());
        protegidos.put(p.getUUID(), p.server.getTickCount() + 100);
        p.removeEffect(MobEffects.DARKNESS);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false));
        p.setDeltaMovement(0, 0.5, 0);
        p.hurtMarked = true;
        return true;
    }

    static boolean inmune(ServerPlayer p) {
        return p.server.getTickCount() < protegidos.getOrDefault(p.getUUID(), 0);
    }
    private static final DustParticleOptions ROJO = new DustParticleOptions(new Vector3f(0.85F, 0.08F, 0.12F), 1.5F);
    private static final DustParticleOptions VERDE = new DustParticleOptions(new Vector3f(0.20F, 0.70F, 0.20F), 1.5F);
    private static final DustParticleOptions BLANCO = new DustParticleOptions(new Vector3f(1F, 1F, 1F), 1.5F);

    static int cuantos() {
        return activos.size();
    }

    static boolean agarrado(UUID id) {
        return activos.containsKey(id);
    }

    static void iniciar(ServerPlayer p, boolean eliminar) {
        Dato ya = activos.get(p.getUUID());
        if (ya != null) {
            ya.eliminar |= eliminar;
            ya.escapable = false; // la purga no se puede esquivar
            return;
        }
        ServerLevel level = p.serverLevel();
        p.closeContainer();
        p.stopRiding();
        Dato d = new Dato();
        d.eliminar = eliminar;
        d.yaw = p.getYRot();
        // si estaba saltando o cayendo, se le baja al suelo
        Vec3 pos = p.position();
        BlockPos b = p.blockPosition();
        for (int i = 0; i < 6 && !p.onGround(); i++) {
            BlockPos abajo = b.below(i + 1);
            if (!level.getBlockState(abajo).getCollisionShape(level, abajo).isEmpty()) {
                pos = new Vec3(pos.x, abajo.getY() + 1, pos.z);
                break;
            }
        }
        d.pos = pos;
        d.mano = new ManoSombra(LaberintoMod.MANO, level);
        d.mano.moveTo(pos.x, pos.y, pos.z, d.yaw, 0);
        d.mano.setVictima(p.getId());
        level.addFreshEntity(d.mano);
        activos.put(p.getUUID(), d);
        // una sola pista de suspenso, sincronizada con la animacion
        SoundEvent pista = LaberintoMod.SONIDO_MANO;
        p.playNotifySound(pista, SoundSource.HOSTILE, 1F, 1F);
        level.playSound(p, pos.x, pos.y, pos.z, pista, SoundSource.HOSTILE, 1F, 1F);
        p.connection.teleport(pos.x, pos.y, pos.z, d.yaw, -25F);
    }

    static void tick(MinecraftServer server) {
        for (UUID id : List.copyOf(activos.keySet())) {
            Dato d = activos.get(id);
            if (d == null) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || d.mano.isRemoved()) {
                cancelar(id);
                if (p != null) Juego.tragado(p, d.eliminar, d.pos);
                continue;
            }
            ServerLevel level = (ServerLevel) d.mano.level();
            d.t++;
            p.connection.teleport(d.pos.x, d.pos.y, d.pos.z, d.yaw, -25F);
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
            efectos(level, p, d);
            if (d.t >= ManoSombra.DURACION) {
                cancelar(id);
                Juego.tragado(p, d.eliminar, d.pos);
            }
        }
    }

    /** Sonidos y particulas de cada momento de la animacion. */
    private static void efectos(ServerLevel level, ServerPlayer p, Dato d) {
        double x = d.pos.x, y = d.pos.y, z = d.pos.z;
        if (d.t < ManoSombra.AVISO) {
            // aviso: el suelo se oscurece y algo late debajo
            level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.1, z, 8, 0.6, 0.02, 0.6, 0.02);
            return;
        }
        if (d.t == ManoSombra.AVISO) {
            escombros(level, d, 70, 0.35);
            anillo(level, d, 1.6);
            p.playNotifySound(SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
        }
        if (d.t == ManoSombra.CERRADA) p.playNotifySound(SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1F, 0.7F);
        // mientras trepa, el suelo se va rompiendo
        // en el aire: espiral de caramelo que sube con el jugador
        if (d.t > ManoSombra.CERRADA && d.t < ManoSombra.GOLPE) {
            for (int i = 0; i < 3; i++) {
                double a = d.t * 0.45 + i * Math.PI * 2 / 3;
                double alto = y + ManoSombra.altura(d.t) + (d.t % 10) * 0.18;
                level.sendParticles(i == 0 ? ROJO : i == 1 ? VERDE : BLANCO,
                        x + Math.cos(a) * 1.2, alto, z + Math.sin(a) * 1.2, 2, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        x + Math.cos(-a) * 1.7, y + 0.15, z + Math.sin(-a) * 1.7, 1, 0, 0, 0, 0.01);
            }
        }
        if (d.t == ManoSombra.GOLPE) {
            escombros(level, d, 160, 0.6);
            anillo(level, d, 1.8);
            anillo(level, d, 2.8);
            anillo(level, d, 3.8);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 1, 0, 0, 0, 0);
            LightningBolt rayo = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
            rayo.moveTo(x, y, z);
            rayo.setVisualOnly(true);
            level.addFreshEntity(rayo);
        }
        if (d.t < ManoSombra.FUERA && d.t % 7 == 0) escombros(level, d, 25, 0.2);
        if (d.t == ManoSombra.CERRADA) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 1, z, 12, 0.3, 0.4, 0.3, 0.05);
            level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 1, z, 25, 0.2, 0.3, 0.2, 0.15);
        }
        // nieve arrancada en cada tiron hacia abajo
        int porTiron = (ManoSombra.TRAGADO - ManoSombra.TIRON) / 3;
        if (d.t >= ManoSombra.TIRON && d.t < ManoSombra.TRAGADO && (d.t - ManoSombra.TIRON) % porTiron == 0)
        {
            escombros(level, d, 45, 0.25);
            anillo(level, d, 1.1);
            p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.6F, 0.8F);
        }
        if (d.t == ManoSombra.TIRON + porTiron)
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
        if (d.t == ManoSombra.TRAGADO) {
            escombros(level, d, 90, 0.3);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.2, z, 30, 0.5, 0.1, 0.5, 0.06);
            for (int i = 0; i < 24; i++)
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + i * 0.25, z, 4, 0.15, 0.1, 0.15, 0.02);
        }
        if (d.t % 4 == 0) {
            escombros(level, d, 6, 0.1);
            level.sendParticles(d.t % 8 == 0 ? ROJO : VERDE, x, y + 0.3, z, 2, 0.7, 0.2, 0.7, 0.03);
        }
    }

    /** Anillo de bastón de caramelo alrededor del agujero. */
    private static void anillo(ServerLevel level, Dato d, double radio) {
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14;
            level.sendParticles(i % 2 == 0 ? ROJO : BLANCO, d.pos.x + Math.cos(a) * radio, d.pos.y + 0.1,
                    d.pos.z + Math.sin(a) * radio, 1, 0, 0.05, 0, 0.01);
        }
    }

    private static void escombros(ServerLevel level, Dato d, int cantidad, double velocidad) {
        BlockState suelo = level.getBlockState(BlockPos.containing(d.pos.x, d.pos.y - 0.1, d.pos.z));
        if (suelo.isAir()) suelo = Blocks.SNOW_BLOCK.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, suelo),
                d.pos.x, d.pos.y + 0.1, d.pos.z, cantidad, 0.55, 0.08, 0.55, velocidad);
    }

    static void cancelar(UUID id) {
        Dato d = activos.remove(id);
        if (d != null) d.mano.discard();
    }

    static boolean eliminaba(UUID id) {
        Dato d = activos.get(id);
        return d != null && d.eliminar;
    }

    static void limpiar() {
        activos.values().forEach(d -> d.mano.discard());
        activos.clear();
        veces.clear();
        protegidos.clear();
    }
}
