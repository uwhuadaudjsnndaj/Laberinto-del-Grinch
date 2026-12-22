package com.ikorex.laberinto;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Mensajes propios del mod: carteles, notas, peligro y avisos laterales. */
final class Avisos {
    private record Aviso(List<String> textos, long inicio, long dura) {
        boolean vivo() {
            return Estilo.ahora() - inicio < dura;
        }

        /** 0 a 1 con entrada y salida suaves. */
        float fuerza() {
            long t = Estilo.ahora() - inicio;
            float a = Math.max(0F, Math.min(1F, Math.min(t / 300F, (dura - t) / 350F)));
            return a * a * (3F - 2F * a);
        }
    }

    private static Aviso grande, nota, peligro;
    private static final List<Aviso> lateral = new ArrayList<>();

    static void limpiar() {
        grande = nota = peligro = null;
        lateral.clear();
    }

    static void recibir(List<String> textos, int estilo, int segundos) {
        Aviso a = new Aviso(textos, Estilo.ahora(), segundos * 1000L);
        if (estilo == Red.GRANDE) grande = a;
        else if (estilo == Red.NOTA) nota = a;
        else if (estilo == Red.PELIGRO) peligro = a;
        else {
            lateral.add(a);
            if (lateral.size() > 4) lateral.remove(0);
        }
    }

    static void dibujar(GuiGraphics g) {
        Font f = Minecraft.getInstance().font;
        int w = g.guiWidth(), h = g.guiHeight();
        if (peligro != null && peligro.vivo()) {
            float a = peligro.fuerza() * (0.7F + 0.3F * (float) Math.sin(Estilo.ahora() / 110.0));
            for (int i = 0; i < 10; i++) {
                int c = Estilo.alfa(0xD7263D, a * (10 - i) / 22F);
                g.fill(i * 3, 0, i * 3 + 3, h, c);
                g.fill(w - i * 3 - 3, 0, w - i * 3, h, c);
            }
            g.drawCenteredString(f, peligro.textos().get(0), w / 2, h - 75, Estilo.BLANCO);
        }
        if (grande != null && grande.vivo()) {
            float a = grande.fuerza();
            int y = Math.max(h / 4, 76);
            // cinta que se abre desde el centro y se desvanece en los bordes
            int mitad = (int) (150 * a);
            for (int i = 0; i < 12; i++) {
                int ancho = mitad * (12 - i) / 12;
                g.fill(w / 2 - ancho, y, w / 2 + ancho, y + 40, Estilo.alfa(0x081018, 0.14F * a));
                g.fill(w / 2 - ancho, y, w / 2 + ancho, y + 1, Estilo.alfa(0xFFCD2D, 0.12F * a));
                g.fill(w / 2 - ancho, y + 39, w / 2 + ancho, y + 40, Estilo.alfa(0xFFCD2D, 0.12F * a));
            }
            if (a > 0.4F) {
                float escala = 1.8F + (1F - a) * 0.8F;
                g.pose().pushPose();
                g.pose().translate(w / 2F, y + 7, 0);
                g.pose().scale(escala, escala, 1F);
                g.drawCenteredString(f, grande.textos().get(0), 0, 0, Estilo.BLANCO);
                g.pose().popPose();
                if (grande.textos().size() > 1)
                    g.drawCenteredString(f, grande.textos().get(1), w / 2, y + 28, Estilo.BLANCO);
            }
        }
        if (nota != null && nota.vivo()) {
            String t = nota.textos().get(0);
            int ancho = f.width(t) + 34;
            int y = h - 62 - (int) (10 * nota.fuerza());
            Estilo.caja(g, w / 2 - ancho / 2, y - 27, ancho, 19, Estilo.ORO, 0xE00B1420);
            g.drawString(f, "§6✦", w / 2 - ancho / 2 + 6, y - 21, Estilo.BLANCO);
            g.drawString(f, "§6✦", w / 2 + ancho / 2 - 11, y - 21, Estilo.BLANCO);
            g.drawCenteredString(f, t, w / 2, y - 21, Estilo.BLANCO);
        }
        lateral.removeIf(x -> !x.vivo());
        for (int i = 0; i < lateral.size(); i++) {
            Aviso x = lateral.get(i);
            String t = x.textos().get(0);
            int ancho = f.width(t) + 20;
            int px = w - (int) ((ancho + 6) * x.fuerza()), py = 74 + i * 21;
            Estilo.caja(g, px, py, ancho, 18, 0xFF2B3A55, 0xE00B1420);
            g.fill(px + 2, py + 3, px + 5, py + 15, Estilo.ROJO);
            g.drawString(f, t, px + 11, py + 5, Estilo.BLANCO);
        }
    }
}
