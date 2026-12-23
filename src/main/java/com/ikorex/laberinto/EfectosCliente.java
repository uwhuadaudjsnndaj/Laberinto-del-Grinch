package com.ikorex.laberinto;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Hace que el jugador agarrado se hunda en el suelo y se vea a si mismo. */
public class EfectosCliente {
    private static CameraType camaraAntes;
    private static boolean desplazado;

    /** Manos activas: se buscan una vez por tick, no en cada fotograma. */
    private static final java.util.List<ManoSombra> MANOS = new java.util.ArrayList<>();

    private static ManoSombra manoDe(Entity jugador) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || jugador == null) return null;
        for (ManoSombra m : MANOS)
            if (!m.isRemoved() && m.level() == mc.level && m.victima() == jugador.getId()) return m;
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
        pila.mulPose(Axis.YP.rotationDegrees(ManoSombra.giro(t)));
        pila.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 1.4F) * 11F * fuerza));
        pila.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 1.9F) * 7F * fuerza));
        desplazado = true;
    }

    public static void despues(PoseStack pila) {
        if (!desplazado) return;
        desplazado = false;
        pila.popPose();
    }

    private static float momento, fundido;

    static boolean agarrado() {
        return manoDe(Minecraft.getInstance().player) != null;
    }

    /** Barras de cine, borde rojo y fundido a negro durante el arrastre. */
    static void dibujar(GuiGraphics g) {
        ManoSombra m = manoDe(Minecraft.getInstance().player);
        int w = g.guiWidth(), h = g.guiHeight();
        if (m == null) {
            // al despertar, la pantalla vuelve poco a poco desde negro
            if (fundido > 0.01F) g.fill(0, 0, w, h, Estilo.alfa(0, fundido));
            return;
        }
        float t = momento = m.tickCount;
        int barra = (int) (h * 0.12F * Mth.clamp(t / 16F, 0F, 1F));
        float latido = 0.75F + 0.25F * Mth.sin(t * 0.55F);
        for (int i = 0; i < 12; i++) {
            int c = Estilo.alfa(0x70000A, Mth.clamp(t / ManoSombra.AGARRE, 0F, 1F) * latido * (12 - i) / 16F);
            g.fill(i * 5, 0, i * 5 + 5, h, c);
            g.fill(w - i * 5 - 5, 0, w - i * 5, h, c);
        }
        fundido = Mth.clamp((t - (ManoSombra.TRAGADO - 8)) / 12F, 0F, 1F);
        if (fundido > 0F) g.fill(0, 0, w, h, Estilo.alfa(0, fundido));
        float destello = ManoSombra.impacto(t, ManoSombra.GOLPE, 5F);
        if (destello > 0F) g.fill(0, 0, w, h, Estilo.alfa(0xFFFFFF, destello * 0.7F));
        g.fill(0, 0, w, barra, 0xFF000000);
        g.fill(0, h - barra, w, h, 0xFF000000);
        if (momento > ManoSombra.AGARRE)
            g.drawCenteredString(Minecraft.getInstance().font,
                    momento < ManoSombra.GOLPE ? "§4§lNO TE SUELTA..." : "§4§lAL FONDO...", w / 2, h - barra / 2 - 4, Estilo.BLANCO);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        MANOS.clear();
        if (mc.level != null)
            for (Entity en : mc.level.entitiesForRendering())
                if (en instanceof ManoSombra m) MANOS.add(m);
        if (manoDe(mc.player) == null) fundido = Math.max(0F, fundido - 0.05F);
        // si te agarran jugando, se cierra el mini juego
        else if (mc.screen instanceof MiniJuego) mc.setScreen(null);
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
        float golpe = Math.max(ManoSombra.impacto(t, ManoSombra.CERRADA, 5F),
                ManoSombra.impacto(t, ManoSombra.GOLPE, 8F) * 1.5F);
        float fuerza = 0.8F + ManoSombra.forcejeo(t) * 2F + golpe * 7F;
        pila.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 2.3F) * fuerza));
        pila.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 3.7F) * golpe * 4F));
    }
}
