package com.ikorex.laberinto;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Uniforme navideño del staff con el logo del elefante. */
final class Staff {
    static final List<Item> PIEZAS = new ArrayList<>();

    static void registrar() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Navidad.ID, "staff");
        Holder<ArmorMaterial> material = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id,
                new ArmorMaterial(Map.of(ArmorItem.Type.HELMET, 1, ArmorItem.Type.CHESTPLATE, 1,
                        ArmorItem.Type.LEGGINGS, 1, ArmorItem.Type.BOOTS, 1, ArmorItem.Type.BODY, 1),
                        0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.RED_WOOL),
                        List.of(new ArmorMaterial.Layer(id)), 0F, 0F));
        pieza("chaqueta_staff", material, ArmorItem.Type.CHESTPLATE);
        pieza("pantalon_staff", material, ArmorItem.Type.LEGGINGS);
        pieza("botas_staff", material, ArmorItem.Type.BOOTS);
    }

    private static void pieza(String nombre, Holder<ArmorMaterial> material, ArmorItem.Type tipo) {
        Item item = new ArmorItem(material, tipo, new Item.Properties().stacksTo(1));
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(Navidad.ID, nombre), item);
        PIEZAS.add(item);
    }

    /** Pone el uniforme; lo que llevaba puesto pasa al inventario. */
    static void vestir(ServerPlayer p) {
        EquipmentSlot[] huecos = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < huecos.length; i++) {
            ItemStack antes = p.getItemBySlot(huecos[i]);
            if (antes.is(PIEZAS.get(i))) continue;
            if (!antes.isEmpty() && !p.getInventory().add(antes.copy())) p.drop(antes.copy(), false);
            p.setItemSlot(huecos[i], new ItemStack(PIEZAS.get(i)));
        }
    }
}
