package com.ikorex.laberinto;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Recibe los mensajes del servidor y dibuja el HUD. */
public class Interfaz {
    private static List<Integer> hud;
    private static List<String> nombres;
    private static long hudRecibido;

    static void registrar() {
        HudRenderCallback.EVENT.register((g, delta) -> {
            if (Minecraft.getInstance().options.hideGui) return;
            if (Intro.activa()) {
                Intro.dibujar(g);
                return;
            }
            boolean agarrado = EfectosCliente.agarrado();
            if (!agarrado) {
                marcador(g);
                guia(g);
            }
            EfectosCliente.dibujar(g);
            if (!agarrado) Avisos.dibujar(g);
        });
    }

    static void recibir(Red.Mensaje m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.tipo() == Red.HUD) {
            hud = m.numeros();
            nombres = m.textos();
            hudRecibido = System.currentTimeMillis();
        } else if (m.tipo() == Red.TUTORIAL) {
            mc.setScreen(new Tutorial());
        } else if (m.tipo() == Red.PANEL) {
            mc.setScreen(new Panel(m.numeros()));
        } else if (m.tipo() == Red.INTRO) {
            mc.setScreen(null);
            Avisos.limpiar();
            Intro.empezar();
        } else if (m.tipo() == Red.FINAL) {
            hud = null;
            Avisos.limpiar();
            mc.setScreen(new Resultados(m.textos(), m.numeros().get(0), m.numeros().get(1), m.numeros().get(2)));
        } else if (m.tipo() == Red.CERRAR) {
            if (mc.screen instanceof MiniJuego) mc.setScreen(null);
        } else if (m.tipo() == Red.JUEGO) {
            mc.setScreen(MiniJuego.crear(m.numeros().get(0), m.numeros().get(1)));
        } else {
            Avisos.recibir(m.textos(), m.numeros().get(0), m.numeros().get(1));
        }
    }

    private static boolean vigente() {
        // el servidor lo envia cada medio segundo: si deja de llegar, ya no cuenta
        return hud != null && hud.size() >= 14 && System.currentTimeMillis() - hudRecibido < 1500;
    }

    static Item llave(int i) {
        return i == 0 ? LaberintoMod.LLAVE_ROJA : i == 1 ? LaberintoMod.LLAVE_VERDE : LaberintoMod.LLAVE_DORADA;
    }

    /** Barra superior: las 3 llaves, quien las lleva y el contador de la purga. */
    private static void marcador(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!vigente()) return;
        Font f = mc.font;
        int cx = g.guiWidth() / 2, x = cx - 116;
        int entregadas = 0;
        for (int i = 0; i < 3; i++) if (hud.get(i) == 2) entregadas++;
        boolean purga = hud.get(5) > 0;
        Estilo.caja(g, x, 3, 232, purga ? 64 : 45, purga ? Estilo.ROJO : Estilo.ORO, 0xD80B1420);
        g.fill(x + 8, 4, x + 224, 5, 0x50FFFFFF);
        g.drawCenteredString(f, "§6✦ §f§lLLAVES §e" + entregadas + "/3 §6✦", cx, 7, Estilo.BLANCO);
        for (int i = 0; i < 3; i++) {
            int e = hud.get(i), sx = x + 4 + i * 75;
            Estilo.caja(g, sx, 18, 73, 26, e == 2 ? Estilo.VERDE : e == 1 ? Estilo.ORO : 0xFF4A5568,
                    e == 2 ? 0x702ECC71 : e == 1 ? 0x60FFCD2D : 0x50000000);
            g.renderItem(new ItemStack(llave(i)), sx + 3, 23);
            if (e == 0) {
                g.drawString(f, "§7Perdida", sx + 22, 27, Estilo.BLANCO);
                continue;
            }
            String n = nombres.get(i);
            Estilo.cabeza(g, n, sx + 21, 22, 10);
            g.drawString(f, f.plainSubstrByWidth(n, 36), sx + 34, 23, Estilo.BLANCO);
            g.drawString(f, e == 2 ? "§a✔ Entregada" : "§eLa lleva", sx + 21, 34, Estilo.BLANCO);
        }
        if (!purga) return;
        int queda = hud.get(4), seg = (queda + 19) / 20;
        boolean cerrada = hud.get(6) == 1;
        float p = Mth.clamp((float) queda / hud.get(5), 0F, 1F);
        float latido = 0.75F + 0.25F * Mth.sin(Estilo.ahora() / (seg <= 10 ? 80F : 220F));
        g.drawCenteredString(f, cerrada ? "§4§l☠ CHIMENEA CERRADA ☠"
                : "§c§l☠ PURGA §f" + String.format("%d:%02d", seg / 60, seg % 60) + " §7· §a" + hud.get(7) + "/" + hud.get(8)
                + " dentro §7· §e" + hud.get(9) + " fuera", cx, 47, Estilo.BLANCO);
        g.fill(x + 8, 58, x + 224, 63, 0xFF2A0A10);
        g.fill(x + 8, 58, x + 8 + (int) (216 * p), 63, Estilo.alfa(0xFF2838, latido));
    }

    /** Solo aparece si llevas una llave (hacia el prisionero) o si la chimenea ya abrio. */
    private static void guia(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!vigente() || mc.player == null || hud.get(10) == 0 || hud.get(13) == 0 || hud.get(6) == 1) return;
        double dx = hud.get(11) + 0.5 - mc.player.getX(), dz = hud.get(12) + 0.5 - mc.player.getZ();
        float angulo = Mth.wrapDegrees((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90) - mc.player.getYRot());
        String[] flechas = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
        String flecha = flechas[Math.floorMod(Math.round(angulo / 45F), 8)];
        boolean chimenea = hud.get(5) > 0;
        int y = g.guiHeight() / 2 - 30;
        Estilo.caja(g, 6, y, 84, 52, chimenea ? Estilo.ROJO : Estilo.ORO, 0xD80B1420);
        g.pose().pushPose();
        g.pose().translate(48, y + 5, 0);
        g.pose().scale(2.2F, 2.2F, 1F);
        g.drawCenteredString(mc.font, "§e§l" + flecha, 0, 0, Estilo.BLANCO);
        g.pose().popPose();
        g.drawCenteredString(mc.font, chimenea ? "§cChimenea" : "§6Prisionero", 48, y + 27, Estilo.BLANCO);
        g.drawCenteredString(mc.font, "§f" + (int) Math.sqrt(dx * dx + dz * dz) + " m", 48, y + 39, Estilo.BLANCO);
    }
}
