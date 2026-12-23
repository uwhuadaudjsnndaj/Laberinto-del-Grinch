package com.ikorex.laberinto;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

/** Colores y piezas comunes de todas las pantallas. */
final class Estilo {
    static final int ORO = 0xFFFFCD2D, ROJO = 0xFFD7263D, VERDE = 0xFF2ECC71, BLANCO = 0xFFFFFFFF;

    static long ahora() {
        return System.currentTimeMillis();
    }

    static int alfa(int color, float a) {
        int v = Math.max(0, Math.min(255, (int) (a * 255)));
        return (color & 0xFFFFFF) | (v << 24);
    }

    /** Rectangulo con esquinas recortadas y borde. */
    static void caja(GuiGraphics g, int x, int y, int ancho, int alto, int borde, int fondo) {
        g.fill(x + 2, y, x + ancho - 2, y + 1, borde);
        g.fill(x + 2, y + alto - 1, x + ancho - 2, y + alto, borde);
        g.fill(x, y + 2, x + 1, y + alto - 2, borde);
        g.fill(x + ancho - 1, y + 2, x + ancho, y + alto - 2, borde);
        g.fill(x + 1, y + 1, x + 2, y + 2, borde);
        g.fill(x + ancho - 2, y + 1, x + ancho - 1, y + 2, borde);
        g.fill(x + 1, y + alto - 2, x + 2, y + alto - 1, borde);
        g.fill(x + ancho - 2, y + alto - 2, x + ancho - 1, y + alto - 1, borde);
        g.fill(x + 2, y + 1, x + ancho - 2, y + 2, fondo);
        g.fill(x + 1, y + 2, x + ancho - 1, y + alto - 2, fondo);
        g.fill(x + 2, y + alto - 2, x + ancho - 2, y + alto - 1, fondo);
    }

    /** Panel principal con cabecera y nieve. */
    static void panel(GuiGraphics g, int x, int y, int ancho, int alto, String titulo) {
        caja(g, x - 3, y - 3, ancho + 6, alto + 6, ORO, 0xF0101820);
        g.fillGradient(x, y, x + ancho, y + alto, 0xF0143D2B, 0xF0081712);
        g.fillGradient(x, y, x + ancho, y + 22, 0xFF9B1B30, 0xFF5E0C1B);
        g.fill(x, y + 22, x + ancho, y + 23, ORO);
        float t = ahora() % 3600000L / 50F;
        for (int i = 0; i < 26; i++) {
            int nx = x + (i * 47) % (ancho - 2);
            int ny = y + 24 + (int) ((i * 31 + t * (0.4F + i % 3 * 0.2F)) % (alto - 27));
            g.fill(nx, ny, nx + 1, ny + 1, 0x70FFFFFF);
        }
        // cinta de baston de caramelo y esquinas con adornos
        int corre = (int) (ahora() / 90L % 12L);
        for (int i = -12 + corre; i < ancho; i += 12) {
            int de = Math.max(0, i), a = Math.min(ancho, i + 6);
            if (a > de) g.fill(x + de, y + alto - 2, x + a, y + alto, ROJO);
        }
        for (int i = 0; i < 4; i++) {
            int cx = i % 2 == 0 ? x - 5 : x + ancho - 1, cy = i < 2 ? y - 5 : y + alto - 1;
            caja(g, cx, cy, 6, 6, BLANCO, i % 3 == 0 ? ROJO : VERDE);
        }
        g.drawCenteredString(Minecraft.getInstance().font, titulo, x + ancho / 2, y + 7, BLANCO);
    }

    static void boton(GuiGraphics g, int x, int y, int ancho, int alto, String texto, boolean encima) {
        if (encima) g.fill(x - 1, y - 1, x + ancho + 1, y + alto + 1, 0x60FFCD2D);
        caja(g, x, y, ancho, alto, encima ? BLANCO : ORO, encima ? 0xFFB8273F : 0xFF7A0F1E);
        g.fill(x + 3, y + 2, x + ancho - 3, y + 4, 0x30FFFFFF);
        g.drawCenteredString(Minecraft.getInstance().font, texto, x + ancho / 2, y + (alto - 8) / 2, BLANCO);
    }

    static boolean dentro(double mx, double my, int x, int y, int ancho, int alto) {
        return mx >= x && mx < x + ancho && my >= y && my < y + alto;
    }

    static void sonar(SoundEvent sonido, float tono) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sonido, tono));
    }

    /** Cara del jugador; si no se conoce su skin, un cuadro neutro. */
    static void cabeza(GuiGraphics g, String nombre, int x, int y, int tam) {
        var conexion = Minecraft.getInstance().getConnection();
        var info = conexion == null ? null : conexion.getPlayerInfo(nombre);
        if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x, y, tam);
        else g.fill(x, y, x + tam, y + tam, 0xFF6B7280);
    }
}
