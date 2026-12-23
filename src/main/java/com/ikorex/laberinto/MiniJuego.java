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
    private int destelloFin, destelloColor;
    private String cartel = "";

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
            case 5 -> new Escondite(azar);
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

    /** Cuanto queda (1 a 0) para la barra inferior; -1 si el juego no tiene. */
    protected float progreso() {
        return -1F;
    }

    protected void acierto(String texto) {
        destello(texto, 0x2ECC71);
    }

    protected void error(String texto) {
        destello(texto, 0xD7263D);
    }

    private void destello(String texto, int color) {
        cartel = texto;
        destelloColor = color;
        destelloFin = reloj + 14;
    }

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
        float queda = progreso();
        if (queda >= 0F) {
            int color = queda > 0.5F ? Estilo.VERDE : queda > 0.2F ? Estilo.ORO : Estilo.ROJO;
            g.fill(x() + 10, y() + 193, x() + 240, y() + 197, 0xFF101010);
            g.fill(x() + 10, y() + 193, x() + 10 + (int) (230 * Math.min(1F, queda)), y() + 197, color);
        }
        if (reloj < destelloFin && !terminado()) {
            // marco de color y palabra que sube
            float a = (destelloFin - reloj - parcial) / 14F;
            int c = Estilo.alfa(destelloColor, a);
            g.pose().pushPose();
            g.pose().translate(0, 0, 310);
            g.fill(x(), y() + 23, x() + 250, y() + 26, c);
            g.fill(x(), y() + 197, x() + 250, y() + 200, c);
            g.fill(x(), y() + 23, x() + 3, y() + 200, c);
            g.fill(x() + 247, y() + 23, x() + 250, y() + 200, c);
            g.drawCenteredString(font, "§l" + cartel, width / 2, y() + 40 + (int) (a * 8), Estilo.BLANCO);
            g.pose().popPose();
        }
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
                int crece = luz ? 3 : 0;
                Estilo.caja(g, px(i) - crece, py(i) - crece, 64 + crece * 2, 64 + crece * 2,
                        encima || luz ? Estilo.BLANCO : 0xFF202020, Estilo.alfa(COLORES[i], luz ? 1F : 0.35F));
                g.drawCenteredString(font, "§f" + (i + 1), px(i) + 32, py(i) + 28, Estilo.BLANCO);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int boton) {
            if (terminado() || mostrando()) return false;
            for (int i = 0; i < 4; i++) {
                if (!Estilo.dentro(mx, my, px(i), py(i), 64, 64)) continue;
                elegir(i);
                return true;
            }
            return false;
        }

        @Override
        public boolean keyPressed(int tecla, int escaneo, int mods) {
            if (tecla >= 49 && tecla <= 52) {
                if (!terminado() && !mostrando()) elegir(tecla - 49);
                return true;
            }
            return super.keyPressed(tecla, escaneo, mods);
        }

        private void elegir(int i) {
            encender(i);
            if (serie.get(paso) != i) {
                terminar(false);
            } else if (++paso == largo) {
                paso = 0;
                if (largo == 5) {
                    terminar(true);
                } else {
                    largo++;
                    espera = reloj;
                    acierto("¡Ronda superada!");
                }
            }
        }
    }

    /** Encuentra las 6 parejas antes de que acabe el tiempo. */
    private static final class Parejas extends MiniJuego {
        private static final int LIMITE = 20 * 45;
        private final List<Item> cartas = new ArrayList<>();
        private final boolean[] resuelta = new boolean[12];
        private int primera = -1, segunda = -1, ocultar;
        private final int[] volteada = new int[12];

        @Override
        protected float progreso() {
            return Math.max(0F, (LIMITE - reloj) / (float) LIMITE);
        }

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
                // la carta gira al destaparse
                float giro = vista ? Math.min(1F, (reloj + parcial - volteada[i]) / 4F) : 1F;
                g.pose().pushPose();
                g.pose().translate(px(i) + 22, 0, 0);
                g.pose().scale(Math.max(0.08F, giro), 1F, 1F);
                g.pose().translate(-px(i) - 22, 0, 0);
                Estilo.caja(g, px(i), py(i), 44, 44, resuelta[i] ? Estilo.VERDE : encima ? Estilo.BLANCO : Estilo.ORO,
                        vista ? 0xFFF4F1E8 : 0xFF7A0F1E);
                g.pose().popPose();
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
                volteada[i] = reloj;
                if (primera < 0) {
                    primera = i;
                } else if (cartas.get(primera) == cartas.get(i)) {
                    resuelta[primera] = resuelta[i] = true;
                    primera = -1;
                    acierto("¡Pareja!");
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
        private int clics;

        @Override
        protected float progreso() {
            return Math.max(0F, (LIMITE - reloj) / (float) LIMITE);
        }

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
            int bajo = -1;
            for (int i = 0; i < 9; i++) if (Estilo.dentro(mx, my, px(i), py(i), 44, 44)) bajo = i;
            g.drawCenteredString(font, "§7Clics §f" + clics, x() + 32, y() + 112, Estilo.BLANCO);
            for (int i = 0; i < 9; i++) {
                // en blanco: todas las luces que cambiaran con el clic
                boolean encima = bajo >= 0 && Math.abs(i % 3 - bajo % 3) + Math.abs(i / 3 - bajo / 3) <= 1;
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
                clics++;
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

        private float velocidad() {
            return 3.6F + Math.min(8, regalos) * 0.22F;
        }

        @Override
        protected float progreso() {
            return Math.min(1F, regalos / 8F);
        }

        Atrapa(Random azar) {
            super("ATRAPA REGALOS");
            this.azar = azar;
        }

        @Override
        protected void avanzar() {
            if (reloj % 11 == 0) {
                int suerte = azar.nextInt(12); // 0-2 carbon, 3 dorado, resto regalo
                cosas.add(new float[]{20 + azar.nextInt(210), 48, suerte < 3 ? 1 : suerte == 3 ? 2 : 0});
            }
            for (Iterator<float[]> it = cosas.iterator(); it.hasNext(); ) {
                float[] c = it.next();
                c[1] += velocidad();
                if (c[1] >= 166 && c[1] < 176 && Math.abs(c[0] - saco) < 22) {
                    it.remove();
                    if (c[2] == 1) {
                        golpes++;
                        error("¡Carbón!");
                        Estilo.sonar(SoundEvents.VILLAGER_NO, 1.2F);
                    } else {
                        regalos += c[2] == 2 ? 2 : 1;
                        acierto(c[2] == 2 ? "¡Dorado! +2" : "+1");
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
                int px = x() + (int) c[0], py = y() + (int) (c[1] + (terminado() ? 0 : parcial * velocidad()));
                g.renderItem(new ItemStack(c[2] == 1 ? Items.COAL : c[2] == 2 ? Items.GOLD_BLOCK : Items.CHEST),
                        px - 8, Math.min(py, y() + 180) - 8);
            }
            g.fill(x() + 4, y() + 190, x() + 246, y() + 192, 0xFFE8F4FF);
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
            for (int k = 1; k <= 5; k++) {
                int cola = bx + (int) (posicion(Math.max(0F, fase - k * 0.03F)) * 200);
                g.fill(cola - 1, by, cola + 1, by + 20, Estilo.alfa(0xFFFFFF, 0.35F - k * 0.06F));
            }
            g.fill(c - 2, by - 6, c + 2, by + 26, Estilo.BLANCO);
            g.drawCenteredString(font, "§a" + "★".repeat(aciertos) + "§8" + "★".repeat(3 - aciertos), width / 2, y() + 130, Estilo.BLANCO);
            g.drawCenteredString(font, "§cFallos " + fallos + "/3", width / 2, y() + 146, Estilo.BLANCO);
        }

        private void pulsar() {
            if (terminado()) return;
            if (Math.abs(visto - zona) <= ancho() / 2) {
                Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1F + aciertos * 0.3F);
                acierto(Math.abs(visto - zona) <= ancho() / 6 ? "¡PERFECTO!" : "¡Bien!");
                if (++aciertos == 3) {
                    aciertos = 3;
                    terminar(true);
                } else {
                    zona = 0.2F + azar.nextFloat() * 0.6F;
                }
            } else {
                Estilo.sonar(SoundEvents.VILLAGER_NO, 1.2F);
                error("¡Casi!");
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

    /** La llave se esconde en un regalo, los regalos se cambian de sitio: ¿donde quedo? */
    private static final class Escondite extends MiniJuego {
        private static final int[] CAJAS = {0xFFD7263D, 0xFF1E8449, 0xFF2563EB};
        private final Random azar;
        private final int[] sitio = {0, 1, 2}; // sitio de cada caja
        private final List<int[]> cambios = new ArrayList<>(); // parejas de cajas que se cruzan
        private int premio, ronda, fallos, inicio, hechos, elegida = -1, revelaFin;

        Escondite(Random azar) {
            super("¿DÓNDE ESTÁ LA LLAVE?");
            this.azar = azar;
            nuevaRonda();
        }

        private void nuevaRonda() {
            premio = azar.nextInt(3);
            inicio = reloj;
            hechos = 0;
            elegida = -1;
            cambios.clear();
            for (int i = 0; i < 4 + ronda * 2; i++) {
                int a = azar.nextInt(3);
                cambios.add(new int[]{a, (a + 1 + azar.nextInt(2)) % 3});
            }
        }

        private int duracion() {
            return 9 - Math.min(2, ronda) * 2;
        }

        private int mezclaDesde() {
            return inicio + 30;
        }

        private boolean eligiendo() {
            return elegida < 0 && hechos >= cambios.size();
        }

        @Override
        protected void avanzar() {
            if (elegida >= 0) {
                if (reloj >= revelaFin) nuevaRonda();
                return;
            }
            // aplica los cambios cuya animacion ya termino
            while (hechos < cambios.size() && reloj >= mezclaDesde() + (hechos + 1) * duracion()) {
                int a = cambios.get(hechos)[0], b = cambios.get(hechos)[1];
                int lugar = sitio[a];
                sitio[a] = sitio[b];
                sitio[b] = lugar;
                hechos++;
                Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F + hechos * 0.08F);
            }
        }

        @Override
        protected String ayuda() {
            return (eligiendo() ? "¡Elige un regalo!" : "No pierdas de vista la llave")
                    + " · " + Math.min(3, ronda + 1) + "/3";
        }

        private int px(int lugar) {
            return width / 2 - 86 + lugar * 62;
        }

        @Override
        protected void dibujar(GuiGraphics g, int mx, int my, float parcial) {
            float av = 0F;
            int a = -1, b = -1;
            if (elegida < 0 && hechos < cambios.size() && reloj >= mezclaDesde()) {
                a = cambios.get(hechos)[0];
                b = cambios.get(hechos)[1];
                av = Math.max(0F, Math.min(1F, (reloj + parcial - mezclaDesde() - hechos * duracion()) / duracion()));
            }
            boolean muestra = reloj < inicio + 24 || elegida >= 0;
            for (int i = 0; i < 3; i++) {
                float cx = px(sitio[i]), cy = y() + 100;
                if (i == a || i == b) {
                    int otro = i == a ? b : a;
                    cx += (px(sitio[otro]) - cx) * av;
                    cy += (float) Math.sin(av * Math.PI) * (i == a ? -28F : 28F);
                }
                boolean alzada = muestra && i == premio;
                if (alzada) g.renderItem(new ItemStack(LaberintoMod.LLAVE_DORADA), (int) cx + 16, (int) cy + 22);
                int bx = (int) cx, by = (int) cy - (alzada ? 24 : 0);
                if (eligiendo() && Estilo.dentro(mx, my, bx, by, 48, 44)) by -= 4;
                Estilo.caja(g, bx, by + 8, 48, 36, Estilo.BLANCO, CAJAS[i]);
                Estilo.caja(g, bx - 3, by, 54, 11, Estilo.BLANCO, CAJAS[i]);
                g.fill(bx + 21, by + 1, bx + 27, by + 43, Estilo.ORO);
                g.fill(bx + 14, by - 4, bx + 22, by, Estilo.ORO);
                g.fill(bx + 26, by - 4, bx + 34, by, Estilo.ORO);
            }
            g.drawCenteredString(font, "§cFallos " + fallos + "/2", width / 2, y() + 170, Estilo.BLANCO);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int boton) {
            if (terminado() || !eligiendo()) return false;
            for (int i = 0; i < 3; i++) {
                if (!Estilo.dentro(mx, my, px(sitio[i]) - 3, y() + 94, 54, 52)) continue;
                elegida = i;
                revelaFin = reloj + 24;
                if (i == premio) {
                    Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F);
                    if (++ronda == 3) terminar(true);
                    else acierto("¡Ahí estaba!");
                } else {
                    Estilo.sonar(SoundEvents.VILLAGER_NO, 1.2F);
                    if (++fallos >= 2) terminar(false);
                    else error("¡Vacío!");
                }
                return true;
            }
            return false;
        }
    }
}
