package com.ikorex.laberinto;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

/** Base de los mini juegos de los pedestales. */
abstract class MiniJuego extends Screen {
    protected int reloj;
    private int cerrarEn = -1;
    private boolean gano;

    MiniJuego(String nombre) {
        super(Component.literal(nombre));
    }

    static MiniJuego crear(int cual, long semilla) {
        Random azar = new Random(semilla);
        return switch (cual) {
            case 0 -> new Memoria(azar);
            case 1 -> new Parejas(azar);
            case 2 -> new Ritmo(azar);
            case 3 -> new Luces(azar);
            default -> new Atrapa(azar);
        };
    }

    protected int x() {
        return width / 2 - 125;
    }

    protected int y() {
        return height / 2 - 100;
    }

    protected boolean terminado() {
        return cerrarEn >= 0;
    }

    protected void terminar(boolean victoria) {
        if (terminado()) return;
        gano = victoria;
        cerrarEn = reloj + 20;
        ClientPlayNetworking.send(new Red.Respuesta(Red.RESULTADO, victoria ? 1 : 0));
        Estilo.sonar(victoria ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO, 1F);
    }

    @Override
    public void tick() {
        reloj++;
        if (terminado()) {
            if (reloj >= cerrarEn) onClose();
        } else {
            avanzar();
        }
    }

    protected abstract void avanzar();

    protected abstract void dibujar(GuiGraphics g, int mx, int my, float parcial);

    protected abstract String ayuda();

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g, mx, my, parcial);
        g.pose().pushPose();
        // entra con un rebote; si fallas, la ventana tiembla
        float e = Math.min(1F, (reloj + parcial) / 6F);
        float escala = 0.6F + 0.4F * e + (float) Math.sin(e * Math.PI) * 0.08F;
        float temblor = terminado() && !gano ? (float) Math.sin(Estilo.ahora() / 22D) * 4F : 0F;
        g.pose().translate(width / 2F + temblor, height / 2F, 0);
        g.pose().scale(escala, escala, 1F);
        g.pose().translate(-width / 2F, -height / 2F, 0);
        Estilo.panel(g, x(), y(), 250, 200, "§6§l✦ " + title.getString() + " ✦");
        g.drawCenteredString(font, "§7" + ayuda(), width / 2, y() + 30, Estilo.BLANCO);
        dibujar(g, mx, my, parcial);
        if (terminado()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            Estilo.caja(g, width / 2 - 70, y() + 88, 140, 26, Estilo.BLANCO, gano ? 0xF01E8449 : 0xF09B1B30);
            g.drawCenteredString(font, gano ? "§l¡SUPERADO!" : "§lFALLASTE", width / 2, y() + 97, Estilo.BLANCO);
            g.pose().popPose();
            if (gano) confeti(g, parcial);
        }
        g.pose().popPose();
    }

    private void confeti(GuiGraphics g, float parcial) {
        float t = reloj + parcial - (cerrarEn - 20);
        int[] colores = {Estilo.ORO, Estilo.ROJO, Estilo.VERDE, Estilo.BLANCO};
        g.pose().pushPose();
        g.pose().translate(0, 0, 320);
        for (int i = 0; i < 60; i++) {
            double a = i * 2.39996, v = 3 + i % 7;
            int px = width / 2 + (int) (Math.cos(a) * v * t);
            int py = y() + 100 + (int) (Math.sin(a) * v * t + 0.25F * t * t);
            g.fill(px, py, px + 3, py + 3, colores[i % 4]);
        }
        g.pose().popPose();
    }

    /** Si se cierra sin terminar (ESC), cuenta como fallo y se pierde la proteccion. */
    @Override
    public void removed() {
        if (!terminado() && Minecraft.getInstance().getConnection() != null)
            ClientPlayNetworking.send(new Red.Respuesta(Red.RESULTADO, 0));
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Repite la secuencia de luces. */
    private static final class Memoria extends MiniJuego {
        private static final int[] COLORES = {0xFFD7263D, 0xFF2ECC71, 0xFF3498DB, 0xFFF1C40F};
        private final List<Integer> serie = new ArrayList<>();
        private int largo = 3, paso, espera, brillo = -1, brilloFin;

        Memoria(Random azar) {
            super("MEMORIA");
            for (int i = 0; i < 5; i++) serie.add(azar.nextInt(4));
        }

        private boolean mostrando() {
            return reloj < espera + 20 + largo * 14;
        }

        @Override
        protected void avanzar() {
            int t = reloj - espera - 20;
            if (t >= 0 && t < largo * 14 && t % 14 == 0) encender(serie.get(t / 14));
        }

        private void encender(int i) {
            brillo = i;
            brilloFin = reloj + 9;
            Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F + i * 0.25F);
        }

        @Override
        protected String ayuda() {
            return (mostrando() ? "Observa" : "Tu turno") + " · Ronda " + (largo - 2) + "/3";
        }

        private int px(int i) {
            return width / 2 - 66 + (i % 2) * 68;
        }

        private int py(int i) {
            return y() + 48 + (i / 2) * 68;
        }

        @Override
        protected void dibujar(GuiGraphics g, int mx, int my, float parcial) {
            for (int i = 0; i < 4; i++) {
                boolean luz = brillo == i && reloj < brilloFin;
                boolean encima = !mostrando() && Estilo.dentro(mx, my, px(i), py(i), 64, 64);
                Estilo.caja(g, px(i), py(i), 64, 64, encima || luz ? Estilo.BLANCO : 0xFF202020,
                        Estilo.alfa(COLORES[i], luz ? 1F : 0.35F));
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int boton) {
            if (terminado() || mostrando()) return false;
            for (int i = 0; i < 4; i++) {
                if (!Estilo.dentro(mx, my, px(i), py(i), 64, 64)) continue;
                encender(i);
                if (serie.get(paso) != i) {
                    terminar(false);
                } else if (++paso == largo) {
                    paso = 0;
                    if (largo == 5) terminar(true);
                    else {
                        largo++;
                        espera = reloj;
                    }
                }
                return true;
            }
            return false;
        }
    }

    /** Encuentra las 6 parejas antes de que acabe el tiempo. */
    private static final class Parejas extends MiniJuego {
        private static final int LIMITE = 20 * 45;
        private final List<Item> cartas = new ArrayList<>();
        private final boolean[] resuelta = new boolean[12];
        private int primera = -1, segunda = -1, ocultar;

        Parejas(Random azar) {
            super("PAREJAS");
            for (Item i : new Item[]{Items.APPLE, Items.COOKIE, Items.SNOWBALL, Items.BELL, Items.CAKE, Items.EMERALD}) {
                cartas.add(i);
                cartas.add(i);
            }
            Collections.shuffle(cartas, azar);
        }

        @Override
        protected void avanzar() {
            if (segunda >= 0 && reloj >= ocultar) primera = segunda = -1;
            if (reloj >= LIMITE) terminar(false);
        }

        @Override
        protected String ayuda() {
            return "Encuentra las parejas · " + Math.max(0, (LIMITE - reloj) / 20) + " s";
        }

        private int px(int i) {
            return width / 2 - 94 + (i % 4) * 48;
        }

        private int py(int i) {
            return y() + 46 + (i / 4) * 48;
        }

        @Override
        protected void dibujar(GuiGraphics g, int mx, int my, float parcial) {
            for (int i = 0; i < 12; i++) {
                boolean vista = resuelta[i] || i == primera || i == segunda;
                boolean encima = !vista && Estilo.dentro(mx, my, px(i), py(i), 44, 44);
                Estilo.caja(g, px(i), py(i), 44, 44, resuelta[i] ? Estilo.VERDE : encima ? Estilo.BLANCO : Estilo.ORO,
                        vista ? 0xFFF4F1E8 : 0xFF7A0F1E);
                if (vista) {
                    g.pose().pushPose();
                    g.pose().translate(px(i) + 22, py(i) + 22, 0);
                    g.pose().scale(2F, 2F, 1F);
                    g.renderItem(new ItemStack(cartas.get(i)), -8, -8);
                    g.pose().popPose();
                } else {
                    g.drawCenteredString(font, "§6❄", px(i) + 22, py(i) + 18, Estilo.BLANCO);
                }
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int boton) {
            if (terminado() || segunda >= 0) return false;
            for (int i = 0; i < 12; i++) {
                if (resuelta[i] || i == primera || !Estilo.dentro(mx, my, px(i), py(i), 44, 44)) continue;
                Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1F);
                if (primera < 0) {
                    primera = i;
                } else if (cartas.get(primera) == cartas.get(i)) {
                    resuelta[primera] = resuelta[i] = true;
                    primera = -1;
                    boolean todas = true;
                    for (boolean r : resuelta) todas &= r;
                    if (todas) terminar(true);
                } else {
                    segunda = i;
                    ocultar = reloj + 18;
                }
                return true;
            }
            return false;
        }
    }

    /** Enciende las 9 luces del arbol: cada clic cambia una luz y sus vecinas. */
    private static final class Luces extends MiniJuego {
        private static final int LIMITE = 20 * 60;
        private final boolean[] on = new boolean[9];

        Luces(Random azar) {
            super("LUCES DEL ÁRBOL");
            Arrays.fill(on, true);
            List<Integer> celdas = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8));
            Collections.shuffle(celdas, azar);
            for (int i = 0; i < 4; i++) cambiar(celdas.get(i));
        }

        private void cambiar(int c) {
            for (int i = 0; i < 9; i++)
                if (Math.abs(i % 3 - c % 3) + Math.abs(i / 3 - c / 3) <= 1) on[i] = !on[i];
        }

        @Override
        protected void avanzar() {
            if (reloj >= LIMITE) terminar(false);
        }

        @Override
        protected String ayuda() {
            return reloj < 40 ? "Prepárate..." : "Enciende todas · " + Math.max(0, (LIMITE - reloj) / 20) + " s";
        }

        private int px(int i) {
            return width / 2 - 70 + (i % 3) * 48;
        }

        private int py(int i) {
            return y() + 46 + (i / 3) * 48;
        }

        @Override
        protected void dibujar(GuiGraphics g, int mx, int my, float parcial) {
            int[] colores = {0xFFD7263D, 0xFF2ECC71, 0xFF3498DB};
            for (int i = 0; i < 9; i++) {
                boolean encima = Estilo.dentro(mx, my, px(i), py(i), 44, 44);
                float brillo = 0.8F + 0.2F * (float) Math.sin(Estilo.ahora() / 180D + i);
                Estilo.caja(g, px(i), py(i), 44, 44, encima ? Estilo.BLANCO : Estilo.ORO,
                        on[i] ? Estilo.alfa(colores[(i % 3 + i / 3) % 3], brillo) : 0xFF1A1F2B);
                g.drawCenteredString(font, on[i] ? "§f§l✦" : "§8✧", px(i) + 22, py(i) + 18, Estilo.BLANCO);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int boton) {
            if (terminado() || reloj < 40) return false;
            for (int i = 0; i < 9; i++) {
                if (!Estilo.dentro(mx, my, px(i), py(i), 44, 44)) continue;
                cambiar(i);
                Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + i * 0.08F);
                boolean todas = true;
                for (boolean b : on) todas &= b;
                if (todas) terminar(true);
                return true;
            }
            return false;
        }
    }

    /** Mueve el saco con el raton: atrapa 8 regalos sin recibir 3 carbones. */
    private static final class Atrapa extends MiniJuego {
        private final Random azar;
        private final List<float[]> cosas = new ArrayList<>(); // x, y, carbon
        private int regalos, golpes, saco = 125;

        Atrapa(Random azar) {
            super("ATRAPA REGALOS");
            this.azar = azar;
        }

        @Override
        protected void avanzar() {
            if (reloj % 12 == 0)
                cosas.add(new float[]{20 + azar.nextInt(210), 48, azar.nextInt(4) == 0 ? 1 : 0});
            for (Iterator<float[]> it = cosas.iterator(); it.hasNext(); ) {
                float[] c = it.next();
                c[1] += 4F;
                if (c[1] >= 166 && c[1] < 176 && Math.abs(c[0] - saco) < 22) {
                    it.remove();
                    if (c[2] == 1) {
                        golpes++;
                        Estilo.sonar(SoundEvents.VILLAGER_NO, 1.2F);
                    } else {
                        regalos++;
                        Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + regalos * 0.1F);
                    }
                } else if (c[1] > 182) {
                    it.remove();
                }
            }
            if (golpes >= 3) terminar(false);
            else if (regalos >= 8) terminar(true);
        }

        @Override
        protected String ayuda() {
            return "Regalos " + regalos + "/8 · Carbón " + golpes + "/3";
        }

        @Override
        protected void dibujar(GuiGraphics g, int mx, int my, float parcial) {
            saco = Math.max(24, Math.min(226, mx - x()));
            for (float[] c : cosas) {
                int px = x() + (int) c[0], py = y() + (int) (c[1] + (terminado() ? 0 : parcial * 4F));
                g.renderItem(new ItemStack(c[2] == 1 ? Items.COAL : Items.CHEST), px - 8, Math.min(py, y() + 180) - 8);
            }
            int sx = x() + saco, sy = y() + 172;
            Estilo.caja(g, sx - 20, sy, 40, 18, Estilo.ORO, 0xFF9B1B30);
            g.drawCenteredString(font, "§6❄", sx, sy + 5, Estilo.BLANCO);
        }
    }

    /** Detén la estrella dentro de la zona verde 3 veces. */
    private static final class Ritmo extends MiniJuego {
        private final Random azar;
        private float zona, fase, visto;
        private int aciertos, fallos;

        Ritmo(Random azar) {
            super("RITMO");
            this.azar = azar;
            zona = 0.2F + azar.nextFloat() * 0.6F;
        }

        private float ancho() {
            return 0.24F - aciertos * 0.05F;
        }

        private float posicion(float f) {
            float v = f % 2F;
            return v <= 1F ? v : 2F - v;
        }

        @Override
        protected void avanzar() {
            fase += 0.045F + aciertos * 0.012F;
        }

        @Override
        protected String ayuda() {
            return "Clic o ESPACIO en la zona verde";
        }

        @Override
        protected void dibujar(GuiGraphics g, int mx, int my, float parcial) {
            int bx = width / 2 - 100, by = y() + 90;
            Estilo.caja(g, bx - 3, by - 3, 206, 26, Estilo.ORO, 0xFF101010);
            int z = bx + (int) ((zona - ancho() / 2) * 200);
            g.fill(z, by, z + (int) (ancho() * 200), by + 20, Estilo.VERDE);
            // lo que se ve es exactamente lo que se evalua al pulsar
            visto = posicion(fase + (terminado() ? 0 : parcial * (0.045F + aciertos * 0.012F)));
            int c = bx + (int) (visto * 200);
            g.fill(c - 2, by - 6, c + 2, by + 26, Estilo.BLANCO);
            g.drawCenteredString(font, "§a" + "★".repeat(aciertos) + "§8" + "★".repeat(3 - aciertos), width / 2, y() + 130, Estilo.BLANCO);
            g.drawCenteredString(font, "§cFallos " + fallos + "/3", width / 2, y() + 146, Estilo.BLANCO);
        }

        private void pulsar() {
            if (terminado()) return;
            if (Math.abs(visto - zona) <= ancho() / 2) {
                Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1F + aciertos * 0.3F);
                if (++aciertos == 3) {
                    aciertos = 3;
                    terminar(true);
                } else {
                    zona = 0.2F + azar.nextFloat() * 0.6F;
                }
            } else {
                Estilo.sonar(SoundEvents.VILLAGER_NO, 1.2F);
                if (++fallos >= 3) terminar(false);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int boton) {
            pulsar();
            return true;
        }

        @Override
        public boolean keyPressed(int tecla, int escaneo, int mods) {
            if (tecla == 32) {
                pulsar();
                return true;
            }
            return super.keyPressed(tecla, escaneo, mods);
        }
    }
}
