package com.ikorex.laberinto;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Pantallas propias (tutorial y acertijo) y HUD con llaves giratorias. */
@Mod.EventBusSubscriber(modid = LaberintoMod.ID, value = Dist.CLIENT)
public class Interfaz {
    private static List<Integer> hud;

    static void recibir(Red.Mensaje m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.tipo() == Red.HUD) hud = m.numeros();
        else if (m.tipo() == Red.TUTORIAL) mc.setScreen(new Tutorial());
        else mc.setScreen(new Acertijo(m.textos()));
    }

    private static Item llave(int i) {
        return i == 0 ? LaberintoMod.LLAVE_ROJA.get()
                : i == 1 ? LaberintoMod.LLAVE_VERDE.get() : LaberintoMod.LLAVE_DORADA.get();
    }

    private static float tiempo() {
        return (System.currentTimeMillis() % 3600000L) / 50F;
    }

    private static void objeto3d(GuiGraphics g, ItemStack pila, int x, int y, float escala, float giro) {
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x, y, 100);
        p.mulPose(Axis.YP.rotationDegrees(giro));
        p.scale(escala, escala, escala);
        g.renderItem(pila, -8, -8);
        p.popPose();
    }

    private static void marco(GuiGraphics g, int x, int y, int ancho, int alto) {
        g.fill(x - 4, y - 4, x + ancho + 4, y + alto + 4, 0xFF7A0F1E);
        g.fill(x - 2, y - 2, x + ancho + 2, y + alto + 2, 0xFFFFCD2D);
        g.fillGradient(x, y, x + ancho, y + alto, 0xF0123A28, 0xF0081A14);
        for (int i = x; i < x + ancho; i += 16) g.fill(i, y - 4, i + 8, y - 2, 0xFFFFFFFF);
    }

    private static void nieve(GuiGraphics g, int x, int y, int ancho, int alto) {
        float t = tiempo();
        for (int i = 0; i < 30; i++) {
            int nx = x + (i * 47) % ancho;
            int ny = y + (int) ((i * 31 + t * (0.5F + i % 3 * 0.25F)) % alto);
            g.fill(nx, ny, nx + 2, ny + 2, 0x90FFFFFF);
        }
    }

    @SubscribeEvent
    public static void dibujarHud(CustomizeGuiOverlayEvent.BossEventProgress e) {
        Minecraft mc = Minecraft.getInstance();
        if (hud == null || hud.size() < 17 || mc.player == null) return;
        if (!e.getBossEvent().getName().getString().contains("❄")) return;
        GuiGraphics g = e.getGuiGraphics();
        int tengo = hud.get(0);
        boolean libre = hud.get(1) == 1;
        marco(g, 8, 8, 118, 62);
        for (int i = 0; i < 3; i++) {
            boolean si = (tengo & (1 << i)) != 0;
            int x = 28 + i * 39;
            g.fill(x - 15, 12, x + 15, 42, si ? 0x80FFCD2D : 0x80000000);
            if (si) objeto3d(g, new ItemStack(llave(i)), x, 27, 1.6F, tiempo() * 4);
            else g.drawCenteredString(mc.font, "?", x, 23, 0xFFAAAAAA);
        }
        // objetivo mas cercano: llave que falta, prisionero o chimenea
        int mejor = -1;
        double distancia = Double.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            boolean sirve = libre ? i == 4 : tengo == 7 ? i == 3 : i < 3 && (tengo & (1 << i)) == 0;
            if (!sirve) continue;
            double dx = hud.get(2 + i * 3) + 0.5 - mc.player.getX();
            double dz = hud.get(4 + i * 3) + 0.5 - mc.player.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < distancia) {
                distancia = d;
                mejor = i;
            }
        }
        if (mejor < 0) return;
        double dx = hud.get(2 + mejor * 3) + 0.5 - mc.player.getX();
        double dz = hud.get(4 + mejor * 3) + 0.5 - mc.player.getZ();
        float angulo = Mth.wrapDegrees((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90) - mc.player.getYRot());
        String[] flechas = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
        String flecha = flechas[Math.floorMod(Math.round(angulo / 45F), 8)];
        String nombre = mejor == 4 ? "Chimenea" : mejor == 3 ? "Prisionero" : "Llave";
        g.drawCenteredString(mc.font, "§e" + flecha + " §f" + nombre + " " + (int) distancia + " m", 67, 52, 0xFFFFFFFF);
    }

    private static class Acertijo extends Screen {
        private final List<String> textos;

        Acertijo(List<String> textos) {
            super(Component.literal("Acertijo"));
            this.textos = textos;
        }

        @Override
        protected void init() {
            for (int i = 1; i <= 3; i++) {
                int n = i;
                addRenderableWidget(Button.builder(Component.literal(textos.get(i)), b -> {
                    minecraft.player.connection.sendCommand("laberinto responder " + n);
                    onClose();
                }).bounds(width / 2 - 100, height / 2 - 12 + (i - 1) * 26, 200, 20).build());
            }
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float parcial) {
            g.fill(0, 0, width, height, 0xA0000010);
            int x = width / 2 - 120, y = height / 2 - 80;
            marco(g, x, y, 240, 160);
            nieve(g, x, y, 238, 158);
            g.drawCenteredString(font, "§6✦ ACERTIJO DEL GRUÑÓN ✦", width / 2, y + 10, 0xFFFFFFFF);
            objeto3d(g, new ItemStack(llave(2)), x + 22, y + 15, 1.5F, tiempo() * 4);
            objeto3d(g, new ItemStack(llave(0)), x + 218, y + 15, 1.5F, -tiempo() * 4);
            g.drawWordWrap(font, Component.literal(textos.get(0)), x + 16, y + 32, 208, 0xFFFFFFFF);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    private static class Tutorial extends Screen {
        private static final String[][] PAGINAS = {
                {"Bienvenido", "Estás atrapado en el Laberinto del Gruñón. Sigue la flecha de arriba a la izquierda."},
                {"Las 3 llaves", "Busca los altares. Haz clic derecho en el pedestal y resuelve el acertijo."},
                {"Peligros", "Si un duende te atrapa, algo te arrastra bajo tierra. Los muñecos avanzan cuando no los miras. Ojo con el hielo."},
                {"Escapa", "Con las 3 llaves, haz clic en el candado de la jaula. Sigue al prisionero hasta la chimenea."}};
        private int pagina;
        private int reloj;

        Tutorial() {
            super(Component.literal("Tutorial"));
        }

        @Override
        protected void init() {
            addRenderableWidget(Button.builder(Component.literal("Siguiente"), b -> avanzar())
                    .bounds(width / 2 - 60, height / 2 + 44, 120, 20).build());
        }

        private void avanzar() {
            reloj = 0;
            if (++pagina >= PAGINAS.length) {
                pagina = PAGINAS.length - 1;
                onClose();
            }
        }

        @Override
        public void tick() {
            if (++reloj >= 95) avanzar();
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float parcial) {
            g.fill(0, 0, width, height, 0xA0000010);
            int x = width / 2 - 120, y = height / 2 - 80;
            marco(g, x, y, 240, 160);
            nieve(g, x, y, 238, 158);
            g.drawCenteredString(font, "§6" + PAGINAS[pagina][0] + " §7(" + (pagina + 1) + "/4)", width / 2, y + 10, 0xFFFFFFFF);
            objeto3d(g, new ItemStack(llave(pagina % 3)), width / 2, y + 48, 2.6F, tiempo() * 4);
            g.drawWordWrap(font, Component.literal(PAGINAS[pagina][1]), x + 16, y + 76, 208, 0xFFFFFFFF);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
