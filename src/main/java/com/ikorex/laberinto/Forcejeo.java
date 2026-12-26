package com.ikorex.laberinto;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Mini juego para soltarse de la mano: pulsar ESPACIO o hacer clic muy rapido. */
final class Forcejeo extends Screen {
    private static final int TIEMPO = 100, ESPACIO = 32;
    private final float fuerza;
    private float barra = 0.15F;
    private int reloj, golpe = -10, fin = -1;
    private boolean libre, pulsada;

    Forcejeo(int vecesAtrapado) {
        super(Component.literal("Forcejeo"));
        // cada vez que te atrapan cuesta un poco mas
        fuerza = 0.085F - 0.015F * Math.min(2, vecesAtrapado);
    }

    private void tirar() {
        if (fin >= 0) return;
        barra = Math.min(1F, barra + fuerza);
        golpe = reloj;
        Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F + barra);
        if (barra >= 1F) {
            libre = true;
            fin = reloj + 24;
            ClientPlayNetworking.send(new Red.Respuesta(Red.SOLTAR, 1));
            Estilo.sonar(SoundEvents.PLAYER_LEVELUP, 1.2F);
        }
    }

    @Override
    public void tick() {
        reloj++;
        if (fin >= 0) {
            if (reloj >= fin) onClose();
            return;
        }
        barra = Math.max(0F, barra - 0.006F);
        if (reloj >= TIEMPO) {
            fin = reloj + 16;
            Estilo.sonar(SoundEvents.VILLAGER_NO, 0.7F);
        }
    }

    /** Sin fondo oscuro: se sigue viendo la mano arrastrandote. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float parcial) {
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        float t = reloj + parcial;
        int cx = width / 2, y = height - (int) (height * 0.12F) - 82;
        float pulso = Math.max(0F, 1F - (t - golpe) / 5F);
        boolean fallo = fin >= 0 && !libre;
        // tiembla con cada tiron y mas fuerte al fallar
        int dx = (int) (Math.sin(t * 2.7F) * (pulso * 4F + (fallo ? 5F : 1F)));
        Estilo.caja(g, cx - 110 + dx, y, 220, 72, libre ? Estilo.VERDE : fallo ? Estilo.ROJO : Estilo.ORO, 0xE0101820);
        String titulo = libre ? "§a§l¡TE SOLTASTE!" : fallo ? "§4§lNO PUDISTE..." : "§c§l¡SUÉLTATE!";
        g.pose().pushPose();
        g.pose().translate(cx + dx, y + 8, 0);
        float escala = 1.4F + pulso * 0.3F;
        g.pose().scale(escala, escala, 1F);
        g.drawCenteredString(font, titulo, 0, 0, Estilo.BLANCO);
        g.pose().popPose();

        // barra de fuerza
        int x = cx - 95 + dx;
        g.fill(x - 1, y + 27, x + 191, y + 41, 0xFF000000);
        int color = barra > 0.7F ? Estilo.VERDE : barra > 0.35F ? Estilo.ORO : Estilo.ROJO;
        g.fill(x, y + 28, x + (int) (190 * barra), y + 40, color);
        g.fill(x, y + 28, x + (int) (190 * barra), y + 31, 0x50FFFFFF);

        // tecla que se hunde al pulsar
        int hundida = pulso > 0.4F || (golpe < 0 && reloj % 8 < 4) ? 2 : 0;
        Estilo.caja(g, cx - 45 + dx, y + 46 + hundida, 90, 16, Estilo.BLANCO, 0xFF7A0F1E);
        g.drawCenteredString(font, "§lESPACIO / CLIC", cx + dx, y + 50 + hundida, Estilo.BLANCO);

        // tiempo restante
        float queda = Math.max(0F, 1F - t / TIEMPO);
        g.fill(cx - 100 + dx, y + 66, cx - 100 + dx + (int) (200 * queda), y + 69, Estilo.BLANCO);

        // chispas en cada tiron y explosion al liberarte
        if (libre) chispas(g, cx, y + 34, t - (fin - 24), 50, 5);
        else if (pulso > 0F) chispas(g, x + (int) (190 * barra), y + 34, (1F - pulso) * 5F, 10, 3);
    }

    private void chispas(GuiGraphics g, int x, int y, float t, int cantidad, int velocidad) {
        int[] colores = {Estilo.ORO, Estilo.ROJO, Estilo.VERDE, Estilo.BLANCO};
        for (int i = 0; i < cantidad; i++) {
            double a = i * 2.39996, v = velocidad + i % 4;
            int px = x + (int) (Math.cos(a) * v * t);
            int py = y + (int) (Math.sin(a) * v * t + 0.2F * t * t);
            g.fill(px, py, px + 3, py + 3, colores[i % 4]);
        }
    }

    @Override
    public boolean keyPressed(int tecla, int codigo, int mods) {
        if (tecla != ESPACIO) return super.keyPressed(tecla, codigo, mods);
        if (!pulsada) tirar(); // dejarla presionada no cuenta
        pulsada = true;
        return true;
    }

    @Override
    public boolean keyReleased(int tecla, int codigo, int mods) {
        if (tecla == ESPACIO) pulsada = false;
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        tirar();
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
