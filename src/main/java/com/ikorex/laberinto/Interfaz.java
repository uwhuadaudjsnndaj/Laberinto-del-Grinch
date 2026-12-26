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
            // cuando se acaba el tiempo se quitan marcador, reloj, flecha y bordes
            boolean terminado = vigente() && hud.get(6) == 1;
            if (!agarrado && !terminado) {
                alarma(g);
                marcador(g);
                guia(g);
                contador(g);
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
            if (mc.screen instanceof Panel abierto) abierto.actualizar(m.numeros(), m.textos());
            else mc.setScreen(new Panel(m.numeros(), m.textos()));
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
        } else if (m.tipo() == Red.FORCEJEO) {
            mc.setScreen(new Forcejeo(m.numeros().get(0)));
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
        g.drawCenteredString(f, cerrada ? (hud.size() > 16 && hud.get(16) == 1 ? "§4§l⌛ SIN TIEMPO ⌛" : "§4§l☠ CHIMENEA CERRADA ☠")
                : "§c§l☠ PURGA §f" + String.format("%d:%02d", seg / 60, seg % 60) + " §7· §a" + hud.get(7) + "/" + hud.get(8)
                + " dentro §7· §e" + hud.get(9) + " fuera", cx, 47, Estilo.BLANCO);
        g.fill(x + 8, 58, x + 224, 63, 0xFF2A0A10);
        g.fill(x + 8, 58, x + 8 + (int) (216 * p), 63, Estilo.alfa(0xFF2838, latido));
    }

    /** Menu abajo a la izquierda: tiempo para las llaves (5 min) y luego para la chimenea (2 min). */
    private static void contador(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!vigente() || hud.size() < 17) return;
        boolean chimenea = hud.get(5) > 0 && hud.get(16) == 0;
        int queda = chimenea ? hud.get(4) : hud.get(14), total = chimenea ? hud.get(5) : hud.get(15);
        if (total <= 0) return;
        int seg = (queda + 19) / 20;
        boolean urgente = seg <= 30;
        float latido = 0.6F + 0.4F * Mth.sin(Estilo.ahora() / (seg <= 10 ? 70F : 200F));
        // tiembla en los ultimos 10 segundos
        int x = 6 + (seg <= 10 && seg > 0 ? (int) (Mth.sin(Estilo.ahora() / 25F) * 2) : 0);
        int y = g.guiHeight() - 50;
        int color = urgente || chimenea ? Estilo.ROJO : Estilo.ORO;
        Estilo.caja(g, x, y, 106, 44, color, 0xD80B1420);
        g.drawString(mc.font, chimenea ? "§c§l☠ CHIMENEA" : "§6§l⏳ LLAVES", x + 7, y + 5, Estilo.BLANCO);
        g.pose().pushPose();
        g.pose().translate(x + 7, y + 17, 0);
        g.pose().scale(1.8F, 1.8F, 1F);
        g.drawString(mc.font, (urgente ? "§c§l" : "§f§l") + String.format("%d:%02d", seg / 60, seg % 60), 0, 0, Estilo.BLANCO);
        g.pose().popPose();
        g.fill(x + 7, y + 35, x + 99, y + 39, 0xFF2A0A10);
        int ancho = (int) (92 * Mth.clamp((float) queda / total, 0F, 1F));
        g.fill(x + 7, y + 35, x + 7 + ancho, y + 39,
                Estilo.alfa(urgente ? 0xFF2838 : chimenea ? 0xFF7A28 : 0xFFCD2D, urgente ? latido : 1F));
    }

    /** Bordes rojos que laten cuando queda poco tiempo o la mano esta cazando. */
    private static void alarma(GuiGraphics g) {
        if (!vigente() || hud.size() < 17) return;
        boolean cazando = hud.get(6) == 1;
        boolean chimenea = hud.get(5) > 0 && !cazando && hud.get(4) <= 600;
        boolean llaves = hud.get(14) > 0 && hud.get(14) <= 600;
        if (!cazando && !chimenea && !llaves) return;
        float latido = 0.5F + 0.5F * Mth.sin(Estilo.ahora() / 160F);
        int w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < 10; i++) {
            int c = Estilo.alfa(0xC00010, (10 - i) / 10F * (0.15F + 0.35F * latido));
            int a = i * 3, b = a + 3;
            g.fill(a, a, w - a, b, c);
            g.fill(a, h - b, w - a, h - a, c);
            g.fill(a, b, b, h - b, c);
            g.fill(w - b, b, w - a, h - b, c);
        }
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
