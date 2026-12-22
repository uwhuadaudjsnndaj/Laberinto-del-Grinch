package com.ikorex.laberinto;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Menu final: podio, lista de sobrevivientes y quienes consiguieron las llaves. */
final class Resultados extends Screen {
    private final List<String> llaveros, ganadores;
    private final int puesto, eliminados;
    private final long inicio = Estilo.ahora();
    private int pagina;

    Resultados(List<String> textos, int puesto, int eliminados) {
        super(Component.literal("Resultados"));
        llaveros = textos.subList(0, 3);
        ganadores = textos.subList(3, textos.size());
        this.puesto = puesto;
        this.eliminados = eliminados;
    }

    @Override
    protected void init() {
        Estilo.sonar(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1F);
    }

    private int x() {
        return width / 2 - 155;
    }

    private int y() {
        return height / 2 - 116;
    }

    private int paginas() {
        return Math.max(1, (ganadores.size() - 3 + 7) / 8);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g, mx, my, parcial);
        int x = x(), y = y(), cx = width / 2;
        float t = (Estilo.ahora() - inicio) / 1000F;
        Estilo.panel(g, x, y, 310, 232, puesto > 0 ? "§6§l★ ¡SOBREVIVISTE! Puesto #" + puesto + " ★" : "§c§lFIN DEL JUEGO");
        g.drawCenteredString(font, "§a" + ganadores.size() + " escaparon §7· §c" + eliminados + " eliminados", cx, y + 27, Estilo.BLANCO);

        // podio: 2º, 1º, 3º suben desde abajo
        int[] orden = {1, 0, 2}, alto = {30, 44, 20}, color = {0xFFB8C2D1, 0xFFFFCD2D, 0xFFCD7F32};
        for (int col = 0; col < 3; col++) {
            int i = orden[col];
            if (i >= ganadores.size()) continue;
            int px = cx - 112 + col * 76, base = y + 126;
            float v = Mth.clamp((t - 0.3F - (2 - i) * 0.4F) / 0.5F, 0F, 1F);
            int a = (int) (alto[col] * v);
            g.fill(px + 4, base - a, px + 68, base, Estilo.alfa(color[col], 0.85F));
            g.fill(px + 4, base - a, px + 68, base - a + 2, Estilo.BLANCO);
            if (v < 1F) continue;
            g.drawCenteredString(font, "§l" + (i + 1) + "º", px + 36, base - a + 6, Estilo.BLANCO);
            Estilo.cabeza(g, ganadores.get(i), px + 26, base - a - 34, 20);
            g.drawCenteredString(font, font.plainSubstrByWidth(ganadores.get(i), 72), px + 36, base - a - 11, Estilo.BLANCO);
        }
        if (ganadores.isEmpty()) g.drawCenteredString(font, "§7Nadie logró escapar", cx, y + 86, Estilo.BLANCO);

        // resto de sobrevivientes, 8 por pagina
        for (int k = 0; k < 8; k++) {
            int i = 3 + pagina * 8 + k;
            if (i >= ganadores.size()) break;
            int lx = x + 12 + (k % 2) * 148, ly = y + 132 + (k / 2) * 13;
            g.drawString(font, "§7" + (i + 1) + ".", lx, ly + 1, Estilo.BLANCO);
            Estilo.cabeza(g, ganadores.get(i), lx + 22, ly, 9);
            g.drawString(font, ganadores.get(i), lx + 36, ly + 1, Estilo.BLANCO);
        }

        g.fill(x + 12, y + 186, x + 298, y + 187, 0x60FFCD2D);
        for (int i = 0; i < 3; i++) {
            int sx = x + 12 + i * 98;
            g.renderItem(new ItemStack(Interfaz.llave(i)), sx, y + 190);
            String n = llaveros.get(i);
            g.drawString(font, n.isEmpty() ? "§8Nadie" : font.plainSubstrByWidth(n, 74), sx + 19, y + 194, Estilo.BLANCO);
        }
        Estilo.boton(g, cx - 40, y + 209, 80, 18, "Cerrar", Estilo.dentro(mx, my, cx - 40, y + 209, 80, 18));
        if (paginas() > 1)
            Estilo.boton(g, x + 220, y + 209, 78, 18, "Más " + (pagina + 1) + "/" + paginas(),
                    Estilo.dentro(mx, my, x + 220, y + 209, 78, 18));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        if (Estilo.dentro(mx, my, width / 2 - 40, y() + 209, 80, 18)) {
            onClose();
            return true;
        }
        if (paginas() > 1 && Estilo.dentro(mx, my, x() + 220, y() + 209, 78, 18)) {
            pagina = (pagina + 1) % paginas();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
