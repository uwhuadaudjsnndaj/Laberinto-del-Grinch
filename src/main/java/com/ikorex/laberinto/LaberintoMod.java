package com.ikorex.laberinto;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(LaberintoMod.ID)
public class LaberintoMod {
    public static final String ID = "laberinto";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<EntityType<?>> ENTIDADES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);

    private static final DeferredRegister<SoundEvent> SONIDOS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);

    public static final RegistryObject<SoundEvent> SONIDO_MANO = SONIDOS.register("mano",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ID, "mano")));

    public static final RegistryObject<Item> LLAVE_ROJA = llave("llave_roja");
    public static final RegistryObject<Item> LLAVE_VERDE = llave("llave_verde");
    public static final RegistryObject<Item> LLAVE_DORADA = llave("llave_dorada");

    public static final RegistryObject<EntityType<Duende>> DUENDE = ENTIDADES.register("duende",
            () -> EntityType.Builder.of(Duende::new, MobCategory.MISC).sized(0.7F, 1.6F).build("duende"));
    public static final RegistryObject<EntityType<Prisionero>> PRISIONERO = ENTIDADES.register("prisionero",
            () -> EntityType.Builder.of(Prisionero::new, MobCategory.MISC).sized(1.0F, 2.7F).build("prisionero"));

    private static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);

    public static final RegistryObject<Block> MURO_PINO = bloque("muro_pino", 0);
    public static final RegistryObject<Block> BASTON = bloque("baston", 0);
    public static final RegistryObject<Block> SUELO_NIEVE = bloque("suelo_nieve", 0);
    public static final RegistryObject<Block> HIELO_TRAMPA = bloque("hielo_trampa", 0);
    public static final RegistryObject<Block> MURO_SECRETO = bloque("muro_secreto", 0);
    public static final RegistryObject<Block> HOJA_LUCES = bloque("hoja_luces", 12);
    public static final RegistryObject<Block> FAROL = bloque("farol", 15);
    public static final RegistryObject<Block> REGALO_ROJO = bloque("regalo_rojo", 0);
    public static final RegistryObject<Block> REGALO_VERDE = bloque("regalo_verde", 0);
    public static final RegistryObject<Block> REGALO_AZUL = bloque("regalo_azul", 0);
    public static final RegistryObject<Block> PEDESTAL = bloque("pedestal", 10);
    public static final RegistryObject<Block> LADRILLO_CHIMENEA = bloque("ladrillo_chimenea", 0);
    public static final RegistryObject<Block> ALFOMBRA = bloque("alfombra", 0);

    public static final RegistryObject<EntityType<Muneco>> MUNECO = ENTIDADES.register("muneco",
            () -> EntityType.Builder.of(Muneco::new, MobCategory.MISC).sized(0.8F, 1.8F).build("muneco"));

    public static final RegistryObject<EntityType<LlaveFlotante>> LLAVE_FLOTANTE = ENTIDADES.register("llave_flotante",
            () -> EntityType.Builder.<LlaveFlotante>of(LlaveFlotante::new, MobCategory.MISC).sized(0.5F, 0.8F)
                    .clientTrackingRange(8).updateInterval(1).build("llave_flotante"));

    public static final RegistryObject<EntityType<ManoSombra>> MANO = ENTIDADES.register("mano",
            () -> EntityType.Builder.<ManoSombra>of(ManoSombra::new, MobCategory.MISC).sized(1.2F, 2.4F)
                    .clientTrackingRange(8).updateInterval(1).build("mano"));

    public static final RegistryObject<Block> TRONO = bloque("trono", 6);

    public static final RegistryObject<Block> CANDADO = bloque("candado", 8);
    public static final RegistryObject<Block> ESFERA = bloque("esfera", 12);

    private static RegistryObject<Block> bloque(String nombre, int luz) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .strength(-1.0F, 3600000.0F).lightLevel(s -> luz);
        boolean pieza = nombre.startsWith("regalo") || nombre.equals("pedestal") || nombre.equals("farol")
                || nombre.equals("esfera") || nombre.equals("candado");
        return BLOQUES.register(nombre, () -> new Block(pieza ? props.noOcclusion() : props));
    }

    private static RegistryObject<Item> llave(String nombre) {
        return ITEMS.register(nombre, () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    }

    public LaberintoMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOQUES.register(bus);
        ITEMS.register(bus);
        ENTIDADES.register(bus);
        SONIDOS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(DUENDE.get(), Duende.atributos().build());
            e.put(MUNECO.get(), Duende.atributos().add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.2).build());
            e.put(PRISIONERO.get(), Prisionero.atributos().build());
        });
        Red.registrar();
        MinecraftForge.EVENT_BUS.register(new Juego());
    }
}
