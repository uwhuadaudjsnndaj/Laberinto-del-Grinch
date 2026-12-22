package com.ikorex.laberinto;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Hace que el jugador agarrado se hunda en el suelo y se vea a si mismo. */
public class EfectosCliente {
    private static CameraType camaraAntes;
    private static boolean desplazado;

    private static ManoSombra manoDe(Entity jugador) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || jugador == null) return null;
        for (Entity en : mc.level.entitiesForRendering())
            if (en instanceof ManoSombra m && m.victima() == jugador.getId()) return m;
        return null;
    }

    static void registrar() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
    }

    /** Lo llama PlayerRendererMixin antes de dibujar un jugador. */
    public static void antes(Entity jugador, PoseStack pila, float parcial) {
        ManoSombra m = manoDe(jugador);
        if (m == null) return;
        float t = m.tickCount + parcial;
        float fuerza = ManoSombra.forcejeo(t);
        pila.pushPose();
        pila.translate(Mth.sin(t * 2.6F) * 0.06F * fuerza, ManoSombra.altura(t),
                Mth.cos(t * 3.1F) * 0.04F * fuerza);
        pila.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 1.4F) * 11F * fuerza));
        pila.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 1.9F) * 7F * fuerza));
        desplazado = true;
    }

    public static void despues(PoseStack pila) {
        if (!desplazado) return;
        desplazado = false;
        pila.popPose();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        boolean agarrado = mc.player != null && manoDe(mc.player) != null;
        if (agarrado && camaraAntes == null) {
            camaraAntes = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (!agarrado && camaraAntes != null) {
            mc.options.setCameraType(camaraAntes);
            camaraAntes = null;
        }
    }

    /** La camara se acerca lentamente mientras sube la mano y se abre de golpe al agarrar. */
    public static double acercar(double fov, float parcial) {
        ManoSombra m = manoDe(Minecraft.getInstance().player);
        if (m == null) return fov;
        float t = m.tickCount + parcial;
        float cerca = Mth.clamp(t / ManoSombra.AGARRE, 0F, 1F);
        float soltar = Mth.clamp((t - ManoSombra.AGARRE) / 4F, 0F, 1F);
        return fov * (1.0 - 0.28 * cerca * (1F - soltar));
    }

    public static void temblor(PoseStack pila, float parcial) {
        ManoSombra m = manoDe(Minecraft.getInstance().player);
        if (m == null) return;
        float t = m.tickCount + parcial;
        // sacudida fuerte al agarrar y en cada tiron
        float golpe = Math.max(0F, 1F - Math.abs(t - ManoSombra.CERRADA) / 5F);
        float fuerza = 0.8F + ManoSombra.forcejeo(t) * 2F + golpe * 7F;
        pila.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 2.3F) * fuerza));
        pila.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 3.7F) * golpe * 4F));
    }
}
