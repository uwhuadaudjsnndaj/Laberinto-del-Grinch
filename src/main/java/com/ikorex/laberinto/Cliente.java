package com.ikorex.laberinto;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;

public class Cliente implements ClientModInitializer {
    private static ModelLayerLocation capaDe(String nombre) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, nombre), "main");
    }

    private static final ModelLayerLocation CAPA_MUNECO = capaDe("muneco");
    private static final ModelLayerLocation CAPA_PRISIONERO = capaDe("prisionero");

    private static class Simple<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
        private final ResourceLocation textura;

        Simple(EntityRendererProvider.Context c, M modelo, String nombre) {
            super(c, modelo, 0.5F);
            textura = ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/" + nombre + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(T entidad) {
            return textura;
        }
    }

    private static final ModelLayerLocation CAPA_MANO = capaDe("mano");

    private static class MunecoRender extends Simple<Muneco, MunecoModelo> {
        private static final RenderType OJOS = RenderType.eyes(
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/muneco_ojos.png"));

        MunecoRender(EntityRendererProvider.Context c) {
            super(c, new MunecoModelo(c.bakeLayer(CAPA_MUNECO)), "muneco");
            addLayer(new EyesLayer<Muneco, MunecoModelo>(this) {
                @Override
                public RenderType renderType() {
                    return OJOS;
                }
            });
        }
    }

    private static final ModelLayerLocation CAPA_DUENDE = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "duende"), "main");

    private static class DuendeRender extends MobRenderer<Duende, DuendeModelo> {
        private static final ResourceLocation PIEL =
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/duende.png");
        private static final RenderType OJOS = RenderType.eyes(
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/duende_ojos.png"));

        DuendeRender(EntityRendererProvider.Context c) {
            super(c, new DuendeModelo(c.bakeLayer(CAPA_DUENDE)), 0.5F);
            addLayer(new EyesLayer<Duende, DuendeModelo>(this) {
                @Override
                public RenderType renderType() {
                    return OJOS;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Duende d) {
            return PIEL;
        }

        @Override
        protected void scale(Duende d, com.mojang.blaze3d.vertex.PoseStack pila, float parcial) {
            pila.scale(1.15F, 1.15F, 1.15F);
        }
    }

    @Override
    public void onInitializeClient() {
        StaffRender.registrar();
        EntityModelLayerRegistry.registerModelLayer(CAPA_MUNECO, MunecoModelo::capa);
        EntityModelLayerRegistry.registerModelLayer(CAPA_PRISIONERO, PrisioneroModelo::capa);
        EntityModelLayerRegistry.registerModelLayer(CAPA_DUENDE, DuendeModelo::capa);
        EntityModelLayerRegistry.registerModelLayer(CAPA_MANO, ManoModelo::capa);

        EntityRendererRegistry.register(LaberintoMod.DUENDE, DuendeRender::new);
        EntityRendererRegistry.register(LaberintoMod.PRISIONERO,
                c -> new Simple<Prisionero, PrisioneroModelo>(c, new PrisioneroModelo(c.bakeLayer(CAPA_PRISIONERO)), "prisionero") {
                    @Override
                    protected void scale(Prisionero p, com.mojang.blaze3d.vertex.PoseStack pila, float parcial) {
                        pila.scale(1.4F, 1.4F, 1.4F);
                    }
                });
        EntityRendererRegistry.register(LaberintoMod.LLAVE_FLOTANTE, LlaveRender::new);
        EntityRendererRegistry.register(LaberintoMod.MUNECO, MunecoRender::new);
        EntityRendererRegistry.register(LaberintoMod.MANO,
                c -> new ManoRender(c, new ManoModelo(c.bakeLayer(CAPA_MANO))));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(pestana -> {
            pestana.accept(LaberintoMod.LLAVE_ROJA);
            pestana.accept(LaberintoMod.LLAVE_VERDE);
            pestana.accept(LaberintoMod.LLAVE_DORADA);
        });

        ClientPlayNetworking.registerGlobalReceiver(Red.Mensaje.CANAL, (mensaje, contexto) -> Interfaz.recibir(mensaje));
        Interfaz.registrar();
        EfectosCliente.registrar();
    }
}
