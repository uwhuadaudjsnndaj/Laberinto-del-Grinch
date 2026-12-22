package com.ikorex.laberinto;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Animacion de inicio: telon de terciopelo, guirnalda, titulo dorado, llaves con estela y cuenta atras. */
final class Intro {
    private static final float DURA = 5F, COLA = 1.6F;
    private static final int[] LLAVES = {0xFF2838, 0x28DC60, 0xFFC828};
    private static final int[] LUCES = {0xFF2838, 0xFFC828, 0x3C8CE6, 0x28DC60};
    private static long inicio;
    private static int paso;

    static void empezar() {
        inicio = Estilo.ahora();
        paso = 0;
    }

    static boolean activa() {
        return inicio > 0 && Estilo.ahora() - inicio < (DURA + COLA) * 1000;
    }

    private static float suave(float v) {
        v = Mth.clamp(v, 0F, 1F);
        return v * v * (3F - 2F * v);
    }

    private static int mezcla(int a, int b, float v) {
        v = Mth.clamp(v, 0F, 1F);
        int r = (int) Mth.lerp(v, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(v, a >> 8 & 255, b >> 8 & 255);
        int az = (int) Mth.lerp(v, a & 255, b & 255);
        return 0xFF000000 | r << 16 | g << 8 | az;
    }

    private static void punto(GuiGraphics g, double x, double y, int tam, int color) {
        g.fill((int) x, (int) y, (int) x + tam, (int) y + tam, color);
    }

    static void dibujar(GuiGraphics g) {
        Font f = Minecraft.getInstance().font;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        float t = (Estilo.ahora() - inicio) / 1000F;
        sonidos(t);
        float cerrado = t < DURA ? suave(t / 0.55F) : 1F - suave((t - DURA - 0.15F) / 0.9F);
        telon(g, w, h, cerrado);
        if (t < DURA) {
            paisaje(g, w, h, suave((t - 0.3F) / 0.8F));
            nieve(g, w, h, t);
            guirnalda(g, w, t);
            titulo(g, f, "LABERINTO", cx, cy - 74, t - 0.6F, t, 0xFFFFFF);
            titulo(g, f, "DEL GRUÑÓN", cx, cy - 50, t - 1.1F, t - 0.25F, 0xFFC828);
            llaves(g, w, cx, cy - 6, t);
            if (t >= 2F) cuenta(g, f, cx, cy + 50, t - 2F);
            if (t >= 2.2F)
                g.drawCenteredString(f, "§fTrabajen en equipo · §e3 llaves§f · una sola salida", cx, cy + 88, Estilo.BLANCO);
        } else {
            final_(g, f, w, h, t - DURA);
        }
    }

    /** Dos cortinas con pliegues, borde dorado y flecos. */
    private static void telon(GuiGraphics g, int w, int h, float cerrado) {
        int lado = (int) Math.ceil(w / 2F * cerrado);
        if (lado <= 0) return;
        for (int x = 0; x < lado; x += 3) {
            float pliegue = 0.5F + 0.5F * Mth.sin((lado - x) * 0.21F);
            int color = mezcla(0x3A0611, 0x9B1B30, pliegue);
            int fin = Math.min(x + 3, lado);
            g.fill(x, 0, fin, h, color);
            g.fill(w - fin, 0, w - x, h, color);
        }
        g.fill(lado - 3, 0, lado, h, Estilo.ORO);
        g.fill(w - lado, 0, w - lado + 3, h, Estilo.ORO);
        for (int y = 6; y < h; y += 12) {
            g.fill(lado - 5, y, lado - 3, y + 5, 0xFFB8860B);
            g.fill(w - lado + 3, y, w - lado + 5, y + 5, 0xFFB8860B);
        }
    }

    /** Colinas nevadas y pinos que suben desde abajo. */
    private static void paisaje(GuiGraphics g, int w, int h, float v) {
        int baja = (int) ((1F - v) * 70);
        for (int x = 0; x < w; x += 4) {
            int alto = (int) (16 + 7 * Math.sin(x * 0.025) + 4 * Math.sin(x * 0.071));
            g.fill(x, h - alto + baja, x + 4, h, 0xFFE8F0FA);
        }
        int[] pinos = {22, 52, w - 58, w - 26};
        for (int i = 0; i < pinos.length; i++) {
            int x = pinos[i], base = h - 14 + baja, pisos = i % 3 == 0 ? 5 : 4;
            g.fill(x - 2, base - 6, x + 2, base, 0xFF5A3A20);
            for (int p = 0; p < pisos; p++)
                for (int fila = 0; fila < 9; fila++) {
                    int ancho = 3 + fila + (pisos - 1 - p) * 3;
                    int y = base - 6 - (pisos - p) * 7 + fila;
                    g.fill(x - ancho, y, x + ancho, y + 1, fila < 2 ? 0xFF3C9146 : 0xFF1E6934);
                }
        }
    }

    private static void nieve(GuiGraphics g, int w, int h, float t) {
        for (int i = 0; i < 110; i++) {
            double x = (i * 97 + Math.sin(t * 1.7 + i) * 9 + w) % w;
            double y = (i * 53 + t * (18 + i % 5 * 12)) % h;
            punto(g, x, y, i % 11 == 0 ? 2 : 1, i % 3 == 0 ? 0xE0FFFFFF : 0x90FFFFFF);
        }
    }

    private static void guirnalda(GuiGraphics g, int w, float t) {
        int sube = (int) ((1F - suave((t - 0.4F) / 0.6F)) * -40);
        for (int x = 0; x < w; x += 2) {
            int y = sube + 4 + (int) (12 * Math.abs(Math.sin(x * Math.PI / 100)));
            g.fill(x, y, x + 3, y + 4, x % 6 == 0 ? 0xFF3C9146 : 0xFF1E6934);
            if (x % 20 == 10) {
                int color = LUCES[(x / 20 + (int) (t * 3)) % 4];
                g.fill(x - 1, y + 3, x + 4, y + 10, 0x40000000 | color);
                g.fill(x, y + 4, x + 3, y + 8, 0xFF000000 | color);
            }
        }
    }

    /** Las letras caen con rebote y despues las recorre un brillo. */
    private static void titulo(GuiGraphics g, Font f, String texto, int cx, int y, float t, float total, int color) {
        float escala = 2.6F;
        float x = cx - f.width("§l" + texto) * escala / 2F;
        float brillo = ((total - 2.4F) % 1.8F) * 11F;
        for (int i = 0; i < texto.length(); i++) {
            String c = "§l" + texto.charAt(i);
            float v = Mth.clamp((t - i * 0.06F) / 0.45F, 0F, 1F);
            if (v > 0F) {
                float caida = (1F - suave(v)) * -70F + Mth.sin(v * Mth.PI) * 8F;
                int tinte = mezcla(color, 0xFFF6C0, total > 2.4F ? 1F - Math.abs(brillo - i) / 2F : 0F);
                g.pose().pushPose();
                g.pose().translate(x, y + caida, 200);
                g.pose().scale(escala, escala, 1F);
                g.drawString(f, c, 1, 1, 0xFF5E0C1B, false);
                g.drawString(f, c, 0, 0, tinte, false);
                g.pose().popPose();
            }
            x += f.width(c) * escala;
        }
    }

    /** Tres llaves que entran en orbita dejando estela y al final se unen en el centro. */
    private static void llaves(GuiGraphics g, int w, int cx, int cy, float t) {
        if (t < 1.3F) return;
        float llega = suave((t - 1.3F) / 0.9F), une = suave((t - 4.35F) / 0.6F);
        for (int i = 0; i < 3; i++) {
            for (int e = 9; e >= 1; e--) {
                float antes = t - e * 0.035F;
                double a = antes * 2.1 + i * Math.PI * 2 / 3;
                float radio = (78 + (1F - suave((antes - 1.3F) / 0.9F)) * w / 2F) * (1F - une);
                int alfa = (int) (190 * (1F - e / 10F));
                punto(g, cx + Math.cos(a) * radio, cy + Math.sin(a) * radio * 0.24, e < 4 ? 3 : 2, alfa << 24 | LLAVES[i]);
            }
            double a = t * 2.1 + i * Math.PI * 2 / 3;
            float radio = (78 + (1F - llega) * w / 2F) * (1F - une);
            g.pose().pushPose();
            g.pose().translate(cx + Math.cos(a) * radio, cy + Math.sin(a) * radio * 0.24, 0);
            float tam = 1.8F + 0.35F * (float) Math.sin(a) + une * 0.6F;
            g.pose().scale(tam, tam, 1F);
            g.renderItem(new ItemStack(Interfaz.llave(i)), -8, -8);
            g.pose().popPose();
        }
    }

    /** 3, 2, 1 dentro de un anillo que se vacia, con onda en cada numero. */
    private static void cuenta(GuiGraphics g, Font f, int cx, int cy, float t) {
        int n = 3 - Math.min(2, (int) t);
        float frac = t % 1F;
        for (int i = 0; i < 48; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 24;
            boolean lleno = i / 48F < 1F - frac;
            punto(g, cx + Math.cos(a) * 24 - 1, cy + Math.sin(a) * 24 - 1, 3, lleno ? Estilo.ORO : 0x50FFFFFF);
        }
        if (frac < 0.45F) {
            float radio = 26 + frac * 110;
            int alfa = (int) (200 * (1F - frac / 0.45F));
            for (int i = 0; i < 72; i++) {
                double a = i * Math.PI / 36;
                punto(g, cx + Math.cos(a) * radio, cy + Math.sin(a) * radio * 0.6, 2, alfa << 24 | 0xFFF6C0);
            }
        }
        float escala = 5F - suave(frac * 3.5F) * 1.8F;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 300);
        g.pose().scale(escala, escala, 1F);
        g.drawCenteredString(f, "§l" + n, 0, -4, 0xFFFFF6C0);
        g.pose().popPose();
    }

    /** Destello, estallido de confeti y ¡CORRE! mientras se abre el telon. */
    private static void final_(GuiGraphics g, Font f, int w, int h, float a) {
        int cx = w / 2, cy = h / 2;
        for (int i = 0; i < 90; i++) {
            double ang = i * 2.39996, vel = 70 + i * 37 % 160;
            double x = cx + Math.cos(ang) * vel * a, y = cy - 8 + Math.sin(ang) * vel * a + 90 * a * a;
            int alfa = (int) (255 * Mth.clamp(1.5F - a, 0F, 1F));
            if (alfa > 8) punto(g, x, y, i % 4 == 0 ? 4 : 2, alfa << 24 | LUCES[i % 4]);
        }
        float escala = 3F + suave(a / 0.25F) * 2F + a * 0.3F;
        int alfa = (int) (255 * (1F - suave((a - 1.15F) / 0.45F)));
        if (alfa > 8) {
            g.pose().pushPose();
            g.pose().translate(cx, cy - 8, 300);
            g.pose().scale(escala, escala, 1F);
            g.drawCenteredString(f, "§l¡CORRE!", 0, -4, alfa << 24 | 0x40FF80);
            g.pose().popPose();
        }
        if (a < 0.35F) g.fill(0, 0, w, h, Estilo.alfa(0xFFFFFF, 0.9F * (1F - a / 0.35F)));
    }

    private static void sonidos(float t) {
        float[] cuando = {0F, 0.6F, 1.3F, 2F, 3F, 4F, 4.4F, DURA};
        while (paso < cuando.length && t >= cuando[paso]) {
            if (paso == 0) Estilo.sonar(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6F);
            else if (paso == 1) Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
            else if (paso == 2) Estilo.sonar(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.3F);
            else if (paso < 6) Estilo.sonar(SoundEvents.BELL_BLOCK, 0.7F + (paso - 3) * 0.2F);
            else if (paso == 6) Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F);
            else Estilo.sonar(SoundEvents.PLAYER_LEVELUP, 1.2F);
            paso++;
        }
    }
}
