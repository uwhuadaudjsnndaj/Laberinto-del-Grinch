package com.ikorex.laberinto;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Tutorial que se cierra solo a los 25 s, cuando empieza la partida. */
final class Tutorial extends Screen {
    private static final String[][] PAGINAS = {
            {"Bienvenido", "Estás atrapado en el Laberinto del Gruñón. Este juego es en equipo: hay solo 3 llaves para todos. ¡Encuéntrenlas!"},
            {"Las 3 llaves", "Tienen 5 minutos. Clic derecho en un pedestal y supera el mini juego; luego entrega la llave al prisionero."},
            {"Los duendes", "Si te ven, corren. Cuando uno se agacha, va a saltar sobre ti: ¡muévete! Si te atrapa, quedas eliminado."},
            {"Los muñecos", "Solo avanzan cuando no los miras. No les des la espalda. Durante un mini juego estás a salvo."},
            {"Escapa", "Lleven las 3 llaves al prisionero. Al abrirse la chimenea empieza LA PURGA: entren antes del tiempo."}};
    private int pagina;
    private int reloj;

    @Override
    public void tick() {
        if (++reloj >= 500) onClose();
    }

    Tutorial() {
        super(Component.literal("Tutorial"));
    }

    private int x() {
        return width / 2 - 125;
    }

    private int y() {
        return height / 2 - 90;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g, mx, my, parcial);
        int x = x(), y = y();
        float e = Math.min(1F, (reloj + parcial) / 8F);
        g.pose().pushPose();
        g.pose().translate(0, (1F - e) * (1F - e) * height, 0);
        Estilo.panel(g, x, y, 250, 180, "§6§l" + PAGINAS[pagina][0]);
        ItemStack icono = new ItemStack(Interfaz.llave(pagina % 3));
        g.pose().pushPose();
        g.pose().translate(width / 2F, y + 52, 0);
        float pulso = 2.5F + (float) Math.sin(Estilo.ahora() / 250D) * 0.25F;
        g.pose().scale(pulso, pulso, 1F);
        g.renderItem(icono, -8, -8);
        g.pose().popPose();
        g.drawWordWrap(font, Component.literal(PAGINAS[pagina][1]), x + 18, y + 84, 214, Estilo.BLANCO);
        for (int i = 0; i < PAGINAS.length; i++)
            g.fill(width / 2 - PAGINAS.length * 6 + 2 + i * 12, y + 140, width / 2 - PAGINAS.length * 6 + 10 + i * 12, y + 143,
                    i <= pagina ? Estilo.ORO : 0x60FFFFFF);
        if (pagina > 0)
            Estilo.boton(g, x + 14, y + 150, 90, 20, "Anterior", Estilo.dentro(mx, my, x + 14, y + 150, 90, 20));
        Estilo.boton(g, x + 146, y + 150, 90, 20, pagina == PAGINAS.length - 1 ? "§a¡Estoy listo!" : "Siguiente",
                Estilo.dentro(mx, my, x + 146, y + 150, 90, 20));
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        if (Estilo.dentro(mx, my, x() + 146, y() + 150, 90, 20)) {
            Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
            if (pagina == PAGINAS.length - 1) onClose();
            else pagina++;
            return true;
        }
        if (pagina > 0 && Estilo.dentro(mx, my, x() + 14, y() + 150, 90, 20)) {
            Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F);
            pagina--;
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        ClientPlayNetworking.send(new Red.Respuesta(Red.LISTO, 1));
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
