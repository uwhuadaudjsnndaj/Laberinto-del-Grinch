package com.ikorex.laberinto;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** Panel del operador para marcar el mapa con clics (/laberinto panel). */
final class Panel extends Screen {
    /** comando, nombre. Los primeros 12 siguen el orden de los datos que manda el servidor. */
    private static final String[][] PUNTOS = {
            {"pedestal1", "Pedestal 1"}, {"pedestal2", "Pedestal 2"}, {"pedestal3", "Pedestal 3"},
            {"candado", "Candado"}, {"prisionero", "Prisionero"}, {"chimenea", "Chimenea"},
            {"inicio", "Inicio"}, {"duende", "Duende"}, {"muneco", "Muñeco"},
            {"trampa", "Trampa"}, {"puertafalsa", "Puerta falsa"}, {"secreto", "Secreto"}};
    private final List<Integer> estado;
    private boolean borrar;

    Panel(List<Integer> estado) {
        super(Component.literal("Panel del laberinto"));
        this.estado = new ArrayList<>(estado);
    }

    private int x() {
        return width / 2 - 150;
    }

    private int y() {
        return height / 2 - 100;
    }

    private int bx(int i) {
        return x() + 8 + (i % 3) * 96;
    }

    private int by(int i) {
        return y() + 44 + (i / 3) * 24;
    }

    private String[] abajo() {
        return new String[]{borrar ? "§cModo: borrar" : "§aModo: marcar", "Detectar", "§aIniciar", "§cDetener"};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g, mx, my, parcial);
        Estilo.panel(g, x(), y(), 300, 200, "§6§lMARCAR EL MAPA");
        g.drawCenteredString(font, "§7Bloques: míralos antes de abrir. Lugares: párate encima.",
                width / 2, y() + 29, Estilo.BLANCO);
        for (int i = 0; i < PUNTOS.length; i++) {
            int n = i < estado.size() ? estado.get(i) : 0;
            String marca = n == 0 ? "§c✘ " : "§a✔ ";
            String cuantos = i >= 6 && n > 0 ? " §7(" + n + ")" : "";
            Estilo.boton(g, bx(i), by(i), 92, 20, marca + "§f" + PUNTOS[i][1] + cuantos,
                    Estilo.dentro(mx, my, bx(i), by(i), 92, 20));
        }
        String[] t = abajo();
        for (int i = 0; i < t.length; i++)
            Estilo.boton(g, x() + 8 + i * 72, y() + 172, 68, 20, t[i],
                    Estilo.dentro(mx, my, x() + 8 + i * 72, y() + 172, 68, 20));
    }

    private void comando(String c) {
        minecraft.player.connection.sendCommand(c);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        for (int i = 0; i < PUNTOS.length; i++) {
            if (!Estilo.dentro(mx, my, bx(i), by(i), 92, 20)) continue;
            Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
            comando("laberinto " + (borrar ? "borrar " : "marcar ") + PUNTOS[i][0]);
            comando("laberinto panel"); // refresca las marcas
            return true;
        }
        for (int i = 0; i < 4; i++) {
            if (!Estilo.dentro(mx, my, x() + 8 + i * 72, y() + 172, 68, 20)) continue;
            Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F);
            if (i == 0) {
                borrar = !borrar;
            } else if (i == 1) {
                comando("laberinto detectar");
                comando("laberinto panel");
            } else {
                onClose();
                comando(i == 2 ? "laberinto iniciar" : "laberinto detener");
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
