package com.ikorex.laberinto;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** Panel del operador para marcar el mapa con clics (/laberinto panel). */
final class Panel extends Screen {
    /** Mismo orden que en el servidor. Los primeros 6 son obligatorios. */
    private static final String[] PUNTOS = {"Pedestal 1", "Pedestal 2", "Pedestal 3", "Candado", "Prisionero",
            "Chimenea", "Inicio", "Duende", "Muñeco", "Trampa", "Puerta falsa", "Secreto"};
    private static final String[] AYUDA = {
            "Mira el bloque del primer pedestal", "Mira el bloque del segundo pedestal", "Mira el bloque del tercer pedestal",
            "Mira el bloque de la jaula", "Párate donde estará el prisionero", "Párate en la salida",
            "Opcional: dónde aparecen jugadores", "Opcional: dónde sale un duende", "Opcional: dónde sale un muñeco",
            "Opcional: mira el suelo resbaloso", "Opcional: mira la puerta", "Opcional: mira el muro que se abre"};
    private final List<Integer> estado = new ArrayList<>();
    private List<String> textos = List.of();
    private boolean borrar;

    Panel(List<Integer> numeros, List<String> textos) {
        super(Component.literal("Panel del laberinto"));
        actualizar(numeros, textos);
    }

    /** Refresca las marcas sin cerrar la pantalla ni perder el modo borrar. */
    void actualizar(List<Integer> numeros, List<String> nuevos) {
        estado.clear();
        estado.addAll(numeros);
        textos = List.copyOf(nuevos);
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
        if (textos.size() > 0) g.drawCenteredString(font, textos.get(0), width / 2, y() + 29, Estilo.BLANCO);
        for (int i = 0; i < PUNTOS.length; i++) {
            int n = i < estado.size() ? estado.get(i) : 0;
            // rojo: obligatorio sin marcar; gris: opcional
            String marca = n > 0 ? "§a✔ " : i < 6 ? "§c✘ " : "§7○ ";
            String cuantos = i >= 6 && n > 0 ? " §7(" + n + ")" : "";
            Estilo.boton(g, bx(i), by(i), 92, 20, marca + "§f" + PUNTOS[i] + cuantos,
                    Estilo.dentro(mx, my, bx(i), by(i), 92, 20));
        }
        g.drawCenteredString(font, "§7○ = opcional", width / 2, y() + 144, Estilo.BLANCO);
        if (textos.size() > 1)
            g.drawCenteredString(font, font.plainSubstrByWidth(textos.get(1), 292), width / 2, y() + 158, Estilo.BLANCO);
        for (int i = 0; i < PUNTOS.length; i++)
            if (Estilo.dentro(mx, my, bx(i), by(i), 92, 20))
                g.renderTooltip(font, Component.literal((borrar ? "§cBorrar: §f" : "§e") + AYUDA[i]), mx, my);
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
            ClientPlayNetworking.send(new Red.Respuesta(borrar ? Red.BORRAR : Red.MARCAR, i));
            return true;
        }
        for (int i = 0; i < 4; i++) {
            if (!Estilo.dentro(mx, my, x() + 8 + i * 72, y() + 172, 68, 20)) continue;
            Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F);
            if (i == 0) {
                borrar = !borrar;
            } else if (i == 1) {
                ClientPlayNetworking.send(new Red.Respuesta(Red.DETECTAR, 0));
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
