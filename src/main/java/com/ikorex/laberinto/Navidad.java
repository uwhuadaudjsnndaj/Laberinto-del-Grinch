package com.ikorex.laberinto;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Bloques de decoracion navideña. Usan su propio espacio de nombres para no tocar los del mod. */
final class Navidad {
    static final String ID = "laberinto_navidad";
    private static final List<Block> TODOS = new ArrayList<>();
    static Block PEDESTAL;

    private static BlockBehaviour.Properties base(SoundType sonido) {
        return BlockBehaviour.Properties.of().strength(1.5F, 6F).sound(sonido);
    }

    private static Block bloque(String nombre, Block b) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ID, nombre);
        Registry.register(BuiltInRegistries.BLOCK, id, b);
        Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(b, new Item.Properties()));
        TODOS.add(b);
        return b;
    }

    static void registrar() {
        PEDESTAL = bloque("pedestal", new Block(base(SoundType.STONE).noOcclusion().lightLevel(s -> 7)));
        bloque("baston_caramelo", new RotatedPillarBlock(base(SoundType.WOOD)));
        bloque("jengibre", new Block(base(SoundType.WOOD)));
        bloque("nieve_luces", new Block(base(SoundType.SNOW).lightLevel(s -> 10)));
        bloque("guirnalda", new Block(base(SoundType.GRASS).lightLevel(s -> 6)));
        bloque("farol_navideno", new Block(base(SoundType.LANTERN).lightLevel(s -> 15)));
        bloque("regalo_rojo", new Block(base(SoundType.WOOL).noOcclusion()));
        bloque("regalo_verde", new Block(base(SoundType.WOOL).noOcclusion()));
        bloque("arbolito", new Block(base(SoundType.GRASS).noOcclusion().lightLevel(s -> 8)));
        bloque("ladrillo_nevado", new Block(base(SoundType.STONE)));
        bloque("tablon_festivo", new Block(base(SoundType.WOOD)));
        bloque("hielo_brillante", new Block(base(SoundType.GLASS).lightLevel(s -> 9).friction(0.98F)));
        bloque("caramelo_menta", new Block(base(SoundType.WOOD)));
        bloque("luces_colores", new Block(base(SoundType.GLASS).lightLevel(s -> 14)));
        bloque("alfombra_nieve", new Block(base(SoundType.SNOW).noOcclusion()) {
            @Override
            protected VoxelShape getShape(BlockState e, BlockGetter nivel, BlockPos pos, CollisionContext c) {
                return Block.box(0, 0, 0, 16, 1, 16);
            }
        });
        bloque("muneco_nieve", new Block(base(SoundType.SNOW).noOcclusion()));
        bloque("campana_dorada", new Block(base(SoundType.ANVIL).noOcclusion().lightLevel(s -> 5)));
        bloque("vela_navidad", new Block(base(SoundType.CANDLE).noOcclusion().lightLevel(s -> 13)));
        bloque("estrella", new Block(base(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 15)));

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath(ID, "bloques"),
                FabricItemGroup.builder()
                        .title(Component.translatable("itemGroup.laberinto_navidad"))
                        .icon(() -> new ItemStack(PEDESTAL))
                        .displayItems((parametros, salida) -> TODOS.forEach(salida::accept))
                        .build());
    }
}
