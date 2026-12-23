package com.ikorex.laberinto;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class LaberintoMod implements ModInitializer {
    public static final String ID = "laberinto";

    private static ResourceLocation id(String nombre) {
        return ResourceLocation.fromNamespaceAndPath(ID, nombre);
    }

    public static final SoundEvent SONIDO_ESCAPE = Registry.register(BuiltInRegistries.SOUND_EVENT, id("escape"),
            SoundEvent.createVariableRangeEvent(id("escape")));
    public static final SoundEvent SONIDO_DUENDES = Registry.register(BuiltInRegistries.SOUND_EVENT, id("duendes"),
            SoundEvent.createVariableRangeEvent(id("duendes")));
    public static final SoundEvent SONIDO_MANO = Registry.register(BuiltInRegistries.SOUND_EVENT, id("mano"),
            SoundEvent.createVariableRangeEvent(id("mano")));

    public static final Item LLAVE_ROJA = llave("llave_roja", "§cForjada con brasas de la chimenea");
    public static final Item LLAVE_VERDE = llave("llave_verde", "§aTallada en el pino más viejo");
    public static final Item LLAVE_DORADA = llave("llave_dorada", "§6Cayó de la estrella del árbol");

    public static final EntityType<Duende> DUENDE = entidad("duende",
            EntityType.Builder.of(Duende::new, MobCategory.MISC).sized(0.7F, 1.6F));
    public static final EntityType<Prisionero> PRISIONERO = entidad("prisionero",
            EntityType.Builder.of(Prisionero::new, MobCategory.MISC).sized(1.0F, 2.7F));

    public static final Block MURO_PINO = bloque("muro_pino", 0);
    public static final Block BASTON = bloque("baston", 0);
    public static final Block SUELO_NIEVE = bloque("suelo_nieve", 0);
    public static final Block HIELO_TRAMPA = bloque("hielo_trampa", 0);
    public static final Block MURO_SECRETO = bloque("muro_secreto", 0);
    public static final Block HOJA_LUCES = bloque("hoja_luces", 12);
    public static final Block FAROL = bloque("farol", 15);
    public static final Block REGALO_ROJO = bloque("regalo_rojo", 0);
    public static final Block REGALO_VERDE = bloque("regalo_verde", 0);
    public static final Block REGALO_AZUL = bloque("regalo_azul", 0);
    public static final Block PEDESTAL = bloque("pedestal", 10);
    public static final Block LADRILLO_CHIMENEA = bloque("ladrillo_chimenea", 0);
    public static final Block ALFOMBRA = bloque("alfombra", 0);

    public static final EntityType<Muneco> MUNECO = entidad("muneco",
            EntityType.Builder.of(Muneco::new, MobCategory.MISC).sized(0.8F, 1.8F));

    public static final EntityType<LlaveFlotante> LLAVE_FLOTANTE = entidad("llave_flotante",
            EntityType.Builder.<LlaveFlotante>of(LlaveFlotante::new, MobCategory.MISC).sized(0.5F, 0.8F)
                    .clientTrackingRange(8).updateInterval(1));

    public static final EntityType<ManoSombra> MANO = entidad("mano",
            EntityType.Builder.<ManoSombra>of(ManoSombra::new, MobCategory.MISC).sized(1.2F, 2.4F)
                    .clientTrackingRange(8).updateInterval(1));

    public static final Block TRONO = bloque("trono", 6);

    public static final Block CANDADO = bloque("candado", 8);
    public static final Block ESFERA = bloque("esfera", 12);

    private static Block bloque(String nombre, int luz) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .strength(-1.0F, 3600000.0F).lightLevel(s -> luz);
        boolean pieza = nombre.startsWith("regalo") || nombre.equals("pedestal") || nombre.equals("farol")
                || nombre.equals("esfera") || nombre.equals("candado");
        return Registry.register(BuiltInRegistries.BLOCK, id(nombre), new Block(pieza ? props.noOcclusion() : props));
    }

    private static Item llave(String nombre, String lema) {
        return Registry.register(BuiltInRegistries.ITEM, id(nombre),
                new LlaveItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), lema));
    }

    private static <T extends Entity> EntityType<T> entidad(String nombre, EntityType.Builder<T> tipo) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id(nombre), tipo.build(nombre));
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(DUENDE, Duende.atributos());
        FabricDefaultAttributeRegistry.register(MUNECO, Duende.atributos().add(Attributes.MOVEMENT_SPEED, 0.2));
        FabricDefaultAttributeRegistry.register(PRISIONERO, Prisionero.atributos());
        Red.registrar();
        new Juego().registrar();
    }
}
