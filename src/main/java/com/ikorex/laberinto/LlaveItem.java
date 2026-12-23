package com.ikorex.laberinto;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Llave con descripcion propia. */
public class LlaveItem extends Item {
    private final String lema;

    public LlaveItem(Properties props, String lema) {
        super(props);
        this.lema = lema;
    }

    @Override
    public void appendHoverText(ItemStack pila, Item.TooltipContext contexto, List<Component> lineas, TooltipFlag bandera) {
        lineas.add(Component.literal(lema));
        lineas.add(Component.literal("§8Llévala al Prisionero Navideño"));
        lineas.add(Component.literal("§8Si caes, vuelve a su pedestal"));
    }
}
